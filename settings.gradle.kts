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
        maven { url = uri("agent-sdk-host-fixture/build/phase22-artifact-repository") }
        google()
        mavenCentral()
    }
}

rootProject.name = "FunctionsTodo"
include(":app")
include(":functions-api")
include(":explorer")
include(":explorer-smoke-provider")
