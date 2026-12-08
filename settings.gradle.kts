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

rootProject.name = "Escaner3D"

include(":app")
include(":core:model")
include(":core:designsystem")
include(":feature:home")
include(":feature:device")
include(":feature:capture")
include(":feature:ar")
