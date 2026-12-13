package me.retrodaredevil.solarthing.server.graphql;

import graphql.GraphQL;
import graphql.schema.GraphQLSchema;
import io.leangen.graphql.GraphQLSchemaGenerator;
import io.leangen.graphql.generator.mapping.common.NonNullMapper;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.server.cache.CacheController;
import me.retrodaredevil.solarthing.server.exceptions.SolarThingConfigurationException;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLAlterService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLBatteryRecordService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLDailyService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLFXService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLLongTermService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLService;
import me.retrodaredevil.solarthing.server.graphql.service.SolarThingGraphQLSolcastService;
import me.retrodaredevil.solarthing.server.graphql.service.web.DefaultDatabaseProvider;
import me.retrodaredevil.solarthing.server.graphql.service.web.SolarThingAdminService;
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

	static GraphQLSchemaGenerator createGraphQLSchemaGenerator(Clock clock, ObjectMapper objectMapper, CouchDbDatabaseSettings couchDbDatabaseSettings, DefaultInstanceOptions defaultInstanceOptions, SolcastConfig solcastConfig, CacheController cacheController) {
		SimpleQueryHandler simpleQueryHandler = new SimpleQueryHandler(defaultInstanceOptions, couchDbDatabaseSettings, objectMapper);
		ZoneId zoneId = clock.getZone();
		return GraphQLJacksonConfiguration.schemaGenerator(objectMapper)
				.withBasePackages("me.retrodaredevil.solarthing")
				.withOperationsFromSingleton(new SolarThingGraphQLService(simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingGraphQLDailyService(simpleQueryHandler, zoneId, cacheController))
				.withOperationsFromSingleton(new SolarThingGraphQLBatteryRecordService(simpleQueryHandler, cacheController))
				.withOperationsFromSingleton(new SolarThingGraphQLLongTermService(cacheController, zoneId))
				.withOperationsFromSingleton(new SolarThingGraphQLMetaService(simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingGraphQLExtensions())
				.withOperationsFromSingleton(new SolarThingGraphQLFXService(simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingGraphQLSolcastService(solcastConfig, zoneId, cacheController))
				.withOperationsFromSingleton(new SolarThingGraphQLAlterService(simpleQueryHandler))
				.withOperationsFromSingleton(new SolarThingAdminService(new DefaultDatabaseProvider(couchDbDatabaseSettings, objectMapper)))
				.withTypeMappers((config, defaults) -> defaults.replace(NonNullMapper.class, ignored -> new DefaultNonNullMapper()))
				.withSchemaTransformers((config, defaults) -> defaults.replace(NonNullMapper.class, ignored -> new DefaultNonNullMapper()))
				.withTypeInfoGenerator(new SolarThingTypeInfoGenerator());
	}

	@Bean
	public GraphQlSource graphQlSource(
			@Value("${solarthing.config.solcast_file:#{null}}")
			@Nullable Path solcastFile,

			Clock clock,
			CouchDbDatabaseSettings couchDbDatabaseSettings,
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

		GraphQLSchema schema = createGraphQLSchemaGenerator(clock, objectMapper, couchDbDatabaseSettings, defaultInstanceOptions, solcastConfig, cacheController).generate();

		GraphQL graphQL = GraphQL.newGraphQL(schema)
				.defaultDataFetcherExceptionHandler(new SolarThingExceptionHandler())
				.build();
		return new SimpleGraphQlSource(graphQL, graphQL.getGraphQLSchema());
	}
	private record SimpleGraphQlSource(GraphQL graphQl, GraphQLSchema schema) implements GraphQlSource{
	}
}
