package me.retrodaredevil.solarthing.server.config;

import me.retrodaredevil.solarthing.config.CommonConfigUtil;
import me.retrodaredevil.solarthing.config.databases.DatabaseConfig;
import me.retrodaredevil.solarthing.config.databases.DatabaseSettings;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.packets.instance.InstanceSourcePacket;
import me.retrodaredevil.solarthing.util.JacksonUtil;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.Objects;

@Configuration
@NullMarked
public class CommonProvider {
	private static final Logger LOGGER = LoggerFactory.getLogger(CommonProvider.class);

	@Bean
	public DefaultInstanceOptions defaultInstanceOptions(
			@Value("${solarthing.config.default_source:#{null}}")
			@Nullable String defaultSourceId,

			@Value("${solarthing.config.default_fragment:#{null}}")
			@Nullable Integer defaultFragmentId
	) {
		DefaultInstanceOptions r = DefaultInstanceOptions.create(
				Objects.requireNonNullElse(defaultSourceId, InstanceSourcePacket.UNUSED_SOURCE_ID),
				// The fact that we use the default DefaultInstanceOptions is not a big deal here. All new data should always have instance data,
				//   and it's unlikely that someone (WMF) will go back far enough to find data that doesn't have instance data. (The only database this can happen on
				//   is the WMF one, and I already configured this on its GraphQL program, so it's good)
				Objects.requireNonNullElseGet(defaultFragmentId, DefaultInstanceOptions.DEFAULT_DEFAULT_INSTANCE_OPTIONS::getDefaultFragmentId)
		);
		LOGGER.debug("Using defaultInstanceOptions={}", r);
		return r;
	}

	@Bean
	public CouchDbDatabaseSettings couchDbDatabaseSettings(
			@Value("${solarthing.config.database}")
			Path databaseFile
	) {
		LOGGER.debug("Database file: {}", databaseFile.toAbsolutePath());
		LOGGER.debug("Working directory: {}", Path.of(".").toAbsolutePath());

		JsonMapper objectMapper = JacksonUtil.defaultMapperBuilder().registerSubtypes(
				DatabaseSettings.class,
				CouchDbDatabaseSettings.class
		).build();

		DatabaseConfig databaseConfig = CommonConfigUtil.readConfig(databaseFile, DatabaseConfig.class, objectMapper);
		DatabaseSettings databaseSettings = databaseConfig.requireDatabaseSettings();
		if (!(databaseSettings instanceof CouchDbDatabaseSettings couchDbDatabaseSettings)) {
			throw new UnsupportedOperationException("Only CouchDB is supported right now!");
		}
		return couchDbDatabaseSettings;
	}

}
