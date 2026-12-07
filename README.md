# SGEX

SGEX is the Silent Gear add-on project for Minecraft 1.21.1 and NeoForge.

## Build

The project uses Java 21, Gradle 8.8, and ModDevGradle 2.0.149. The required
development dependencies are Silent Gear 1.21.1-4.2.2 and Silent Lib 10.6.0,
resolved from CurseMaven by their published file IDs.

```sh
./gradlew compileJava
./gradlew build
```

The build artifact is written to `build/libs/`.
