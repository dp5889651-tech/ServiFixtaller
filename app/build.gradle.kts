plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// URL del servidor (API). Prioridad: -PapiUrl=...  >  variable de entorno API_URL  >  emulador local.
//  - Emulador contra tu PC:            http://10.0.2.2:5001/
//  - Servidor en la nube (producción): https://TU-APP.up.railway.app/
val apiUrl: String = (
    (project.findProperty("apiUrl") as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv("API_URL")?.takeIf { it.isNotBlank() }
        ?: "http://10.0.2.2:5001/"
    ).let { if (it.endsWith("/")) it else "$it/" }

android {
    namespace = "com.servifix.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.servifix.app"
        minSdk = 24
        targetSdk = 34
        // En GitHub Actions cada compilación sube el número de versión para poder actualizar encima.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = System.getenv("GITHUB_REF_NAME")?.removePrefix("v")?.takeIf { it.isNotBlank() } ?: "1.0"

        // Dirección del servidor Flask (API de ServiFix).
        //  - Emulador de Android Studio: 10.0.2.2 apunta al PC donde corre Flask.
        //  - Celular físico: cambia por la IP LAN que imprime `python run.py`,
        //    por ejemplo "http://192.168.1.35:5001/"
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
    }

    // Firma del APK de release. En GitHub Actions las variables vienen de los "Secrets".
    // Si no existen (compilación local), se firma con la llave de debug para poder instalarlo igual.
    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_PATH")
            if (!ks.isNullOrBlank() && file(ks).exists()) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (signingConfigs.getByName("release").storeFile != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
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
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
