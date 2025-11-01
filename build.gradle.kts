plugins {
    kotlin("jvm") version "1.9.23"
    id("com.github.johnrengelman.shadow") version "8.1.1"
}

group = "me.grookee"
version = "1.0.0"

dependencies {
    compileOnly("org.spigotmc:spigot-api:1.8.8-R0.1-SNAPSHOT")
    implementation("redis.clients:jedis:5.1.1")
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

kotlin {
    jvmToolchain(8)
}

tasks {
    withType<Jar> {
        enabled = false
    }

    shadowJar {
        archiveFileName.set("Focus.jar")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        relocate("redis.clients", "me.grookee.focus.libs.redis")
        from("src/main/resources")
    }

    build {
        dependsOn(shadowJar)
    }
}
