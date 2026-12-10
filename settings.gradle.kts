pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Phone"

include(":cpanel-contract", ":cpanel-shared")
project(":cpanel-contract").projectDir = file("cpanel/cpanel-contract")
project(":cpanel-shared").projectDir = file("cpanel/cpanel-shared")

include(":app")
