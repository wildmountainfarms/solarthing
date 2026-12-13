package me.retrodaredevil.solarthing.server.config;

import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@NullMarked
public class ApplicationConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationConfig.class);

	@Bean
	public Clock clock() {
		// Time zone within SolarThing Server application is simply the system default!
		ZoneId zoneId = ZoneId.systemDefault();
		LOGGER.debug("Using timezone: {}", zoneId);
		return Clock.system(zoneId);
	}
}
