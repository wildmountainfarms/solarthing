package me.retrodaredevil.solarthing.server.graphql.service.web;

import me.retrodaredevil.couchdb.CouchDbUtil;
import me.retrodaredevil.couchdbjava.CouchDbAuth;
import me.retrodaredevil.couchdbjava.CouchDbInstance;
import me.retrodaredevil.couchdbjava.exception.CouchDbException;
import me.retrodaredevil.couchdbjava.okhttp.OkHttpCouchDbInstance;
import me.retrodaredevil.couchdbjava.okhttp.auth.BasicAuthHandler;
import me.retrodaredevil.couchdbjava.okhttp.auth.CookieAuthHandler;
import me.retrodaredevil.okhttp3.OkHttpUtil;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.database.SolarThingDatabase;
import me.retrodaredevil.solarthing.database.couchdb.CouchDbSolarThingDatabase;
import me.retrodaredevil.solarthing.packets.collection.parsing.PacketParsingErrorHandler;
import me.retrodaredevil.solarthing.server.exceptions.DatabaseException;
import okhttp3.Cookie;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.ObjectMapper;

import static java.util.Objects.requireNonNull;

@NullMarked
public class DefaultCouchDbDatabaseProvider implements CouchDbDatabaseProvider {

	private final CouchDbDatabaseSettings couchDbDatabaseSettings;
	private final ObjectMapper objectMapper;

	private final OkHttpCouchDbInstance noAuthInstance;
	private final CouchDbInstance defaultInstance;

	public DefaultCouchDbDatabaseProvider(CouchDbDatabaseSettings couchDbDatabaseSettings, ObjectMapper objectMapper) {
		this.couchDbDatabaseSettings = couchDbDatabaseSettings;
		this.objectMapper = objectMapper;

		noAuthInstance = new OkHttpCouchDbInstance(OkHttpUtil.createBuilder(couchDbDatabaseSettings.getOkHttpProperties()).build(), couchDbDatabaseSettings.getCouchProperties().getHttpUrl(), new BasicAuthHandler(CouchDbAuth.createNoAuth()));
		defaultInstance = CouchDbUtil.createInstance(couchDbDatabaseSettings.getCouchProperties(), couchDbDatabaseSettings.getOkHttpProperties());
	}

	@Override
	public SolarThingDatabase getDatabase(@Nullable CouchDbDatabaseAuthorization couchDbDatabaseAuthorization) {
		final CouchDbInstance instance;
		if (couchDbDatabaseAuthorization == null) {
			instance = defaultInstance;
		} else {
			// note that in this case, we ignore couchDbDatabaseSettings.getCouchProperties().useBasicAuth()
			instance = new OkHttpCouchDbInstance(
					OkHttpUtil.createBuilder(couchDbDatabaseSettings.getOkHttpProperties()).build(),
					couchDbDatabaseSettings.getCouchProperties().getHttpUrl(),
					new ExistingCookieAuthHandler(couchDbDatabaseAuthorization.getCookie())
			);
		}
		// Notice that objectMapper is likely not lenient, but that's OK. We expect the user to keep this program up to date
		return new CouchDbSolarThingDatabase(instance, PacketParsingErrorHandler.DO_NOTHING, objectMapper);
	}

	@Override
	public CouchDbDatabaseAuthorization authorize(String username, String password) {
		CookieAuthHandler cookieAuthHandler = new CookieAuthHandler(username, password);
		try {
			cookieAuthHandler.authSession(noAuthInstance);
		} catch (CouchDbException e) {
			throw new DatabaseException(e);
		}
		Cookie cookie = requireNonNull(cookieAuthHandler.getAuthCookie());
		return CouchDbDatabaseAuthorization.create(cookie);
	}
}
