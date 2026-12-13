package me.retrodaredevil.solarthing.server.config;

import me.retrodaredevil.solarthing.config.CommonConfigUtil;
import me.retrodaredevil.solarthing.config.databases.DatabaseConfig;
import me.retrodaredevil.solarthing.config.databases.DatabaseSettings;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.packets.instance.InstanceSourcePacket;
import me.retrodaredevil.solarthing.server.ServerDatabaseSettings;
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
	public ServerDatabaseSettings serverDatabaseSettings(
			@Value("${solarthing.config.database:#{null}}")
			@Nullable Path databaseFile,

			JsonMapper baseMapper
	) {
		// TODO allow non-CouchDB database configuration to exist here
		LOGGER.debug("Working directory: {}", Path.of(".").toAbsolutePath());
		if (databaseFile == null) {
			throw new UnsupportedOperationException("TODO support PostgreSQL here somehow. Basically solarting.config.database is still required ;)");
		}
		LOGGER.debug("Database file: {}", databaseFile.toAbsolutePath());

		JsonMapper objectMapper = baseMapper.rebuild().registerSubtypes(
				DatabaseSettings.class,
				CouchDbDatabaseSettings.class
		).build();

		DatabaseConfig databaseConfig = CommonConfigUtil.readConfig(databaseFile, DatabaseConfig.class, objectMapper);
		DatabaseSettings databaseSettings = databaseConfig.requireDatabaseSettings();
		if (!(databaseSettings instanceof CouchDbDatabaseSettings couchDbDatabaseSettings)) {
			throw new UnsupportedOperationException("Only CouchDB is supported right now!");
		}
		return new ServerDatabaseSettings.CouchDb(
				couchDbDatabaseSettings
		);
	}

}
