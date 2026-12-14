pluginManagement {
	repositories {
		// Resolve dependencies through the CI mirror before the Plugin Portal can redirect them to Central.
		// https://github.com/wildmountainfarms/solarthing/issues/274
		mavenCentral()
		gradlePluginPortal()
	}
}

dependencyResolutionManagement {
	versionCatalogs {
		create("libs") {
			from(files("../gradle/libs.versions.toml"))
		}
	}
}

rootProject.name = "buildSrc"
