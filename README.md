# Essential Mod — Fabric 1.21.11

This repository is configured to build the Fabric version of the mod for Minecraft 1.21.11 only.

## Build

Requires Java 21.

```bash
git clone --recurse-submodules https://github.com/fahmigoons67-cloud/Essential-Mod.git
cd Essential-Mod
./gradlew :1.21.11-fabric:build
```

The mod JAR is generated in `versions/1.21.11-fabric/build/libs/`.

GitHub Actions builds this target on pushes, pull requests, and manual runs.
