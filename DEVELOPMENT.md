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


### Development in the `program` directory

[Native installs](https://docs.solarthing.org/en/latest/quickstart/install/native.html), while not recommended,
can be useful for development purposes.
Simply make your code changes, then run `./compile_and_move.sh`.
This updates [solarthing.jar](program/solarthing.jar),
which allows you to use any of the [program](./program) directory subdirectories for your development.


## Project Structure

### Modules

* [core](core) Contains the core set of code used by all other subprojects
* [client](client) Contains code for the main SolarThing JAR
* [server](server) Contains code for the Server SolarThing JAR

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

### Naming

Use standard Java naming conventions. Use `myCoolId` instead of `myCoolID` and use `myCoolDb` instead of `myCoolDB`.

Exceptions:
* `myIODevice` not `myIoDevice`
* `myPVCurrent` not `myPvCurrent`
* `myKWH` not `myKwh`
* `myAH` not `myAh`
* There may be more exceptions already present

Although it may be ideal to be able and go back to "correct" these historical decisions to allow for better consistency, changing them would result in confusion and more inconsistencies.

### Timer/Timeout Conventions
The SolarThing codebase has to deal with timers and timeouts. If you just need a timeout (ex: do something after 5 seconds),
use `System.nanoTime()`. `System.nanoTime()` will not jump around if the clock of the system is changed, so by using this
obscure bugs can be prevented. In many cases, you need an absolute time that is consistent across systems. This is where it's
OK to use `System.currentTimeMillis()` or `Instant.now()`.

So:
* Use `System.nanoTime()` for timeouts and timers that can work with relative time
* Use `System.currentTimeMillis()` or `Instant.now()` if you need an absolute time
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
* In tests, prefer to create implementations of interfaces rather than mocking them. This applies especially for Spring beans!
  * Using Mockito is discouraged!



