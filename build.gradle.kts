plugins {
    java
    application
    id("me.champeau.jmh") version "0.7.2"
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
    // JMH
    implementation("org.openjdk.jmh:jmh-core:1.36")
    // processeur d'annotations JMH (nécessaire pour générer le code JMH)
    annotationProcessor("org.openjdk.jmh:jmh-generator-annprocess:1.36")

    // si tu veux exécuter les benchs via CompletableFuture.runAsync par défaut ; sinon garde propre
    testImplementation("junit:junit:4.13.2")
}

// Optionnel : préciser la version JMH au plugin
jmh {
    jmhVersion.set("1.36")
}

application {
    // tu peux garder ou enlever selon que tu veux exécuter une main custom.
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
