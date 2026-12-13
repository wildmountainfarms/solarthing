package me.retrodaredevil.solarthing.server.graphql.service.web;

import me.retrodaredevil.solarthing.util.JacksonUtil;
import okhttp3.Cookie;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

@NullMarked
class CouchDbDatabaseAuthorizationTest {

	@Test
	void test() {
		ObjectMapper objectMapper = JacksonUtil.defaultMapper();
		String output = objectMapper.writeValueAsString(CouchDbDatabaseAuthorization.create(
				new Cookie.Builder()
						.name("AuthSession")
						.value("mybase64datahere")
						.expiresAt(System.currentTimeMillis() + 5000)
						.hostOnlyDomain("localhost")
						.path("/")
						.build()
		));
		System.out.println(output);
	}

	@Test
	void testCreate() {
		CouchDbDatabaseAuthorization.create("db.example.com", "AuthSession=mysecrethere; expires=Tue, 07 Jun 2022 04:11:52 GMT; path=/; httponly");
	}
}
