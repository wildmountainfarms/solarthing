package me.retrodaredevil.solarthing.server.security.authentication;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record SolarThingAuthUser(
		String name,
		String email,
		String username
) {
}
