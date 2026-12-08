import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

val signingPropertiesFile = rootProject.file("keystore.properties")
val signingProperties = Properties()
val releaseSigningEnabled = signingPropertiesFile.isFile

if (releaseSigningEnabled) {
    signingPropertiesFile.inputStream().use(signingProperties::load)

    val requiredSigningKeys = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    val missingSigningKeys = requiredSigningKeys.filter {
        signingProperties.getProperty(it).isNullOrBlank()
    }
    if (missingSigningKeys.isNotEmpty()) {
        throw GradleException(
            "Faltan claves requeridas en keystore.properties: ${missingSigningKeys.joinToString()}"
        )
    }

    val keystoreFile = File(signingProperties.getProperty("storeFile"))
    if (!keystoreFile.isAbsolute) {
        throw GradleException("La clave storeFile debe ser una ruta absoluta a un archivo existente.")
    }
    if (!keystoreFile.isFile) {
        throw GradleException("El archivo de keystore indicado por storeFile no se encuentra.")
    }
}

android {
    namespace = "ia.ankherth.bluetalic"
    compileSdk = 36

    defaultConfig {
        applicationId = "ia.ankherth.bluetalic"
        minSdk = 33
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (releaseSigningEnabled) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = File(signingProperties.getProperty("storeFile"))
                    storePassword = signingProperties.getProperty("storePassword")
                    keyAlias = signingProperties.getProperty("keyAlias")
                    keyPassword = signingProperties.getProperty("keyPassword")
                }
            }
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
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}