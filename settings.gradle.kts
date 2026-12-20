rootProject.name = "MoripaFishing"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        // PacketEvents は Maven Central に無いため、CodeMC から取得する
        maven("https://repo.codemc.io/repository/maven-releases/") {
            content { includeGroup("com.github.retrooper") }
        }
        // WorldEdit は Maven Central に無いため、EngineHub から取得する
        maven("https://maven.enginehub.org/repo/") {
            content {
                includeGroupAndSubgroups("com.sk89q.worldedit")
                // WorldEdit の POM が参照する BOM
                includeGroupAndSubgroups("org.enginehub")
            }
        }
    }
}

include("bukkit", "api")
include("integrations:world-lifecycle")
include("integrations:weather")
include("integrations:worldedit")
include("addons:catch-announce")
include("addons:chum")
include("addons:region-view")
