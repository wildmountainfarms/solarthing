package me.retrodaredevil.solarthing.server.integration;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests in this file make assertions about how the model view controller (MVC) will respond depending on headers, tokens, etc.
 * A test-only {@link JwtDecoder} accepts a fixed token for the HTTP authentication tests.
 * <p>
 * Note that the tests here do not necessarily represent "it should always behave this way",
 * but rather ensure behavior does not change unintentionally.
 */
@SpringBootTest(properties = {
		"spring.security.oauth2.client.registration.test.client-id=solarthing",
		"spring.security.oauth2.client.registration.test.client-secret=test-secret",
		"spring.security.oauth2.client.registration.test.authorization-grant-type=authorization_code",
		"spring.security.oauth2.client.registration.test.redirect-uri={baseUrl}/login/oauth2/code/{registrationId}",
		"spring.security.oauth2.client.provider.test.authorization-uri=https://auth.example.test/authorize",
		"spring.security.oauth2.client.provider.test.token-uri=https://auth.example.test/token"
})
@TestPropertySource("/test.properties")
@Import(SecurityHttpTest.JwtTestConfiguration.class)
@NullMarked
class SecurityHttpTest {
	@Autowired
	private WebApplicationContext context;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	void validBearerTokenAuthenticatesTheRequest() throws Exception {
		mvc.perform(get("/").header(AUTHORIZATION, "Bearer valid-token"))
				.andExpect(authenticated().withUsername("grafana"));
	}

	@Test
	void invalidBearerTokenReturnsUnauthorized() throws Exception {
		mvc.perform(get("/").header(AUTHORIZATION, "Bearer invalid-token"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void oauth2LoginRequiresAnExplicitVisitToTheAuthorizationEndpoint() throws Exception {
		mvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(unauthenticated());
		mvc.perform(get("/oauth2/authorization/test"))
				.andExpect(status().is3xxRedirection())
				.andExpect(header().string("Location", startsWith("https://auth.example.test/authorize?")));
	}

	@Test
	void logoutRequiresCsrfAndReturnsToTheHomePage() throws Exception {
		mvc.perform(post("/logout")).andExpect(status().isForbidden());
		mvc.perform(post("/logout").with(csrf())).andExpect(redirectedUrl("/"));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class JwtTestConfiguration {
		@Bean
		JwtDecoder jwtDecoder() {
			return token -> {
				if (!"valid-token".equals(token)) {
					throw new BadJwtException("Invalid token");
				}
				return Jwt.withTokenValue(token)
						.header("alg", "RS256")
						.subject("grafana")
						.build();
			};
		}
	}
}
