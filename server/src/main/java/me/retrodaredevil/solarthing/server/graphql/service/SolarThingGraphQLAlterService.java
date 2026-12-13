package me.retrodaredevil.solarthing.server.graphql.service;

import io.leangen.graphql.annotations.GraphQLArgument;
import io.leangen.graphql.annotations.GraphQLQuery;
import io.leangen.graphql.annotations.types.GraphQLType;
import me.retrodaredevil.solarthing.database.VersionedPacket;
import me.retrodaredevil.solarthing.server.graphql.SimpleQueryHandler;
import me.retrodaredevil.solarthing.type.alter.AlterPacket;
import me.retrodaredevil.solarthing.type.alter.StoredAlterPacket;
import me.retrodaredevil.solarthing.type.alter.flag.FlagUtil;
import me.retrodaredevil.solarthing.type.alter.packets.FlagPacket;
import me.retrodaredevil.solarthing.type.alter.packets.ScheduledCommandPacket;
import org.jspecify.annotations.NullMarked;

import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static me.retrodaredevil.solarthing.server.graphql.service.SchemaConstants.DESCRIPTION_REQUIRED_SOURCE;

@GraphQLType
@NullMarked
public class SolarThingGraphQLAlterService {

	private final InstantSource instantSource;
	private final SimpleQueryHandler simpleQueryHandler;

	public SolarThingGraphQLAlterService(InstantSource instantSource, SimpleQueryHandler simpleQueryHandler) {
		this.instantSource = instantSource;
		this.simpleQueryHandler = simpleQueryHandler;
	}

	@GraphQLQuery
	public SolarThingAlterQuery queryAlter(@GraphQLArgument(name = "sourceId", description = DESCRIPTION_REQUIRED_SOURCE) String sourceId) {
		var packets = simpleQueryHandler.queryAlter(sourceId);
		return new SolarThingAlterQuery(instantSource, packets);
	}

	public static class SolarThingAlterQuery {
		private final InstantSource instantSource;
		private final List<VersionedPacket<StoredAlterPacket>> packets;

		public SolarThingAlterQuery(InstantSource instantSource, List<VersionedPacket<StoredAlterPacket>> packets) {
			this.instantSource = instantSource;
			this.packets = packets;
		}
		private Stream<StoredAlterPacket> storedAlterPacketStream() {
			return packets.stream().map(VersionedPacket::getPacket);
		}

		@GraphQLQuery
		public List<ScheduledCommandPacket> scheduledCommands() {
			return packets.stream()
					.map(versionedPacket -> {
						AlterPacket alterPacket = versionedPacket.getPacket().getPacket();
						if (alterPacket instanceof ScheduledCommandPacket scheduledCommandPacket) {
							return scheduledCommandPacket;
						}
						return null;
					})
					.filter(Objects::nonNull)
					.collect(Collectors.toList());
		}

		@GraphQLQuery
		public List<String> activeFlagStrings() {
			Instant now = instantSource.instant();
			return FlagUtil.filterActivePackets(now, FlagUtil.mapToFlagPackets(storedAlterPacketStream()))
					.map(flagPacket -> flagPacket.getFlagData().getFlagName())
					.collect(Collectors.toList());
		}
		@GraphQLQuery
		public List<FlagPacket> flags(@GraphQLArgument(name = "mustBeActive", defaultValue = "true") boolean mustBeActive) {
			if (mustBeActive) {
				Instant now = instantSource.instant();
				return FlagUtil.filterActivePackets(now, FlagUtil.mapToFlagPackets(storedAlterPacketStream()))
						.collect(Collectors.toList());
			}
			return FlagUtil.mapToFlagPackets(storedAlterPacketStream())
					.collect(Collectors.toList());
		}
		@GraphQLQuery
		public List<FlagPacket> activeFlags(@GraphQLArgument(name = "dateMillis") long dateMillis) {
			Instant date = Instant.ofEpochMilli(dateMillis);
			return FlagUtil.filterActivePackets(date, FlagUtil.mapToFlagPackets(storedAlterPacketStream()))
					.collect(Collectors.toList());
		}
	}
}
