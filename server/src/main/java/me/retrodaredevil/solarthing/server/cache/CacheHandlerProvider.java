package me.retrodaredevil.solarthing.server.cache;

import me.retrodaredevil.couchdb.CouchDbUtil;
import me.retrodaredevil.couchdbjava.CouchDbInstance;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.util.JacksonUtil;
import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@NullMarked
public class CacheHandlerProvider {
	@Bean
	public CacheHandler cacheHandler(
			DefaultInstanceOptions defaultInstanceOptions,
			CouchDbDatabaseSettings couchDbDatabaseSettings
	) {
		CouchDbInstance instance = CouchDbUtil.createInstance(couchDbDatabaseSettings.getCouchProperties(), couchDbDatabaseSettings.getOkHttpProperties());
		return new CacheHandler(JacksonUtil.defaultMapper(), defaultInstanceOptions, instance);
	}
}
