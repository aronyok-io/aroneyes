plugins {
    id("com.google.devtools.ksp")
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "io.aronyok.aroneyes"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.aronyok.aroneyes"
        minSdk = 29
        targetSdk = 35
        versionCode = 6
        versionName = "0.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    if (providers.gradleProperty("signRelease").orNull == "true") {
        val keyFile = file(providers.environmentVariable("ARONEYES_KEYSTORE").get()).canonicalFile
        require(keyFile.isFile && !keyFile.toPath().startsWith(rootDir.canonicalFile.toPath()))
        val secret = providers.environmentVariable("ARONEYES_PASSWORD").get()
        signingConfigs.create("distribution") {
            storeFile = keyFile
            storeType = "PKCS12"
            storePassword = secret
            keyAlias = "aroneyes"
            keyPassword = secret
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("distribution")
    }
    packaging {
        jniLibs.useLegacyPackaging = true
        dex.useLegacyPackaging = true
    }
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            isUniversalApk = true
        }
    }
    if (providers.gradleProperty("expanded").orNull=="true") {
        sourceSets.getByName("main").assets.srcDir("src/expanded/assets")
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation("androidx.room:room-runtime:2.8.5")
    ksp("androidx.room:room-compiler:2.7.1")
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    for (part in listOf("camera2", "lifecycle", "view")) {
        implementation("androidx.camera:camera-$part:1.4.2")
    }
    implementation("org.opencv:opencv:4.11.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
