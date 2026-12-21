pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":core")
include(":acorn_app")
include(":cwmars_app")
include(":hemlock_app")
include(":indiana_app")
include(":mo_app")
include(":noble_app")
include(":owwl_app")
include(":pines_app")
include(":sagecat_app")

// include assets/pro module if it is checked out
if (file("assets/pro/build.gradle.kts").exists() || file("assets/pro/build.gradle").exists()) {
    include(":assets:pro")
}
include(":assets:opensource")
