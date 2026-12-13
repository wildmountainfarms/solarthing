package me.retrodaredevil.solarthing.server.graphql;

import graphql.GraphQL;
import graphql.schema.GraphQLSchema;
import io.leangen.graphql.GraphQLSchemaGenerator;
import io.leangen.graphql.generator.mapping.common.NonNullMapper;
import me.retrodaredevil.couchdb.CouchDbUtil;
import me.retrodaredevil.couchdbjava.CouchDbInstance;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.database.SolarThingDatabase;
import me.retrodaredevil.solarthing.database.couchdb.CouchDbSolarThingDatabase;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.packets.collection.parsing.PacketParsingErrorHandler;
import me.retrodaredevil.solarthing.server.ServerDatabaseSettings;
import me.retrodaredevil.solarthing.server.cache.CacheController;
import me.retrodaredevil.solarthing.server.exceptions.SolarThingConfigurationException;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLAlterService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLBatteryRecordService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLDailyService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLFXService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLLongTermService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLSolcastService;
import me.retrodaredevil.solarthing.server.graphql.service.web.DefaultCouchDbDatabaseProvider;
import me.retrodaredevil.solarthing.server.graphql.service.web.SolarThingCouchDbAdminService;
import me.retrodaredevil.solarthing.server.graphql.solcast.SolcastConfig;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.GraphQlSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Collections;

@Configuration
@NullMarked
public class GraphQLProvider {
	private static final Logger LOGGER = LoggerFactory.getLogger(GraphQLProvider.class);

	/**
	 *
	 * @param couchDbDatabaseSettings The CouchDB database settings, or null. Providing null will disable some CouchDB specific functionality
	 */
	static GraphQLSchemaGenerator createGraphQLSchemaGenerator(
			Clock clock,
			ObjectMapper objectMapper,
			SolarThingDatabase database,
			@Nullable CouchDbDatabaseSettings couchDbDatabaseSettings,
			DefaultInstanceOptions defaultInstanceOptions,
			SolcastConfig solcastConfig,
			CacheController cacheController
	) {

		SimpleQueryHandler simpleQueryHandler = new SimpleQueryHandler(defaultInstanceOptions, database);
		ZoneId zoneId = clock.getZone();
		return GraphQLJacksonConfiguration.schemaGenerator(objectMapper)
				.withBasePackages("me.retrodaredevil.solarthing")
				.withOperationsFromSingleton(new SolarThingGraphQLService(clock, simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingGraphQLDailyService(simpleQueryHandler, zoneId, cacheController))
				.withOperationsFromSingleton(new SolarThingGraphQLBatteryRecordService(simpleQueryHandler, cacheController))
				.withOperationsFromSingleton(new SolarThingGraphQLLongTermService(cacheController, zoneId))
				.withOperationsFromSingleton(new SolarThingGraphQLMetaService(simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingGraphQLExtensions(clock))
				.withOperationsFromSingleton(new SolarThingGraphQLFXService(simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingGraphQLSolcastService(solcastConfig, clock, cacheController))
				.withOperationsFromSingleton(new SolarThingGraphQLAlterService(clock, simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingCouchDbAdminService(clock, couchDbDatabaseSettings == null ? null : new DefaultCouchDbDatabaseProvider(couchDbDatabaseSettings, objectMapper)))
				.withTypeMappers((config, defaults) -> defaults.replace(NonNullMapper.class, ignored -> new DefaultNonNullMapper()))
				.withSchemaTransformers((config, defaults) -> defaults.replace(NonNullMapper.class, ignored -> new DefaultNonNullMapper()))
				.withTypeInfoGenerator(new SolarThingTypeInfoGenerator());
	}

	@Bean
	public GraphQlSource graphQlSource(
			@Value("${solarthing.config.solcast_file:#{null}}")
			@Nullable Path solcastFile,

			Clock clock,
			ServerDatabaseSettings serverDatabaseSettings,
			DefaultInstanceOptions defaultInstanceOptions,
			CacheController cacheController,
			ObjectMapper objectMapper
	) {
		final SolcastConfig solcastConfig;
		if (solcastFile == null) {
			solcastConfig = new SolcastConfig(Collections.emptyMap());
		} else {
			try (InputStream inputStream = Files.newInputStream(solcastFile)) {
				// TODO [Interpolate] Allow interpolated values
				solcastConfig = objectMapper.readValue(inputStream, SolcastConfig.class);
			} catch (IOException | JacksonException e) {
				LOGGER.debug("No solcast config! Not using solcast!");
				throw new SolarThingConfigurationException("Failed to read solcast config from " + solcastFile, e);
			}
		}


		final CouchDbDatabaseSettings couchDbDatabaseSettings;
		final SolarThingDatabase database = switch (serverDatabaseSettings) {
			case ServerDatabaseSettings.CouchDb couchDb -> {
				couchDbDatabaseSettings = couchDb.couchDbDatabaseSettings();
				CouchDbInstance instance = CouchDbUtil.createInstance(couchDbDatabaseSettings.getCouchProperties(), couchDbDatabaseSettings.getOkHttpProperties());
				// Notice that objectMapper is likely not lenient, but that's OK. We expect the user to keep this program up to date.
				//   Context: CouchDbSolarThingDatabase's constructor Javadoc expects the passed ObjectMapper to be lenient (e.i. FAIL_ON_UNKNOWN_PROPERTIES should be disabled),
				//   but the passed ObjectMapper is usually our JsonMapper bean, which is not lenient.
				//   A "lenient" mapper is usually wanted by CouchDbSolarThingDatabase so that new fields added to existing packets don't cause failures, but we're OK with making the user keep SolarThing Server up to date.
				yield new CouchDbSolarThingDatabase(instance, PacketParsingErrorHandler.DO_NOTHING, objectMapper);
			}
			// TODO add case for PostgreSQL and set couchDbDatabaseSettings to null here
		};


		GraphQLSchema schema = createGraphQLSchemaGenerator(
				clock,
				objectMapper,
				database,
				couchDbDatabaseSettings,
				defaultInstanceOptions,
				solcastConfig,
				cacheController
		).generate();

		GraphQL graphQL = GraphQL.newGraphQL(schema)
				.defaultDataFetcherExceptionHandler(new SolarThingExceptionHandler())
				.build();
		return new SimpleGraphQlSource(graphQL, graphQL.getGraphQLSchema());
	}
	private record SimpleGraphQlSource(GraphQL graphQl, GraphQLSchema schema) implements GraphQlSource{
	}
}
