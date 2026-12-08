plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nnok.magic8ball"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.nnok.answerball"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        // Only ship the two supported languages.
        resourceConfigurations += listOf("en", "bn")
    }

    // The release key lives outside the repo; CI passes it in through secrets.
    val keystore = System.getenv("RELEASE_KEYSTORE")
    if (keystore != null) {
        signingConfigs.create("release") {
            storeFile = file(keystore)
            storePassword = System.getenv("RELEASE_PASSWORD")
            keyAlias = "answerball"
            keyPassword = System.getenv("RELEASE_PASSWORD")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
}
