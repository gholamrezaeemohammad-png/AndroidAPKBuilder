plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.hushkeyboard"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.hushkeyboard"
        minSdk = 28
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs = freeCompilerArgs + listOf("-Xlambdas=class", "-Xsam-conversions=class")
    }
    androidResources { noCompress += listOf("onnx") }
    packaging {
        jniLibs { useLegacyPackaging = true }
        resources { excludes += listOf("/META-INF/AL2.0", "/META-INF/LGPL2.1") }
    }
}
dependencies {
    implementation("com.github.k2-fsa.sherpa-onnx:sherpa-onnx:v1.13.5")
}
