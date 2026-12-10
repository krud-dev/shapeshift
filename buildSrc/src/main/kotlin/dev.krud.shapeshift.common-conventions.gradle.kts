plugins {
    kotlin("jvm")
}

repositories {
    mavenLocal()
    maven {
        url = uri("https://repo.maven.apache.org/maven2/")
    }
}

dependencies {
    // Kotlin
    implementation("org.jetbrains.kotlin:kotlin-stdlib")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    // Misc
    api("org.jetbrains:annotations:23.0.0")

    // Test
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("io.strikt:strikt-core:0.35.1")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

kotlin {
    // Published for JDK 17 and later, whatever JDK runs the build
    jvmToolchain(17)
}
