import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val smtpProps = Properties().apply {
    val f = rootProject.file("smtp.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun propQuoted(key: String): String {
    val raw = (smtpProps.getProperty(key) ?: "").trim()
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
    return "\"$raw\""
}

android {
    namespace = "com.example.myapplication"
    compileSdk {
        version = release(37)
    }

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.myapplication"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "SMTP_EMAIL", propQuoted("giathub.smtp.email"))
        buildConfigField("String", "SMTP_APP_PASSWORD", propQuoted("giathub.smtp.appPassword"))

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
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
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.core)
    implementation(libs.recyclerview)
    implementation(libs.fragment)
    implementation(libs.osmdroid)
    implementation(libs.play.services.location)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}