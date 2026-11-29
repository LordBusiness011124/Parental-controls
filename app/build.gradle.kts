plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.hackathon.parentalcontrols"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hackathon.parentalcontrols"
        minSdk = 29
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"
        // Firebase AI Logic config comes from gradle properties / local.properties (never committed). Empty = AI disabled.
        // The Firebase API key is a project identifier protected by App Check, not a Gemini secret; no Gemini key is embedded.
        fun cfg(name: String) = (project.findProperty(name) as String?)?.replace("\"", "") ?: ""
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${cfg("firebase.projectId")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${cfg("firebase.appId")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${cfg("firebase.apiKey")}\"")
        buildConfigField("String", "GEMINI_MODEL", "\"${cfg("gemini.model")}\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
        // For device labs (for example Samsung Remote Test Lab) that refuse to install any app declaring a device-administrator
        // receiver: identical to debug, but app/src/lab/AndroidManifest.xml removes the receiver. Build with ./gradlew :app:assembleLab
        create("lab") {
            initWith(getByName("debug"))
            matchingFallbacks += listOf("debug")
        }
    }
    sourceSets.getByName("lab").java.srcDir("src/debug/java")   // the debug App Check provider
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")
    buildFeatures { compose = true; buildConfig = true }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    implementation(libs.firebase.ai.ondevice)
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    "labImplementation"(libs.firebase.appcheck.debug)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.compose.ui.tooling)

    androidTestImplementation(libs.androidx.test.ext)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.room.runtime)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
