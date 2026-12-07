import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version "2.3.20"
    id("dev.kikugie.loom-back-compat")
    id("maven-publish")
}

version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "eh-api"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    else -> JavaVersion.VERSION_21
}

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    if (sc.current.parsed >= "26.1") {
        loomx.applyMojangMappings()
    } else {
        mappings("net.fabricmc:yarn:${sc.properties["deps.yarn"]}:v2")
    }

    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${sc.properties["deps.kotlin_loader"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
}

java {
    withSourcesJar()
    toolchain {
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion.toInt())
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(requiredJava.majorVersion.toInt())
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.fromTarget(requiredJava.majorVersion))
}

tasks.processResources {
    val javaVer = requiredJava.majorVersion.toString()
    val props = mapOf(
        "version" to project.version.toString(),
        "minecraft" to sc.properties["mod.mc_compat"] as String,
        "loader" to Regex("\\d+\\.\\d+").find(sc.properties["deps.fabric_loader"] as String)!!.value,
        "kotlin_loader_version" to sc.properties["deps.kotlin_loader"] as String,
        "java" to javaVer,
    )
    inputs.properties(props)
    filteringCharset = "UTF-8"
    filesMatching("fabric.mod.json") { expand(props) }
    filesMatching("*.mixins.json") { expand("java" to javaVer) }
}

tasks.register<Copy>("buildAndCollect") {
    group = "build"
    description = "Builds the mod jar and sources jar and copies them to build/libs/<mod version>/"
    from(
        loomx.modJar.flatMap { it.archiveFile },
        tasks.named<org.gradle.api.tasks.bundling.Jar>("sourcesJar").flatMap { it.archiveFile },
    )
    into(rootProject.layout.buildDirectory.dir("libs/${sc.properties["mod.version"]}"))
}

tasks.jar {
    from("LICENSE") {
        rename { "${it}_${project.base.archivesName.get()}" }
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            groupId = sc.properties["mod.group"] as String
            artifactId = "eh-api"
            version = project.version.toString()
            from(components["java"])
        }
    }

    repositories {
        maven {
            name = "mavenRepo"
            url = rootProject.layout.buildDirectory.dir("maven-repo").get().asFile.toURI()
        }
    }
}