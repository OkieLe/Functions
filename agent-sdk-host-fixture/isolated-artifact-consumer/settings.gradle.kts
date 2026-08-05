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
        maven { url = uri(providers.gradleProperty("artifactRepository").get()) }
        google()
        mavenCentral()
    }
}

rootProject.name = "phase22-isolated-artifact-consumer"
