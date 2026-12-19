plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ir.sakhtgah56.taghvimshift"
    compileSdk = 34

    defaultConfig {
        applicationId = "ir.sakhtgah56.taghvimshift"
        minSdk = 26
        targetSdk = 34
        versionCode = 7
        versionName = "2.2.0"

        buildConfigField(
            "String",
            "TRACKER_URL",
            "\"${project.findProperty("trackerBaseUrl") ?: ""}\"",
        )
        buildConfigField(
            "String",
            "TRACKER_KEY",
            "\"${project.findProperty("trackerKey") ?: ""}\"",
        )

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("stable") {
            storeFile = rootProject.file("keystore/taghvim-debug.jks")
            storePassword = "taghvim123"
            keyAlias = "taghvim"
            keyPassword = "taghvim123"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("stable")
        }
        release {
            signingConfig = signingConfigs.getByName("stable")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    debugImplementation("androidx.compose.ui:ui-tooling")
}