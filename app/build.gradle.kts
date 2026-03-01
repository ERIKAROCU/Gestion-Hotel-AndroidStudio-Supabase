plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

// TRUCO FINAL: Usamos un 'Alias' (apodo) para evitar conflictos con la palabra 'java'
import java.util.Properties as MisPropiedades
import java.io.FileInputStream as MiInputStream

// --- ZONA DE CARGA DE CLAVES ---
val misCredenciales = MisPropiedades()
val archivoLocal = rootProject.file("local.properties")

if (archivoLocal.exists()) {
    // Usamos el apodo 'MiInputStream'
    misCredenciales.load(MiInputStream(archivoLocal))
}

// Limpieza de claves (quita comillas y espacios)
val cleanUrl = (misCredenciales.getProperty("SUPABASE_URL") ?: "").replace("\"", "").trim()
val cleanKey = (misCredenciales.getProperty("SUPABASE_KEY") ?: "").replace("\"", "").trim()

android {
    namespace = "com.example.hotelmanager"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.hotelmanager"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Inyectamos las variables limpias
        buildConfigField("String", "SUPABASE_URL", "\"$cleanUrl\"")
        buildConfigField("String", "SUPABASE_KEY", "\"$cleanKey\"")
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

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    // Supabase
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.auth)
    implementation(libs.supabase.functions)
    implementation(libs.ktor.client)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}