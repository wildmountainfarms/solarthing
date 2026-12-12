package me.retrodaredevil.solarthing.server;

import org.jspecify.annotations.NullMarked;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@NullMarked
public class ApplicationConfig {

	@Bean
	public Clock clock() {
		// Time zone within SolarThing Server application is simply the system default!
		return Clock.systemDefaultZone();
	}
}
