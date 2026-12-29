group = "com.ericgrandt.totaleconomy"
version = "1.0.0"

dependencies {
    compileOnly(libs.adventure)
    testImplementation(libs.junit.jupiter.api)

    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks {
    test {
        useJUnitPlatform()
    }
}
