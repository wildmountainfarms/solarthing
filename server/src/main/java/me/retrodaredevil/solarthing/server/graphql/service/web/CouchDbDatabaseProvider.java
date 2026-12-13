package me.retrodaredevil.solarthing.server.graphql.service.web;

import me.retrodaredevil.solarthing.annotations.IsCouchDbSpecific;
import me.retrodaredevil.solarthing.database.SolarThingDatabase;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * Provides functionality for providing a {@link SolarThingDatabase} given authorization for a CouchDB instance.
 * Additionally, provides functionality to authenticate to a CouchDB instance given a username and password.
 */
@IsCouchDbSpecific
@NullMarked
public interface CouchDbDatabaseProvider {
	SolarThingDatabase getDatabase(@Nullable CouchDbDatabaseAuthorization couchDbDatabaseAuthorization);

	/**
	 *
	 * @param username The username
	 * @param password The password
	 * @return The {@link CouchDbDatabaseAuthorization}
	 * @throws RuntimeException Some form of this exception may be thrown if the authentication fails. We may update this exception in the future to a checked exception.
	 */
	CouchDbDatabaseAuthorization authorize(String username, String password);
}
