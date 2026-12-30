plugins {
    alias(libs.plugins.android.application)
}

// Keep generated Java and resources out of OneDrive's synced file placeholders.
val localData = providers.environmentVariable("LOCALAPPDATA").orNull
val synced = rootDir.toPath().any { it.toString().startsWith("OneDrive", ignoreCase = true) }
if (synced && localData != null) {
    val checkout = rootDir.absolutePath.hashCode().toUInt().toString(16)
    layout.buildDirectory.set(file("$localData/Pioneer6/$checkout/app"))
}

android {
    namespace = "com.example.androidapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.androidapp"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }


    buildTypes {
        debug {
            buildConfigField(
                "String",
                "API_URL",
                "\"http://127.0.0.1:5288/\""
            )
        }

        release {
            val url = providers.gradleProperty("wellnessApiUrl")
                .getOrElse("https://127.0.0.1/")

            buildConfigField("String", "API_URL", "\"$url\"")

            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    androidTestImplementation(libs.androidx.test.core)
    implementation(libs.material)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
