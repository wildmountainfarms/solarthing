package me.retrodaredevil.solarthing.server.security.authentication;

import org.jspecify.annotations.NullMarked;

@NullMarked
public enum SolarThingAuthType {
	OAUTH2,
	JWT,
	API_KEY,
	ANONYMOUS,
	
}
