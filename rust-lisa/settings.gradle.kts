plugins {
    // downloads the JDK required by the java toolchain (see build.gradle.kts) when it is not installed locally
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "rust-lisa"
