# SolarThing `client` development

This folder contains configuration to help test development of the `client` module, which contains the main entrypoint for Solarthing itself.
This folder "owns" the configuration for testing development of the `client` module and "owns" the CouchDB docker compose stack.

To configure SolarThing for production/every day use, instead refer to https://docs.solarthing.org/en/latest/quickstart/config/index.html

This document assumes you are using IntelliJ as your IDE, but note that many of the run configs referenced here can easily be created in your IDE of choice
by understanding the command arguments. Reference files in [/.idea/runConfigurations](../../.idea/runConfigurations)


## "Special" files

You will find files in this directory that are "special" in that they are hard coded into git-tracked configuration such as
* IntelliJ run configurations
* Other tracked configuration

For instance, [config/mate/base.json](config/mate/base.json) is configured within `SolarMain run mate` IntelliJ run configuration.

Not all "special" files are tracked in git. For instance, you will need to create a `config/couchdb-dev.json` file,
as it is referenced by [config/mate/base.json](config/mate/base.json).

Non-tracked special files in this directory are placed in [.gitignore](.gitignore).

## Setting up CouchDB

Just like the documentation says when setting up SolarThing, setup is required to use CouchDB.

Go ahead and navigate to the [compose](./compose) directory to run the below command,
or navigate to [compose/docker-compose.yml](compose/docker-compose.yml) and click a "run" button in your IDE.
```console
user@solarthing:~/solarthing/client/dev/compose$ docker compose up -d
```

Now, navigate to http://localhost:5894/_utils
Login with admin:password credentials, and then navigate to http://localhost:5984/_utils/#/changePassword to change your password.
Then, either put those credentials in `config/couchdb-dev.json`, or create a new admin at http://localhost:5984/_utils/#changePassword/nonode@nohost
and use those credentials.

If you need to, run this to generate a good password:
```sh
pwgen -s 32 1
```

Now create `config/couchdb-dev.json`, and add username and password properties like so:
```json
{
  "type": "couchdb",
  "config": {
    "url": "http://localhost:5984",
    "username": "your admin username",
    "password": "your admin password"
  }
}
```

Now that CouchDB is running, and you have your admin credentials in `config/couchdb-dev.json`,
run the `SolarMain run CouchDB setup` IntelliJ run config.
It will prompt you to press enter and give input through the console window.
When asked for the username of the "uploader" user, simply enter `uploader`.
For the password, either use the same password as earlier or generate a new password unique to your uploader user.
After this, you will be prompted for a "manager" user. I recommend entering `uploader` to avoid the need to store/remember another password.

Now update `config/couchdb-dev.json` with your "uploader" username/password.
The admin username/password should not be needed from here on out, but keep it handy as it should be used to access the web UI.


## Usage of scripts

The `scripts/input.txt` file is referred to from `config/script-file-follow-io.json`,
which is configured by default when testing through the `SolarMain` IntelliJ run configuration,
since it uses `config/mate/base.json`

```console
user@solarthing:~/solarthing/client/dev/scripts$ ./virtual_mate.sh > input.txt
```


## Running the application

With IntelliJ set up and an active process writing to [scripts/input.txt](scripts/input.txt),
simply run `SolarMain run mate` IntelliJ run configuration.

