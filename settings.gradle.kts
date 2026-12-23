pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "ReMind"

include(":app")
include(":core:model")
include(":core:game-api")
include(":core:designsystem")
include(":core:data")
include(":engine:sudoku")
include(":engine:mindgames")
