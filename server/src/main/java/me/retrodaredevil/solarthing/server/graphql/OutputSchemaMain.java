package me.retrodaredevil.solarthing.server.graphql;

import graphql.schema.GraphQLSchema;
import graphql.schema.idl.SchemaPrinter;
import me.retrodaredevil.couchdb.CouchDbUtil;
import me.retrodaredevil.couchdb.CouchPropertiesBuilder;
import me.retrodaredevil.couchdbjava.CouchDbInstance;
import me.retrodaredevil.okhttp3.OkHttpPropertiesBuilder;
import me.retrodaredevil.solarthing.config.databases.implementations.CouchDbDatabaseSettings;
import me.retrodaredevil.solarthing.database.SolarThingDatabase;
import me.retrodaredevil.solarthing.database.couchdb.CouchDbSolarThingDatabase;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.packets.collection.parsing.PacketParsingErrorHandler;
import me.retrodaredevil.solarthing.server.cache.CacheController;
import me.retrodaredevil.solarthing.server.graphql.solcast.SolcastConfig;
import me.retrodaredevil.solarthing.util.JacksonUtil;
import org.jspecify.annotations.NullMarked;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Collections;

@NullMarked
public class OutputSchemaMain {
	private OutputSchemaMain() { throw new UnsupportedOperationException(); }

	public static SolarThingDatabase createDummyDatabase(ObjectMapper objectMapper) {
		CouchDbDatabaseSettings couchDbDatabaseSettings = new CouchDbDatabaseSettings(
				new CouchPropertiesBuilder("http", "localhost", 5984, null, null).build(),
				new OkHttpPropertiesBuilder().build()
		);

		CouchDbInstance instance = CouchDbUtil.createInstance(couchDbDatabaseSettings.getCouchProperties(), couchDbDatabaseSettings.getOkHttpProperties());
		return new CouchDbSolarThingDatabase(instance, PacketParsingErrorHandler.DO_NOTHING, objectMapper);
	}
	public static void main(String[] args) {
		Path outputFile = Path.of(args[0]);

		ObjectMapper mapper = JacksonUtil.defaultMapper();
		Clock clock = Clock.systemDefaultZone();
		// Use DefaultInstanceOptions.REQUIRE_NO_DEFAULTS while testing because first, we don't actually query any data,
		//   and second, we're trying to get rid of usages of DefaultInstanceOptions.DEFAULT_DEFAULT_INSTANCE_OPTIONS
		CacheController cacheController = new CacheController(null);
		GraphQLSchema schema = GraphQLProvider.createGraphQLSchemaGenerator(clock, mapper, createDummyDatabase(mapper), null, DefaultInstanceOptions.REQUIRE_NO_DEFAULTS, new SolcastConfig(Collections.emptyMap()), cacheController).generate();
		String schemaString = new SchemaPrinter(
				SchemaPrinter.Options.defaultOptions()
						.includeIntrospectionTypes(true)
						.includeScalarTypes(true)
						.includeSchemaDefinition(true)
						.includeDirectiveDefinitions(true)
						.useAstDefinitions(true)
		).print(schema);

		try {
			Files.writeString(outputFile, schemaString);
		} catch (IOException | JacksonException e) {
			throw new RuntimeException(e);
		}
	}
}
