plugins {
    id("java")
    id("application")
    id("antlr")
    id("jacoco") // coverage reports
    id("com.diffplug.spotless") version "7.0.3"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

spotless {
    isEnforceCheck = false
    encoding(Charsets.UTF_8)
    lineEndings = com.diffplug.spotless.LineEnding.UNIX

    java {
        leadingSpacesToTabs()
        importOrder()
        removeUnusedImports()
        eclipse().configFile(file("${rootProject.projectDir}/spotless-formatting.xml"))
        target("src/**/*.java")
        targetExclude(
            "**/build/generated/**/*.java",
            "**/build/generated-src/**/*.java",
            "**/target/generated-sources/**/*.java"
        )
    }

    antlr4 {
        target("src/*/antlr/**/*.g4")
        antlr4Formatter()
    }
}

// Apply code-style tasks
apply(from = "code-style.gradle.kts")

application {
    mainClass.set("it.unipr.RustLiSA")
}

// GitHub Packages credentials: the git-ignored .env file next to this script (see .env.example),
// then the gpr.user/gpr.key Gradle properties and the USERNAME/TOKEN environment variables
val dotenv: Map<String, String> = file(".env").takeIf { it.exists() }
    ?.readLines()
    ?.map { it.trim() }
    ?.filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
    ?.associate { line ->
        val (key, value) = line.split("=", limit = 2)
        key.trim() to value.trim().removeSurrounding("\"").removeSurrounding("'")
    } ?: emptyMap()

fun credential(dotenvKey: String, property: String, env: String): String? =
    dotenv[dotenvKey]?.takeIf { it.isNotEmpty() }
        ?: project.findProperty(property) as String?
        ?: System.getenv(env)

repositories {
    mavenCentral()
    maven {
        name = "GitHubPackages"
        url = uri("https://maven.pkg.github.com/lisa-analyzer/lisa")
        credentials {
            username = credential("GITHUB_USERNAME", "gpr.user", "USERNAME")
            password = credential("GITHUB_TOKEN", "gpr.key", "TOKEN")
        }
    }
}

dependencies {
    antlr("org.antlr:antlr4:4.8-1")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    implementation("org.apache.commons:commons-lang3:3.9")
    implementation("io.github.classgraph:classgraph:4.8.175")
    implementation("io.github.lisa-analyzer:lisa-sdk:1.0")
    implementation("io.github.lisa-analyzer:lisa-analyses:1.0")
    implementation("io.github.lisa-analyzer:lisa-program:1.0")
}

// ANTLR
tasks.named<org.gradle.api.plugins.antlr.AntlrTask>("generateGrammarSource") {
    maxHeapSize = "64m"
    arguments.addAll(listOf("-visitor", "-no-listener"))

    doLast {
        copy {
            from("build/generated-src/antlr/main/")
            include("*.*")
            into("build/generated-src/antlr/main/it/unipr/rust/antlr")
        }
        project.delete(fileTree("build/generated-src/antlr/main") {
            include("*.*")
        })
    }
}

// TEST CONFIGURATION
tasks.test {
    useJUnitPlatform()
    testLogging {
        showStandardStreams = false
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// COVERAGE (generated parser excluded)
tasks.named<JacocoReport>("jacocoTestReport") {
    dependsOn(tasks.test)
    classDirectories.setFrom(sourceSets.main.get().output.classesDirs.map {
        fileTree(it) { exclude("it/unipr/rust/antlr/*") }
    })
}

