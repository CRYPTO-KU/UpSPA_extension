plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val studyFixtureCertificate = providers.gradleProperty("upspaStudyFixtureCertSha256").orElse("")

android {
    namespace = "com.upspa.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.upspa.mobile"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-bootstrap"
        buildConfigField("boolean", "STUDY_BUILD", "false")
        buildConfigField("String", "STUDY_FIXTURE_CERT_SHA256", "\"\"")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        create("study") {
            initWith(getByName("debug"))
            isDebuggable = false
            applicationIdSuffix = ".study"
            versionNameSuffix = "-study"
            ndk.abiFilters.addAll(listOf("x86_64", "arm64-v8a"))
            buildConfigField("boolean", "STUDY_BUILD", "true")
            val fingerprint = studyFixtureCertificate.get().lowercase()
            require(fingerprint.isEmpty() || fingerprint.matches(Regex("[0-9a-f]{64}"))) {
                "upspaStudyFixtureCertSha256 must be a SHA-256 certificate fingerprint in hex"
            }
            buildConfigField("String", "STUDY_FIXTURE_CERT_SHA256", "\"$fingerprint\"")
        }
        release {
            isMinifyEnabled = false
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
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    testOptions {
        // The classifier tests reference Android types in signatures only. Default return values
        // turn an accidental call into a benign result instead of a stub exception, which keeps a
        // future mistake visible as a failed assertion rather than as an unrelated crash.
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(project(":ffi"))
    implementation("org.upspa:upspa-assetlink-verifier:1.0.0-SNAPSHOT")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.autofill)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
