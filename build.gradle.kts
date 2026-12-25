import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.jetbrains.gradle.ext.Gradle
import org.jetbrains.gradle.ext.compiler
import org.jetbrains.gradle.ext.runConfigurations
import org.jetbrains.gradle.ext.settings
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val modName: String by ext.properties
val modId: String by ext.properties
val modGroup: String by ext.properties
val subVersion: String by ext.properties
val repositoryLink: String by ext.properties
val kotlinVersion: String = libs.versions.kotlinVersion.get()
val annotationsVersion: String = libs.versions.annotationsVersion.get()
val coroutinesVersion: String = libs.versions.coroutinesVersion.get()
val serializationVersion: String = libs.versions.serializationVersion.get()
val modDescription: String by ext.properties
val modVersion: String by lazy { "$kotlinVersion.$subVersion" }

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:${libs.versions.kotlinVersion}")
    }
}

plugins {
    java
    kotlin("jvm") version libs.versions.kotlinVersion
    id("com.gradleup.shadow") version "9.6.0"
    id("com.gtnewhorizons.retrofuturagradle") version "2.0.10"
    id("org.jetbrains.gradle.plugin.idea-ext") version "1.4.1"
    `maven-publish`
}

version = modVersion
group = modGroup

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
        vendor.set(JvmVendorSpec.AZUL)
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
    }
}

minecraft {
    mcVersion.set("1.12.2")

    // MCP Mappings
    mcpMappingChannel.set("stable")
    mcpMappingVersion.set("39")

    // Set username here, the UUID will be looked up automatically
    username.set("Developer")

    injectedTags.put("VERSION", modVersion)
    injectedTags.put("MOD_NAME", modName)
    injectedTags.put("MOD_ID", modId)
}

val shade = configurations.create("shade")

configurations {
    implementation.get().extendsFrom(shade)
}

repositories {
    maven {
        name = "CleanroomMC Maven"
        url = uri("https://maven.cleanroommc.com")
    }
    mavenLocal()
}

dependencies {
    shade("org.jetbrains.kotlin:kotlin-stdlib-jdk8:$kotlinVersion")
    shade("org.jetbrains.kotlin:kotlin-reflect:$kotlinVersion")
    shade("org.jetbrains:annotations:$annotationsVersion")
    shade("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutinesVersion")
    shade("org.jetbrains.kotlinx:kotlinx-coroutines-jdk8:$coroutinesVersion")
    shade("org.jetbrains.kotlinx:kotlinx-serialization-core:$serializationVersion")
    shade("org.jetbrains.kotlinx:kotlinx-serialization-json:$serializationVersion")
}

tasks.injectTags.configure {
    outputClassName.set("${modGroup}.Tags")
}

tasks.withType<ShadowJar> {
    archiveBaseName.set(modName)
    archiveClassifier.set("")
    archiveVersion.set(modVersion)
    configurations = listOf(project.configurations.shadow.get())

    exclude("module-info.class", "META-INF/maven/**", "META-INF/proguard/**", "META-INF/versions/**")

    finalizedBy("reobfJar")
}

tasks.withType<ProcessResources> {
    filesMatching("mcmod.info") {
        expand(
            "modVersion" to modVersion,
            "mcversion" to "1.12.2",
            "modname" to modName,
            "modid" to modId,
            "modname" to modName,
            "link" to repositoryLink,
            "description" to modDescription
        )
    }
}

tasks.withType<Jar> {
    duplicatesStrategy = DuplicatesStrategy.INCLUDE

    manifest.attributes(
        "FMLCorePluginContainsFMLMod" to "true",
        "FMLCorePlugin" to "io.github.chaosunity.forgelin.preloader.ForgelinPlugin"
    )

    from(provider {
        shade.map {
            if (it.isDirectory) {
                it
            } else {
                zipTree(it)
            }
        }
    })
}

tasks.withType<AbstractTestTask>().configureEach {
    // FIXME: Investigate whether we need the test or not.
    failOnNoDiscoveredTests = false
}

idea {
    module {
        inheritOutputDirs = true
    }
    project {
        settings {
            runConfigurations {
                add(Gradle("1. Run Client").apply {
                    setProperty("taskNames", listOf("runClient"))
                })
                add(Gradle("2. Run Server").apply {
                    setProperty("taskNames", listOf("runServer"))
                })
                add(Gradle("3. Run Obfuscated Client").apply {
                    setProperty("taskNames", listOf("runObfClient"))
                })
                add(Gradle("4. Run Obfuscated Server").apply {
                    setProperty("taskNames", listOf("runObfServer"))
                })
            }
            compiler.javac {
                afterEvaluate {
                    javacAdditionalOptions = "-encoding utf8"
                    moduleJavacAdditionalOptions = mutableMapOf(
                        (project.name + ".main") to tasks.compileJava.get().options.compilerArgs.joinToString(" ") { "\"$it\"" }
                    )
                }
            }
        }
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = modGroup
            artifactId = modName
            version = modVersion
            from(components["java"])
        }
    }
    repositories {
        maven {
            name = "CleanroomMaven"
            url = uri("https://repo.cleanroommc.com/releases")
            credentials(PasswordCredentials::class)
            authentication {
                create<BasicAuthentication>("basic")
            }
        }
    }
}

tasks.named("compilePatchedMcKotlin") {
    dependsOn("decompressDecompiledSources")
}

tasks.named("compileInjectedTagsKotlin") {
    dependsOn("injectTags")
}

tasks.named("compileMcLauncherKotlin") {
    dependsOn("createMcLauncherFiles")
}

tasks.named("processIdeaSettings").configure {
    dependsOn("injectTags")
}
