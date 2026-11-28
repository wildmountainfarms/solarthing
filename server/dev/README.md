# SolarThing `server` development

This directory contains configuration for running the `SolarThingGraphQLApplication` IntelliJ run configuration.
This folder "owns" SolarThing Server configuration files for development and also "owns" a docker compose stack including Grafana and Dex.

## Git-tracked files in this directory

* `.gitignore` ignores files with `custom` in the name (explained below)
* `config/application.properties` referred to by `SolarThingGraphQLApplication` run config
* `config/couchdb-local.json` referred to by `application.properties`
* `README.md` this file

## Custom Files

Any files in this directory containing `custom` are gitignored.
For instance, you may create `config/couchdb-custom.json` if you need a custom CouchDB file.
You can also create `config/application-custom.properties` (which is referenced in the `SolarThingGraphQLApplication` run config).

## Using `config/application-custom.properties`

If you wish to change the CouchDB URL being used while running the `SolarThingGraphQLApplication`,
simply create `config/application-custom.properties` and the file will automatically be picked up.

## Docker Compose Stack

The Docker Compose stack contains Grafana and Dex, both of which should be automatically configured for you.
Dex is the identity provider that is great for development.
It has two users set up
* lavender@localhost
* amber@localhost

Both users have a password of `password`.

This stack should be brought up manually:
```console
user@solarthing:~/solarthing/server/dev/compose$ docker compose up -d
```
