plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

version = file("src/main/resources/plugin.yml").readLines().first { it.startsWith("version:") }.substringAfter(":").trim()

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.enginehub.org/repo/")
}

val legacy = sourceSets.create("legacy")
val generated = layout.buildDirectory.dir("assembled")
val assembleLegacy by tasks.registering(JavaExec::class) {
    dependsOn(legacy.classesTaskName)
    classpath = legacy.runtimeClasspath
    mainClass.set("BuildLegacy")
    args(generated.get().asFile.absolutePath)
    inputs.files(legacy.output)
    outputs.dir(generated)
    doFirst { project.delete(generated) }
}
tasks.named<JavaCompile>(legacy.compileJavaTaskName) {
    options.encoding = "UTF-8"
    options.isFork = true
    options.forkOptions.memoryMaximumSize = "3g"
}

dependencies {
    add(legacy.implementationConfigurationName, "org.ow2.asm:asm:9.9.1")
    paperweight.paperDevBundle("26.3.build.+")
    compileOnly(files(generated))
    compileOnly("org.apache.logging.log4j:log4j-core:2.25.3")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.14@jar")
    compileOnly("com.sk89q.worldguard:worldguard-core:7.0.14@jar")
    compileOnly("com.sk89q.worldedit:worldedit-core:7.3.9@jar")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.3.9@jar")
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(26))
sourceSets.main { java.exclude("**/patch*/**") }
tasks.compileJava {
    dependsOn(assembleLegacy)
    options.encoding = "UTF-8"
    options.release.set(25)
}
tasks.jar {
    archiveFileName.set("TPoD-SMP-Core-${project.version}.jar")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from("src/main/java/de/maxzwo/tpodsmp") {
        include("*.java")
        into("META-INF/tpod-smp-source")
    }
    from(assembleLegacy)
}
