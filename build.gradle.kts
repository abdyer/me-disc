plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    // The Android plugin has built-in Kotlin. This line selects the Kotlin version.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}

// A test run can uninstall the app and delete all rounds. Thus these tasks operate only on an emulator.
val serial = providers.environmentVariable("ANDROID_SERIAL").orElse("")
subprojects {
    tasks.matching { it.name.startsWith("uninstall") || (it.name.startsWith("connected") && "Test" in it.name) }.configureEach {
        val target = serial
        doFirst {
            check(target.get().startsWith("emulator-")) {
                "$name operates only on an emulator. Use ./test-emulator.sh. It never touches the real phone or watch."
            }
        }
    }
}
