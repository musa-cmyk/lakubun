plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val nomorBuild = providers.gradleProperty("buildNumber").getOrElse("1").toInt()

android {
    namespace = "com.musacmyk.lakubun"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.musacmyk.lakubun"
        minSdk = 26
        targetSdk = 35
        versionCode = nomorBuild
        versionName = "1.0.$nomorBuild"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Satu kunci tetap dari GitHub Secrets supaya versi baru bisa menimpa versi lama.
    val kunci = System.getenv("LAKUBUN_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
    signingConfigs {
        if (kunci != null) create("lakubun") {
            storeFile = kunci
            storeType = "pkcs12"
            storePassword = System.getenv("LAKUBUN_KEY_PASS")
            keyAlias = "lakubun"
            keyPassword = System.getenv("LAKUBUN_KEY_PASS")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (kunci != null) "lakubun" else "debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
