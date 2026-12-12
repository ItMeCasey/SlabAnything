plugins {
    java
}

allprojects {
    group = property("mod_group") as String
    version = property("mod_version") as String

    repositories {
        maven { url = rootProject.file(".gradle/mavenizer/repo").toURI() }
        mavenCentral()
        maven { url = uri("https://maven.fabricmc.net/") }
        maven { url = uri("https://maven.neoforged.net/releases") }
        maven { url = uri("https://maven.minecraftforge.net/") }
        maven {
            url = uri("https://libraries.minecraft.net/")
            metadataSources { artifact() }
        }
    }
}

subprojects {
    apply(plugin = "java")

    val defaultJavaVersion = (project.property("java_version") as String).toInt()
    val targetJavaVersion = if (project.name.contains("26_")) 25 else defaultJavaVersion

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(targetJavaVersion))
        }
        withSourcesJar()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(targetJavaVersion)
    }
}

val modVersionStr = property("mod_version") as String

extra["releaseName"] = "SlabAnything"
apply(from = "gradle/release-jars.gradle")
