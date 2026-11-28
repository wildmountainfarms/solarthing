# Contributing

Thanks for taking an interest in contributing to SolarThing!


## Bugs, feature requests, and discussions

Issues should be opened on https://github.com/wildmountainfarms/solarthing/issues.
There, you can report bugs, join or start discussions of new features, or simply discuss SolarThing.


## Contributing new features via merge requests

New features should be first talked about on our issues page, https://github.com/wildmountainfarms/solarthing/issues

In general, scrutiny of new features comes down to maintainability of those features, especially the maintainability of data stored in the database.
(Data is typically stored in JSON, and database migrations for historical data are difficult to do!)

Documentation for new features is usually not required immediately, but should always be done before the feature is relied upon by others.
https://docs.solarthing.org/en/latest/


### New device support

When possible, configuration of SolarThing for new devices should use the `request` program type,
which allows for reuse of much of the setup code.


### New packet types

Supporting new packet types should be scrutinized more than support for a new device, although...

...new device support usually implies that new packet types are added to SolarThing.
The introduction of new packets will likely be scrutinized to ensure correctness and completeness.
Completeness is generally important because an incomplete packet may require updates to its shape in the future,
introducing nullable properties to support old data which can be annoying to maintain.


## AI usage

AI usage is allowed, but "vibe coding" may result in merge requests being rejected.
The person proposing changes owns those changes and must thoroughly understand them.

Readability and maintainability of the code are of utmost importance.
If usage of AI reduces readability or maintainability of proposed changes, those changes may be rejected.

Maintainability also includes ones own knowledge to understand the code.
If a large feature requiring many changes is proposed, someone needs to understand the new code being introduced so they are able to maintain it and.


## Development

See [DEVELOPMENT.md](DEVELOPMENT.md) for guidance during development.
