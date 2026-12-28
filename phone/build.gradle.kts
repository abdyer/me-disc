import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val appVersion = providers.gradleProperty("medisc.version").get().toInt()

// The real API key is in secrets.properties. A build without it shows only the plain drawing.
val mapsKey = Properties().apply {
    listOf("local.defaults.properties", "secrets.properties")
        .map(rootProject::file)
        .filter { it.exists() }
        .forEach { file -> file.inputStream().use(::load) }
}.getProperty("MAPS_API_KEY")

android {
    namespace = "com.andydyer.medisc"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.andydyer.medisc"
        // Only for a check on an older emulator: -Pmedisc.minSdk=36.
        minSdk = providers.gradleProperty("medisc.minSdk").orNull?.toInt() ?: 37
        targetSdk = 37
        versionCode = appVersion
        versionName = appVersion.toString()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["mapsApiKey"] = mapsKey
        buildConfigField("boolean", "HAS_MAPS_KEY", (mapsKey != "NO_KEY").toString())
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    buildTypes {
        release {
            // The debug key of the Mac signs all builds. Never replace this key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

android.testOptions.unitTests.isReturnDefaultValues = true

room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(project(":shared"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.coroutines.android)
    implementation(libs.room.runtime)
    implementation(libs.sqlite.bundled)
    ksp(libs.room.compiler)
    implementation(libs.play.wearable)
    implementation(libs.maps.compose)
    implementation(libs.play.maps)

    testImplementation(libs.junit)
    // The database tests run on the Mac, thus they need the SQLite library for the Mac.
    testImplementation(libs.sqlite.bundled.jvm)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    debugImplementation(libs.compose.ui.test.manifest)
}
