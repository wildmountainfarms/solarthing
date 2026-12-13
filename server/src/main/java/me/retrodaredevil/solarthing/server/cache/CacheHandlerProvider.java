package me.retrodaredevil.solarthing.server.cache;

import me.retrodaredevil.couchdb.CouchDbUtil;
import me.retrodaredevil.couchdbjava.CouchDbInstance;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.server.ServerDatabaseSettings;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
@NullMarked
public class CacheHandlerProvider {
	@Bean
	public @Nullable CacheHandler cacheHandler(
			DefaultInstanceOptions defaultInstanceOptions,
			ServerDatabaseSettings serverDatabaseSettings,
			ObjectMapper objectMapper
	) {
		return switch (serverDatabaseSettings) {
			case ServerDatabaseSettings.CouchDb couchDb -> {
				CouchDbDatabaseSettings couchDbDatabaseSettings = couchDb.couchDbDatabaseSettings();
				CouchDbInstance instance = CouchDbUtil.createInstance(couchDbDatabaseSettings.getCouchProperties(), couchDbDatabaseSettings.getOkHttpProperties());
				yield new CacheHandler(objectMapper, defaultInstanceOptions, instance);
			}
		};
	}
}
