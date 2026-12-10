pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net")
        maven("https://maven.architectury.dev/")
        maven("https://repo.essential.gg/repository/maven-public")
        maven("https://maven.minecraftforge.net")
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

rootProject.name = "Essential"
rootProject.buildFileName = "root.gradle.kts"

include(":elementa:statev2")
include(":elementa:layoutdsl")
include(":gui:elementa")
include(":gui:essential")
include(":gui:vigilance")

include(":api")
project(":api").buildFileName = "root.gradle.kts"

val subprojects = listOf(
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

for (fullName in subprojects) {
    include(fullName)
    project(fullName).projectDir = file("subprojects" + fullName.replace(':', '/'))
}

val version = "1.21.11-fabric"
include(":$version")
project(":$version").apply {
    projectDir = file("versions/$version")
    buildFileName = "../../build.gradle.kts"
}

include(":api:$version")
project(":api:$version").apply {
    projectDir = file("versions/api/$version")
    buildFileName = "../../../api/build.gradle.kts"
}
