# TPoD-SMP-Core

Minecraft Paper SMP server plugin, current version **1.0.42**, including its matching resource pack **1.13**.

## Project contents

- `src/main/java/de/maxzwo/tpodsmp/`: Java sources embedded in the current plugin JAR.
- `src/main/resources/`: default plugin configuration and descriptor.
- `build-base/TPoD-SMP-Core-1.0.38.jar`: historical binary base needed by the supplied incremental build setup.
- `build.py`: original incremental build script from the source snapshot.
- `resourcepack/TPoD-SMP-Ressourcenpaket-1.13.zip`: client resource pack.
- `dist/TPoD-SMP-Core-1.0.42.jar`: current compiled server plugin.

## Requirements

Java JDK 26, compatible Paper 26.3 API and WorldGuard and any other dependencies used by the source. The build script is provided from a prior snapshot, and may require adjustment for the current layout. A clean build from this archive has **not** been verified.

## Installing

Copy the JAR from `dist/` into your Paper server `plugins/` directory, update the resource-pack URL and SHA1 in the server configuration, and restart the server.

Do not commit passwords, tokens, private keys or server player data.
