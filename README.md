# RelayMod — Fabric 1.21.11

RelayMod is a Minecraft social client project based on the authorized Essential-Mod fork.

## Target
- Minecraft Java Edition 1.21.11
- Fabric
- Java 21

## Build
```bash
git clone --recurse-submodules https://github.com/fahmigoons67-cloud/Essential-Mod.git
cd Essential-Mod
./gradlew :1.21.11-fabric:build
```

The Fabric JAR is generated in `versions/1.21.11-fabric/build/libs/`.

GitHub Actions builds the Fabric 1.21.11 target on pushes, pull requests, and manual runs.

## Planned Relay features
- Friends and friend requests
- Private messages
- Relay-wide public chat shared across supported servers
- Relay community and group features

The public chat and account services require a separately hosted Relay backend.
