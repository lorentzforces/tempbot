# TempBot
*A basic Discord bot*

TempBot was originally created as a temperature-conversion bot. As time goes on, more ~~memes~~ features will be added.

[The main code entry point is in Bot.java.](./src/main/java/tempbot/Bot.java)

This project uses hard tabs. [You can adjust the visual tab size in Github's web UI by appending `?ts=4` to the URL of the file you are viewing.](https://github.com/tiimgreen/github-cheat-sheet#adjust-tab-space)

## Building the Project

### Requirements:

- an internet connection to download dependencies (only on first build or when dependencies have changed)
- Java `23` executables available to Gradle

To build the project without running it, you can run the following command:
```
./gradlew clean build
```

The output is a single file named `tempbot.jar` in the project's root directory and includes all dependencies.

The logging level is by default set to its more-verbose `DEV` mode and directs to standard output. You may check the code for alternative options, but for development the default options in the example configuration file are probably what you want.

## Running the project

You can run the project via gradle using the following command:
```
./gradlew run
```

Because of how Gradle incremental builds work, this will first compile any changed files before running.

At the most basic level, running the project requires running `java -jar <path-to-output-jar>` in a directory with a valid `client.yml` file. All configuration is contained within `client.yml`; there is no need to set any environment variables or system properties.

Most configuration can be overridden with environment variables. Check the `ConfigLoader` class for details.

[An example client.yml is provided in the root directory of this project.](./client.example.yml) You will need to fill in the relevant fields with a valid `secret` value for a valid Discord application. [Discord's application dashboard can be found here.](https://discord.com/developers/applications)

## Running Tests

You can run all tests with the following command:
```
./gradlew test
```

## Measuring message throughput

Run `./gradlew benchmarkMessages` without a Discord token or a client configuration.
The benchmark replays six synthetic messages through `BotEventHandler.onMessageReceived`
on one thread: plain chat, a temperature, multiple temperatures with a duplicate,
an out-of-range temperature, a non-eager unit, and a message from another bot.

After three warm-up rounds it reports five rounds of 120,000 events and the median
events per second. Each round checks for 60,000 queued replies with non-empty output.
Compare runs on the same machine and JVM. This measures the callback, including
parsing and formatting, with prebuilt events, pre-stripped text and in-memory replies.
It excludes Discord delivery, rate limits, and per-message debug logging.
