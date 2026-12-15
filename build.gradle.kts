plugins {
    java
    alias(libs.plugins.shadow)
}

group = "cc.baka9"
version = providers.gradleProperty("releaseVersion").get()
description = "A comprehensive login plugin for Minecraft servers supporting Bukkit, BungeeCord, and Velocity"

val javaToolchainVersion = providers.gradleProperty("javaToolchainVersion").get().toInt()
val targetJavaVersion = providers.gradleProperty("targetJavaVersion").get().toInt()
val projectEncoding = providers.gradleProperty("projectEncoding").get()

subprojects {
    apply(plugin = "java-library")
    group = rootProject.group
    version = rootProject.version

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion = JavaLanguageVersion.of(javaToolchainVersion)
    }
    configurations.named("compileClasspath") {
        // Velocity API 4.3.1 的消费变体要求 JVM 25；实际字节码由 options.release 固定为 targetJavaVersion。
        attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, javaToolchainVersion)
    }
    tasks.withType<JavaCompile>().configureEach {
        options.encoding = projectEncoding
        options.release.set(targetJavaVersion)
        options.compilerArgs.addAll(listOf("-Xlint:deprecation", "-Xlint:unchecked"))
    }
    tasks.named<ProcessResources>("processResources") {
        val properties = mapOf("version" to project.version.toString())
        filteringCharset = "UTF-8"
        inputs.properties(properties)
        filesMatching(listOf("plugin.yml", "bungee.yml", "velocity-plugin.json")) {
            expand(properties)
        }
    }
}

dependencies {
    implementation(project(":bukkit"))
    implementation(project(":bungee"))
    implementation(project(":velocity"))
}

java.toolchain.languageVersion = JavaLanguageVersion.of(javaToolchainVersion)

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveClassifier.set("")
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    exclude("META-INF/LICENSE*", "LICENSE*", "NOTICE*")
    relocate("com.google.protobuf", "cc.baka9.catseedlogin.libs.protobuf")
}

tasks.register("printProjectInfo") {
    val projectName = project.name
    val projectVersion = project.version.toString()

    doLast {
        println("name=$projectName")
        println("version=$projectVersion")
    }
}
