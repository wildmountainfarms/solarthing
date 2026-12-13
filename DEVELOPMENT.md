# Development

This file contains information, tips, and tricks for how to develop SolarThing.
See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines around contributing to the project.


## Environment Setup

Java 25 is required.

Refer to [client development](client/dev/README.md) or [server development](server/dev/README.md)
to find and understand existing configuration files within the project that help with development.
Note that run configurations are provided for IntelliJ, but no other IDEs at this time.

### Development with an IDE

IntelliJ is the recommended IDE to use for developing SolarThing.
[Run configurations](.idea/runConfigurations) are tracked in git,
so a cloned `solarthing` repository opened in IntelliJ gives you access to run configurations designed for the project!

#### Recommended IntelliJ setup

Install plugins:
* https://plugins.jetbrains.com/plugin/22807-spring-graphql

Settings
* Build, Execution, Deployment > Compiler
    * Build Tools > Gradle > Gradle JVM
        * Set to "Project SDK"
* Most settings should be automatically populated with configuration from the `.idea` folder
* Version Control > GitToolBox > Blame
    * Enable "Show blame while debugging"
* Editor > File and Code Templates
    * Ensure that "Scheme" is set to "Project" and not "Default"

### Development in the `program` directory

[Native installs](https://docs.solarthing.org/en/latest/quickstart/install/native.html), while not recommended,
can be useful for development purposes.
Simply make your code changes, then run `./compile_and_move.sh`.
This updates [solarthing.jar](program/solarthing.jar),
which allows you to use any of the [program](./program) directory subdirectories for your development.


## Project Structure

### Modules

* [core](./core) Contains the core set of code used by all other subprojects
* [client](./client) Contains code for the main SolarThing JAR
* [server](./server) Contains code for the Server SolarThing JAR

### Key classes

* [PacketHandler](core/src/main/java/me/retrodaredevil/solarthing/packets/handling/PacketHandler.java) an interface with many implementations to save to different databases
  * Has implementations for CouchDB, InfluxDB. Other implementations exist to facilitate the precise handling of packet collections and may take other `PacketHandler`s as arguments.
* [SolarMain](client/src/main/java/me/retrodaredevil/solarthing/program/SolarMain.java) The entrypoint for the SolarThing program


## Code Conventions

### Immutability
Immutability is preferred over mutability.
Immutable objects are easier to validate for null and often make compile-time null-safety _possible_.

### Nullability
NullAway is used to enforce null-safety at compile-time.
* All classes should be annotated with `@NullMarked`. Do not null-mark at the package level.
* Do not-null annotate local variables (except for annotating generic parameters if necessary)
* Nested/inner classes do not need to be `@NullMarked`. Their null-marked enclosing class implies this.

### Formatting

You can set your editor up with [Editor Config](https://www.editorconfig.org) to work with the [.editorconfig file](.editorconfig)
* Use 1 tab for indentation
* 2 tabs for a continuation indent
* Note indentation style may differ for non-Java files (which is why using `.editorconfig` is important)

### Naming

Use standard Java naming conventions. Use `myCoolId` instead of `myCoolID` and use `myCoolDb` instead of `myCoolDB`.

Exceptions:
* `myIODevice` not `myIoDevice`
* `myPVCurrent` not `myPvCurrent`
* `myKWH` not `myKwh`
* `myAH` not `myAh`
* There may be more exceptions already present

Although it may be ideal to be able and go back to "correct" these historical decisions to allow for better consistency, changing them would result in confusion and more inconsistencies.

### Clock, time, and timezones

* If timestamp retrieval and timezone information is needed, pass a `Clock`
* If only timestamp retrieval is needed, pass an `InstantSource`
* If only timezone information is needed, pass a `ZoneId`

If you see a `Clock` somewhere, you may assume that its timezone is configured the same as the configuration specifies (in the case of SolarThing Client program).
Currently, SolarThing Server is configured to use the system timezone, but that could change at anytime, so a `ZoneId` or `Clock` you are given should be considered the source of truth.
Additionally, a `InstantSource`/`Clock` can be considered the source of truth for getting a timestamp.

### Timer/Timeout Conventions
The SolarThing codebase has to deal with timers and timeouts. If you just need a timeout (ex: do something after 5 seconds),
use `System.nanoTime()`. `System.nanoTime()` will not jump around if the clock of the system is changed, so by using this
obscure bugs can be prevented. In many cases, you need an absolute time that is consistent across systems. This is where it's
OK to use `System.currentTimeMillis()` or `Instant.now()`.

So:
* Use `System.nanoTime()` for timeouts and timers that can work with relative time
* Use `InstantSource#instant()` or `Clock#instant()` if you need absolute time.
  * Older code may use `System.currentTimeMillis()` or `Instant.now()`, but those should be migrated away from
* Suffix your variable names. So instead of `long lastRunTimestamp`, it should be `long lastRunTimestampMillis` (for an epoch millisecond value)

### Styling
```javascript
if(true){ // OK
}
if (true) { // OK
}
if (true){ // OK
}
if(true) { // OK
}
```
Any of those styles will work. You will see throughout the code that it is pretty inconsistent.
This is because I don't have a preference and I don't really notice much of a difference.

But...
```javascript
if( true ){ // NOT OK
}
```

### Misc conventions
* Use `java.nio.file` rather than `java.io`.
* Additions to `.gitignore` are encouraged! Please add custom additions to the end of the file.
* If a Spring bean such as a `JsonMapper` or `Clock` is available (they are available) use the injected bean instead of creating your own instance.
* In tests, prefer to create implementations of interfaces rather than mocking them. This applies especially for Spring beans!
  * Using Mockito is discouraged!



