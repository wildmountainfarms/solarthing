package me.retrodaredevil.solarthing.server.security.authentication;

import org.jspecify.annotations.NullMarked;

import static java.util.Objects.requireNonNull;

/// Represents details about an API key.
/// At the time of writing, all [UsernamePasswordAuthenticationToken#getPrincipal()] values should be of this type
/// (since the only time [UsernamePasswordAuthenticationToken#getPrincipal()] is used if for JWT tokens).
@NullMarked
public record SolarThingAuthApiKey(
		String name
) {
	public SolarThingAuthApiKey {
		requireNonNull(name, "name");
	}
}
