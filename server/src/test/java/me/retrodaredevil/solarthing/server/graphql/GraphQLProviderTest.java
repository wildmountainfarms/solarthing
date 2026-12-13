package me.retrodaredevil.solarthing.server.graphql;

import graphql.GraphQL;
import graphql.schema.GraphQLSchema;
import me.retrodaredevil.solarthing.packets.collection.DefaultInstanceOptions;
import me.retrodaredevil.solarthing.server.cache.CacheController;
import me.retrodaredevil.solarthing.server.graphql.solcast.SolcastConfig;
import me.retrodaredevil.solarthing.util.JacksonUtil;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.util.Collections;


@NullMarked
class GraphQLProviderTest {

	@Test
	void testGeneration() {
		ObjectMapper mapper = JacksonUtil.defaultMapper();
		Clock clock = Clock.systemDefaultZone();
		CacheController cacheController = new CacheController(null);
		GraphQLSchema schema = GraphQLProvider.createGraphQLSchemaGenerator(clock, mapper, OutputSchemaMain.createDummyDatabase(mapper), null, DefaultInstanceOptions.REQUIRE_NO_DEFAULTS, new SolcastConfig(Collections.emptyMap()), cacheController).generate();
		GraphQL.newGraphQL(schema).build();
	}
}
