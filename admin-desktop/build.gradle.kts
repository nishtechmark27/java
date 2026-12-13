import org.gradle.internal.os.OperatingSystem

plugins {
    java
    application
}

group = "com.driverent.admin"
version = "1.0.0"

repositories {
    mavenCentral()
}

val javafxVersion = "25.0.5.1"
val os = OperatingSystem.current()
val arch = System.getProperty("os.arch").lowercase()
val javafxPlatform = when {
    os.isWindows -> "win"
    os.isMacOsX && (arch.contains("aarch64") || arch.contains("arm64")) -> "mac-aarch64"
    os.isMacOsX -> "mac"
    else -> "linux"
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

dependencies {
    implementation("org.openjfx:javafx-base:$javafxVersion:$javafxPlatform")
    implementation("org.openjfx:javafx-graphics:$javafxVersion:$javafxPlatform")
    implementation("org.openjfx:javafx-controls:$javafxVersion:$javafxPlatform")
    implementation("org.openjfx:javafx-fxml:$javafxVersion:$javafxPlatform")

    implementation("com.google.code.gson:gson:2.11.0")
    implementation("org.slf4j:slf4j-api:2.0.16")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.16")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("com.driverent.admin.Launcher")
    applicationDefaultJvmArgs = listOf(
        "--enable-native-access=ALL-UNNAMED",
        "-Dfile.encoding=UTF-8"
    )
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    manifest {
        attributes["Main-Class"] = "com.driverent.admin.Launcher"
    }
}
