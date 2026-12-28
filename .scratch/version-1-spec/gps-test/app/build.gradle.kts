plugins {
    id("com.android.application")
}

android {
    namespace = "com.andydyer.medisc.gpstest"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.andydyer.medisc.gpstest"
        // The watch has API 37. API 36 lets us check the app on the phone emulator.
        minSdk = 36
        targetSdk = 37
        versionCode = 1
        versionName = "1"
    }
}

dependencies {
    // Only for the comparison run with the fused location provider.
    implementation("com.google.android.gms:play-services-location:21.4.0")
    // Only to see if the phone is connected.
    implementation("com.google.android.gms:play-services-wearable:20.0.1")
    implementation("androidx.wear:wear-ongoing:1.1.1")
    implementation("androidx.core:core-ktx:1.20.0")
}
