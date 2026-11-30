import com.android.build.api.dsl.LibraryExtension

plugins {
    id("breezy.library")
    kotlin("plugin.serialization")
}

configure<LibraryExtension> {
    namespace = "breezyweather.domain"

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(projects.weatherUnit)
    implementation(libs.annotation.jvm)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.bundles.test)
    testRuntimeOnly(libs.junit.platform)
}
