pluginManagement {
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        maven("https://maven.aliyun.com/repository/central")
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net")
        // Shared Loom tooling resolves these build-time artifacts from Forge Maven; no Forge target is built.
        maven("https://maven.minecraftforge.net")
        maven("https://maven.architectury.dev/")
        maven("https://repo.essential.gg/repository/maven-public")
    }
}

includeBuild("build-logic")

if (!System.getenv().containsKey("NO_GIT_SUBMODULES")) {
    includeBuild("loader") {
        dependencySubstitution {
            substitute(module("gg.essential:loader-fabric")).using(project(":stage0:fabric"))
            substitute(module("gg.essential.loader:container-fabric")).using(project(":container:fabric"))
            substitute(module("gg.essential.loader:stage2-fabric")).using(project(":stage2:fabric"))
            substitute(module("gg.essential:mixin")).using(project(":mixin"))
        }
    }
}

rootProject.name = "RelayChat"
rootProject.buildFileName = "root.gradle.kts"

include(":elementa:statev2")
include(":elementa:layoutdsl")
include(":gui:elementa")
include(":gui:essential")
include(":gui:vigilance")

include(":api")
project(":api").buildFileName = "root.gradle.kts"

val sharedSubprojects = listOf(
    ":classloaders",
    ":clipboard",
    ":cosmetics",
    ":feature-flags",
    ":ice",
    ":immediatelyfast",
    ":infra",
    ":iris-api-stub",
    ":kdiscordipc",
    ":libs",
    ":lwjgl3",
    ":lwjgl3:impl",
    ":minecraft-auth",
    ":mod",
    ":plasmo",
    ":pseudotcp",
    ":quic-connector",
    ":services",
    ":services-impls",
    ":slf4j-to-log4j",
    ":utils",
    ":vigilance2",
)

for (fullName in sharedSubprojects) {
    include(fullName)
    project(fullName).projectDir = file("subprojects" + fullName.replace(':', '/'))
}

val target = "1.21.11-fabric"
include(":$target")
project(":$target").apply {
    projectDir = file("versions/$target")
    buildFileName = "../../build.gradle.kts"
}

include(":api:$target")
project(":api:$target").apply {
    projectDir = file("versions/api/$target")
    buildFileName = "../../../api/build.gradle.kts"
}
