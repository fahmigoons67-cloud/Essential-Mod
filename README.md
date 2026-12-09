# RelayChat (Relay)

Relay is a Minecraft Fabric mod for Minecraft 1.21.11.

## Supported build

- Minecraft: 1.21.11
- Loader: Fabric
- Java: 21
- Output: `Relay-Fabric-1.21.11.jar`

This repository's Gradle settings and GitHub Actions workflow are configured for this target only. Forge, NeoForge, and other Minecraft versions are not included in the active build.

## Build locally

```bash
./gradlew :1.21.11-fabric:remapJar --no-daemon
```

The remapped JAR is produced under `versions/1.21.11-fabric/build/libs/`.

## Project status

Relay is an initial rebrand and modification of Essential. Some shared upstream implementation, package names, and compatibility code remain because removing them without replacing dependent functionality can break the mod. The active build target is Fabric 1.21.11 only.

## Attribution and licensing

This project is based on Essential. Preserve applicable author notices and comply with the rights holder's licensing and permissions. Do not assume that the source is freely redistributable.
