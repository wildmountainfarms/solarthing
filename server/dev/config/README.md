# Dev Local Config

This directory contains configuration for running the `SolarThingGraphQLApplication` IntelliJ run configuration.

## Git-tracked files in this directory

* `.gitignore` ignores files with `custom` in the name (explained below)
* `application.properties` referred to by `SolarThingGraphQLApplication` run config
* `couchdb-local.json` referred to by `application.properties`
* `README.md` this file

## Custom Files

Any files in this directory containing `custom` are gitignored.
You may create `couchdb-custom.json` if you need a custom CouchDB file.
You can also create `application-custom.properties` (which is referenced in the `SolarThingGraphQLApplication` run config).

## Using `application-custom.properties`

If you wish to change the CouchDB URL being used while running the `SolarThingGraphQLApplication`,
simply create `application-custom.properties` and the file will automatically be picked up.
