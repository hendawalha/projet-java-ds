plugins {
    java
    application
}

group = "com.concurrency"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Pas de dépendances externes pour l'instant
    // Tout est inclus dans Java standard
}

application {
    mainClass.set("com.concurrency.Main")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("--enable-preview")
}

tasks.withType<JavaExec> {
    jvmArgs = listOf("--enable-preview", "-Dfile.encoding=UTF-8")
    systemProperty("file.encoding", "UTF-8")
    standardInput = System.`in`
}