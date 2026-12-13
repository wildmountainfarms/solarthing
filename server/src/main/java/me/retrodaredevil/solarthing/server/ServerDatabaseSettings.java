package me.retrodaredevil.solarthing.server;

import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public sealed interface ServerDatabaseSettings {
	record CouchDb(
			CouchDbDatabaseSettings couchDbDatabaseSettings
	) implements ServerDatabaseSettings {}
}
