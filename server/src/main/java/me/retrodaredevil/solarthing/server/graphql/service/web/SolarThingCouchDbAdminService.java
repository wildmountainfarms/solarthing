package me.retrodaredevil.solarthing.server.graphql.service.web;

import io.leangen.graphql.annotations.GraphQLArgument;
import io.leangen.graphql.annotations.GraphQLMutation;
import io.leangen.graphql.annotations.GraphQLQuery;
import me.retrodaredevil.solarthing.SolarThingDatabaseType;
import me.retrodaredevil.solarthing.annotations.IsCouchDbSpecific;
import me.retrodaredevil.solarthing.database.DatabaseSource;
import me.retrodaredevil.solarthing.database.MillisQueryBuilder;
import me.retrodaredevil.solarthing.database.SessionInfo;
import me.retrodaredevil.solarthing.database.SolarThingDatabase;
import me.retrodaredevil.solarthing.database.VersionedPacket;
import me.retrodaredevil.solarthing.database.exception.NotFoundSolarThingDatabaseException;
import me.retrodaredevil.solarthing.database.exception.SolarThingDatabaseException;
import me.retrodaredevil.solarthing.database.exception.UnauthorizedSolarThingDatabaseException;
import me.retrodaredevil.solarthing.packets.collection.StoredPacketGroup;
import me.retrodaredevil.solarthing.packets.security.AuthNewSenderPacket;
import me.retrodaredevil.solarthing.packets.security.crypto.InvalidKeyException;
import me.retrodaredevil.solarthing.packets.security.crypto.SenderUtil;
import me.retrodaredevil.solarthing.server.exceptions.DatabaseException;
import me.retrodaredevil.solarthing.server.graphql.packets.nodes.SimpleNode;
import me.retrodaredevil.solarthing.server.graphql.service.web.authorization.AuthorizedSender;
import me.retrodaredevil.solarthing.type.closed.authorization.AuthorizationPacket;
import me.retrodaredevil.solarthing.type.closed.authorization.PermissionObject;
import org.checkerframework.checker.nullness.qual.EnsuresNonNull;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import static java.util.Objects.requireNonNull;

@IsCouchDbSpecific
@NullMarked
public class SolarThingCouchDbAdminService {

	private final InstantSource instantSource;
	private final @Nullable CouchDbDatabaseProvider couchDbDatabaseProvider;

	public SolarThingCouchDbAdminService(InstantSource instantSource, @Nullable CouchDbDatabaseProvider couchDbDatabaseProvider) {
		this.instantSource = instantSource;
		this.couchDbDatabaseProvider = couchDbDatabaseProvider;
	}

	@EnsuresNonNull("couchDbDatabaseProvider")
	private void requireCouchDbDatabaseProvider() {
		if (couchDbDatabaseProvider == null) {
			throw new UnsupportedOperationException("Admin endpoints are not supported when CouchDB is not configured!");
		}
	}

	@GraphQLQuery
	public CouchDbDatabaseAuthorization databaseAuthorize(String username, String password) {
		requireCouchDbDatabaseProvider();
		return couchDbDatabaseProvider.authorize(username, password);
	}

	@GraphQLQuery
	public @Nullable String username(@Nullable CouchDbDatabaseAuthorization authorization) {
		requireCouchDbDatabaseProvider();
		// Allow authorization to be nullable, because it is valid to call getSessionInfo() without being logged in
		final SessionInfo sessionInfo;
		try {
			sessionInfo = couchDbDatabaseProvider.getDatabase(authorization).getSessionInfo();
		} catch (SolarThingDatabaseException e) {
			throw new DatabaseException(e);
		}
		return sessionInfo.getUsername();
	}

	@GraphQLQuery
	public List<AuthorizedSender> authorizedSenders() {
		requireCouchDbDatabaseProvider();
		final AuthorizationPacket authorizationPacket;
		try {
			authorizationPacket = couchDbDatabaseProvider.getDatabase(null).queryAuthorized().getPacket();
		} catch (SolarThingDatabaseException e) {
			throw new DatabaseException(e);
		}
		return authorizationPacket.getSenderPermissions().entrySet().stream().map(entry -> {
			String sender = entry.getKey();
			PermissionObject permissionObject = entry.getValue();
			return new AuthorizedSender(sender, permissionObject);
		}).collect(Collectors.toList());
	}
	@GraphQLQuery
	public List<SimpleNode<AuthNewSenderPacket>> authRequests() {
		requireCouchDbDatabaseProvider();
		Instant startTime = instantSource.instant().minus(Duration.ofHours(4));
		final List<StoredPacketGroup> rawPackets;
		try {
			rawPackets = couchDbDatabaseProvider.getDatabase(null).getOpenDatabase().query(new MillisQueryBuilder().startKey(startTime.toEpochMilli()).build());
		} catch (SolarThingDatabaseException e) {
			throw new DatabaseException(e);
		}
		List<SimpleNode<AuthNewSenderPacket>> r = new ArrayList<>();
		for (StoredPacketGroup storedPacketGroup : rawPackets) {
			long dateMillis = storedPacketGroup.getDateMillis();
			storedPacketGroup.getPackets().stream()
					.filter(packet -> packet instanceof AuthNewSenderPacket)
					.map(packet -> (AuthNewSenderPacket) packet)
					.map(packet -> new SimpleNode<>(packet, dateMillis))
					.forEachOrdered(r::add);
		}

		return r;
	}
	private static VersionedPacket<AuthorizationPacket> queryAuthorizationPacket(SolarThingDatabase authorizedDatabase, String sender) {
		try {
			// This query doesn't require an authorization, but might as well give it because then we will fail early
			return authorizedDatabase.queryAuthorized();
		} catch (@SuppressWarnings("UnusedException") NotFoundSolarThingDatabaseException e) {
			// We don't need to provide the exception, because this particular exception can only mean one thing: The document does not exist in the database
			throw new NoSuchElementException("Sender: " + sender + " was not present in the authorized document! (There is no authorized document)");
		} catch (SolarThingDatabaseException e) {
			throw new DatabaseException(e);
		}
	}
	@GraphQLMutation
	public void removeAuthorizedSender(CouchDbDatabaseAuthorization authorization, String sender) {
		requireCouchDbDatabaseProvider();
		SolarThingDatabase database = couchDbDatabaseProvider.getDatabase(authorization);
		VersionedPacket<AuthorizationPacket> versionedPacket = queryAuthorizationPacket(database, sender);
		Map<String, PermissionObject> originalSenderPermissions = versionedPacket.getPacket().getSenderPermissions();
		if (!originalSenderPermissions.containsKey(sender)) {
			throw new NoSuchElementException("Sender: " + sender + " was not present in the authorized document!");
		}
		Map<String, PermissionObject> senderPermissions = new HashMap<>(originalSenderPermissions);
		senderPermissions.remove(sender);
		AuthorizationPacket newPacket = new AuthorizationPacket(senderPermissions);
		try {
			database.updateAuthorized(newPacket, versionedPacket.getUpdateToken());
		} catch (SolarThingDatabaseException e) {
			throw new DatabaseException(e);
		}
	}
	@GraphQLMutation
	public void addAuthorizedSender(CouchDbDatabaseAuthorization authorization, String sender, String publicKey, @GraphQLArgument(name = "allowReplace", defaultValue = "false") boolean allowReplace) {
		requireCouchDbDatabaseProvider();
		{
			String invalidSenderReason = SenderUtil.getInvalidSenderNameReason(sender);
			if (invalidSenderReason != null) {
				throw new IllegalArgumentException("Invalid sender! " + invalidSenderReason);
			}
		}
		final PermissionObject newPermissionObject;
		try {
			// validate the given public key early
			newPermissionObject = new PermissionObject(publicKey);
		} catch (InvalidKeyException e) {
			throw new IllegalArgumentException(e);
		}
		SolarThingDatabase database = couchDbDatabaseProvider.getDatabase(authorization);
		VersionedPacket<AuthorizationPacket> versionedPacket = queryAuthorizationPacket(database, sender);
		Map<String, PermissionObject> originalSenderPermissions = versionedPacket.getPacket().getSenderPermissions();
		if (!allowReplace && originalSenderPermissions.containsKey(sender)) {
			throw new IllegalArgumentException("You have tried to *replace* sender when you have allowReplace=false! sender: " + sender);
		}

		Map<String, PermissionObject> senderPermissions = new HashMap<>(originalSenderPermissions);
		senderPermissions.put(sender, newPermissionObject);
		AuthorizationPacket newPacket = new AuthorizationPacket(senderPermissions);
		try {
			database.updateAuthorized(newPacket, versionedPacket.getUpdateToken());
		} catch (SolarThingDatabaseException e) {
			throw new DatabaseException(e);
		}
	}
	@GraphQLQuery(name = "systemStatus")
	public DatabaseSystemStatus getSystemStatus() {
		requireCouchDbDatabaseProvider();
		SolarThingDatabase database = couchDbDatabaseProvider.getDatabase(null);
		return new SolarThingDatabaseSystemStatus(database);
	}

	public enum DatabaseStatus {
		NOT_PRESENT,
		BAD_PERMISSIONS,
		ERROR,
		INCOMPLETE,
		COMPLETE,
	}
	public interface DatabaseSystemStatus {
		@GraphQLQuery(name = "getStatus")
		DatabaseStatus getStatus(@GraphQLArgument(name = "type") SolarThingDatabaseType databaseType);
	}

	private static class SolarThingDatabaseSystemStatus implements DatabaseSystemStatus {
		private final SolarThingDatabase database;

		private SolarThingDatabaseSystemStatus(SolarThingDatabase database) {
			this.database = requireNonNull(database);
			// NOTE: If the database has authentication on it, calling getStatus for some databases may produce inconsistent results
			// TODO maybe consider removing authentication from database or make this work when authenticated or when unauthenticated
		}
		@Override
		public DatabaseStatus getStatus(SolarThingDatabaseType databaseType) {
			final DatabaseSource source = switch (requireNonNull(databaseType)) {
				case STATUS -> database.getStatusDatabase().getDatabaseSource();
				case EVENT -> database.getEventDatabase().getDatabaseSource();
				case CLOSED -> database.getClosedDatabaseSource();
				case OPEN -> database.getOpenDatabase().getDatabaseSource();
				case CACHE -> database.getCacheDatabaseSource();
				case ALTER -> database.getAlterDatabase().getDatabaseSource();
			};
			try {
				boolean exists = source.exists();
				if (!exists) {
					return DatabaseStatus.NOT_PRESENT;
				}
				// down the line, we could check the _design/packets document to make sure that a validate function is present if needed
				return databaseType.isPublic() ? DatabaseStatus.COMPLETE : DatabaseStatus.BAD_PERMISSIONS;
			} catch (UnauthorizedSolarThingDatabaseException e) {
				return databaseType.isPublic() ? DatabaseStatus.BAD_PERMISSIONS : DatabaseStatus.COMPLETE;
			} catch (SolarThingDatabaseException e) {
				// TODO log
				return DatabaseStatus.ERROR;
			}
		}
	}
}
