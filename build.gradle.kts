plugins {
    java
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
}

val base = file("dist/TPoD-SMP-Core-1.0.42.jar")
version = file("src/main/resources/plugin.yml").readLines().first { it.startsWith("version:") }.substringAfter(":").trim()

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.enginehub.org/repo/")
}

dependencies {
    paperweight.paperDevBundle("26.3.build.+")
    compileOnly(files(base))
    compileOnly("org.apache.logging.log4j:log4j-core:2.25.3")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.14@jar")
    compileOnly("com.sk89q.worldguard:worldguard-core:7.0.14@jar")
    compileOnly("com.sk89q.worldedit:worldedit-core:7.3.9@jar")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.3.9@jar")
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(26))
sourceSets.main { java.exclude("**/patch*/**") }
tasks.compileJava {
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
    from(zipTree(base)) {
        exclude("META-INF/MANIFEST.MF", "plugin.yml", "config.yml")
    }
}
