import java.util.Properties

plugins {
   alias(libs.plugins.android.application)
   id("com.google.gms.google-services")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun secret(name: String): String? =
    localProperties.getProperty(name) ?: project.findProperty(name)?.toString()

android {
    namespace = "com.jayanidukaushalya.myticketsbyhewas"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.jayanidukaushalya.myticketsbyhewas"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["MAPS_API_KEY"] = secret("MAPS_API_KEY") ?: ""
        buildConfigField("String", "API_BASE_URL", "\"${secret("API_BASE_URL") ?: "http://10.0.2.2:3000/api/"}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.fragment)

    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)

    implementation(platform("com.google.firebase:firebase-bom:34.11.0"))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.play.services.auth)
    
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.runtime)

    implementation(libs.recyclerview)
    implementation(libs.swipe.refresh)
    implementation(libs.glide)

    implementation(libs.google.maps)
    implementation("com.github.PayHereDevs:payhere-android-sdk:v3.0.17")

    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    implementation("com.google.zxing:core:3.5.3")

    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.mlkit.barcode)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
