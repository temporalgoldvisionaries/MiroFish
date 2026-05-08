plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.chaquo.python") version "15.0.1"
}

android {
    namespace = "com.mirofish.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mirofish.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
}

chaquopy {
    defaultConfig {
        version = "3.11"
        pip {
            // Core Flask server
            install("flask==3.0.3")
            install("flask-cors==4.0.1")
            // LLM & APIs
            install("openai==1.45.0")
            install("zep-cloud==3.13.0")
            install("python-dotenv==1.0.1")
            install("pydantic==2.8.2")
            // File parsing (pure Python PDF alternative)
            install("pdfminer.six==20231228")
            install("charset-normalizer==3.3.2")
            install("chardet==5.2.0")
            // Note: camel-oasis/camel-ai are NOT Chaquopy-compatible (PyTorch dependency).
            // The Android simulation runner (simulation_runner_android.py) is used instead.
        }
    }
    sourceSets {
        getByName("main") {
            // Include backend/app so "from app import create_app" resolves
            python.srcDirs("src/main/python", "../../backend")
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    debugImplementation(libs.androidx.ui.tooling)
}
