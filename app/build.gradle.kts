plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)

}

android {
    namespace = "com.hexachess.threeplayer"

    // 1. Update Compile SDK to 36
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hexachess.threeplayer"
        minSdk = 26

        // 2. Update Target SDK to 36
        targetSdk = 36

        versionCode = 11
        versionName = "3.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
    }
    buildToolsVersion = "36.0.0"
}

dependencies {
    // 1. THE FIX: Force stable versions to resolve the API 37/AGP 9.1 metadata errors
    constraints {
        // Force Lifecycle to a version compatible with API 35
        implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
        implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
        implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

        // Force Compose to a version compatible with API 35 and AGP 8.9.0
        implementation("androidx.compose.ui:ui:1.7.6")
        implementation("androidx.compose.ui:ui-graphics:1.7.6")
        implementation("androidx.compose.ui:ui-text:1.7.6")
        implementation("androidx.compose.runtime:runtime:1.7.6")
        implementation("androidx.compose.runtime:runtime-saveable:1.7.6")
        implementation("androidx.compose.foundation:foundation:1.7.6")
    }

    // 2. Standard Dependencies (using version catalogs/libs if available)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Ensure these specific ones follow our forced versions
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation(libs.kotlinx.serialization.json)

    // ... your other dependencies (navigation, gson, coroutines, etc.)

    // 3. Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
