plugins {
    id("net.neoforged.moddev") version "2.0.150"
}

neoForge {
    version = property("mc_26_1_2_neoforge") as String

    runs {
        create("client") {
            client()
            val smoke = System.getProperty("slabanything.smokeExit")
            if (smoke != null) {
                systemProperty("slabanything.smokeExit", smoke)
            }
            programArguments.addAll("--width", "1280", "--height", "720")
        }
    }

    mods {
        create("slabanything") {
            sourceSet(sourceSets.main.get())
        }
    }
}

sourceSets {
    main {
        java.srcDirs(
            rootProject.file("core/src/main/java"),
            rootProject.file("shared/common/src/main/java"),
            rootProject.file("shared/neoforge/src/main/java"),
            rootProject.file("shared/neoforge_26_x/src/main/java"),
            rootProject.file("shared/neoforge_26_1_2/src/main/java"),
            rootProject.file("shared/v26_x/src/main/java"),
            rootProject.file("shared/v26_1_2/src/main/java"),
            rootProject.file("shared/v26_3_base/src/main/java")
        )
        resources.srcDirs(
            rootProject.file("shared/common/src/main/resources"),
            rootProject.file("shared/neoforge/src/main/resources"),
            rootProject.file("shared/v26_x/src/main/resources")
        )
    }
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand("version" to project.version)
    }
}

dependencies {
}

