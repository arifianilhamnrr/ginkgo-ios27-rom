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

rootProject.name = "Glass27Apps"
include(
    ":liquid-glass-ui",
    ":launcher",
    ":voice-recorder",
    ":settings-app",
    ":photos",
    ":calendar",
    ":files",
    ":notes",
    ":messages",
    ":phone"
)
