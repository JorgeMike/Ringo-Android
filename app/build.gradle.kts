import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.rudoestudio.tiempofuera"
    compileSdk = 36

    defaultConfig {
        // ID permanente en Google Play: no cambiarlo después de publicar.
        applicationId = "com.rudoestudio.tiempofuera"
        // 29 = Android 10: los eventos ACTIVITY_RESUMED/PAUSED de UsageStats que usa M3.
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // Firma de "beta": llave de pruebas fuera del repo (~/.android/tiempo-fuera-beta.properties).
    // No es la llave de Play: un APK beta no se actualiza a la versión de Play, pero con su sufijo
    // de paquete conviven en el mismo teléfono.
    val firmaBeta = file(System.getProperty("user.home") + "/.android/tiempo-fuera-beta.properties")
        .takeIf { it.exists() }
        ?.let { archivo -> Properties().apply { archivo.inputStream().use { load(it) } } }
    signingConfigs {
        if (firmaBeta != null) {
            create("beta") {
                storeFile = file(firmaBeta.getProperty("storeFile"))
                storePassword = firmaBeta.getProperty("storePassword")
                keyAlias = firmaBeta.getProperty("keyAlias")
                keyPassword = firmaBeta.getProperty("keyPassword")
            }
        }
    }
    // tiempo-fuera-api: las pruebas van contra staging; solo la versión publicada toca producción.
    buildTypes {
        debug {
            buildConfigField("String", "API_URL", "\"https://ringo-api-staging.ringo-9b3.workers.dev/\"")
        }
        release {
            buildConfigField("String", "API_URL", "\"https://ringo-api-production.ringo-9b3.workers.dev/\"")
            isMinifyEnabled = false
        }
        // APK para compartir con testers: igual que release (sin herramientas de desarrollo,
        // cobra la protección apagada), pero contra staging y con otro paquete y nombre.
        create("beta") {
            initWith(getByName("release"))
            buildConfigField("String", "API_URL", "\"https://ringo-api-staging.ringo-9b3.workers.dev/\"")
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            signingConfig = signingConfigs.findByName("beta")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        // AppLogger usa android.util.Log: en tests de JVM regresa valores por defecto.
        unitTests.isReturnDefaultValues = true
        // Robolectric (tests de Room) necesita los recursos de Android.
        unitTests.isIncludeAndroidResources = true
    }
}

ksp {
    // El esquema de cada versión de la base se versiona en git: lo necesitan las migraciones.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging) // solo se activa en debug (RedModule)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.glance.appwidget) // widget de la pantalla de inicio (M13.2)
    // Lagartijas (M6.9): cámara frontal y detección de rostro (ML Kit vía Play Services).
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.pose) // lagartijas viendo el cuerpo (M16.9)
    implementation(libs.androidx.exifinterface) // girar la foto de la misión de color (M6.8)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    testImplementation(libs.junit)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.work.testing)
}
