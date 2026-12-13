package me.retrodaredevil.solarthing.server.exceptions;

import org.jspecify.annotations.NullMarked;

@NullMarked
public class SolarThingConfigurationException extends RuntimeException {
	public SolarThingConfigurationException(String message) {
		super(message);
	}

	public SolarThingConfigurationException(String message, Throwable cause) {
		super(message, cause);
	}
}
