package me.retrodaredevil.solarthing.server.security;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configures Spring Security for SolarThing Server.
 * If OAuth2 related beans are available, they are used for configuration,
 * but this class always ensures that the absence of OAuth2 beans or configuration is allowed.
 */
@Configuration
@EnableWebSecurity
@NullMarked
public class SecurityConfig {
	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			@Nullable ClientRegistrationRepository clientRegistrationRepository,
			@Nullable JwtDecoder jwtDecoder
	) {
		http
				.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
				// Existing GraphQL clients send requests without a CSRF token.
				.csrf(csrf -> csrf.ignoringRequestMatchers("/graphql"))
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.anonymous(Customizer.withDefaults())
				.logout(logout -> logout.logoutSuccessUrl("/"));

		if (clientRegistrationRepository != null) {
			http.oauth2Login(login -> login.clientRegistrationRepository(clientRegistrationRepository).defaultSuccessUrl("/"));
		}
		if (jwtDecoder != null) {
			http.oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt -> jwt.decoder(jwtDecoder)));
		}
		return http.build();
	}
}
