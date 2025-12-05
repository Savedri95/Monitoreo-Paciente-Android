// Archivo: app/build.gradle.kts

plugins {
    // Plugins necesarios
    id("com.android.application")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.sistemademonitoreodepacientesencasa"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.sistemademonitoreodepacientesencasa"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        multiDexEnabled = true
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

    // Configuración de Java 17
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {

    // Dependencias Generales
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation(libs.activity)
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")

    // Firebase
    implementation("com.google.firebase:firebase-database:21.0.0")
    implementation("com.google.firebase:firebase-auth:23.0.0")
    implementation("com.google.android.gms:play-services-auth:21.0.0")

    // PAHO MQTT (Módulos CORRECTOS para Android Service y TLS)
    implementation("org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5")
    implementation("org.eclipse.paho:org.eclipse.paho.android.service:1.1.1") {
        // Exclusión necesaria para compatibilidad con Android Service
        exclude(group = "com.android.support")
    }

    // ⚠️ DEPENDENCIA ELIMINADA:
    // implementation("androidx.legacy:legacy-support-v4:1.0.0")
    // Se elimina legacy-support-v4 para evitar conflictos con el servicio Paho.

    // MultiDex
    implementation("androidx.multidex:multidex:2.0.1")
}