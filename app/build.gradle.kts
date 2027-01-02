import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.tarotcultural"
    compileSdk = 36

    // Compras: «no» (todo abierto), «si» (Google Play) o «prueba» (tienda simulada,
    // solo en debug). Se enciende con -Pventas=si cuando el producto exista en la consola.
    val ventas = (project.findProperty("ventas") as String?) ?: "no"
    require(ventas in listOf("no", "si", "prueba")) { "ventas debe ser no, si o prueba; llegó «$ventas»" }
    defaultConfig {
        // Identificador permanente en Google Play (arcanapp.app al revés). El
        // namespace del código sigue siendo com.tarotcultural: no se ve fuera.
        applicationId = "app.arcanapp"
        minSdk = 26
        targetSdk = 36
        versionCode = 19
        versionName = "0.15.0"
        buildConfigField("String", "VENTAS", "\"$ventas\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // Sin comprimir: el modelo apenas gana con la compresión y así se lee
    // directamente del APK, sin copiarlo (ver OnnxCardClassifier).
    androidResources { noCompress += "onnx" }
    // Un APK por arquitectura para instalar a mano: el del teléfono (arm64) no
    // carga las bibliotecas del emulador. Google Play usa el AAB y reparte solo.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = false
        }
    }

    // Firma de lanzamiento: la clave vive fuera del repositorio, en
    // ~/.arcanapp/firma.properties. Sin ese archivo (CI, otro PC) la versión de
    // lanzamiento sale sin firmar y nada se rompe.
    val firma = File(System.getProperty("user.home"), ".arcanapp/firma.properties")
    if (firma.exists()) {
        val p = Properties().apply { firma.inputStream().use { load(it) } }
        signingConfigs {
            create("subida") {
                storeFile = file(p.getProperty("storeFile"))
                storePassword = p.getProperty("storePassword")
                keyAlias = p.getProperty("keyAlias")
                keyPassword = p.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // La tienda simulada se instala junto a la app de verdad, sin pisarla.
            if (ventas == "prueba") applicationIdSuffix = ".prueba"
        }
        release {
            signingConfigs.findByName("subida")?.let { signingConfig = it }
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Compose UI
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Coroutines + Flow
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Room (persistencia local)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // CameraX (captura). 1.5+: las anteriores fallan al abrir la cámara en Android 16+
    // (perfil de rango dinámico 8192 desconocido); la 1.3 incluso cierra la app.
    implementation("androidx.camera:camera-core:1.5.3")
    implementation("androidx.camera:camera-camera2:1.5.3")
    implementation("androidx.camera:camera-lifecycle:1.5.3")
    implementation("androidx.camera:camera-view:1.5.3")

    // ML Kit Text Recognition ON-DEVICE (motor OCR del MVP; sin red)
    implementation("com.google.mlkit:text-recognition:16.0.1")
    // Modelo de visión local (assets/vision, fuera del repositorio).
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.22.0")

    // Compras dentro de la app (pago único). Ver docs/COBROS.md.
    implementation("com.android.billingclient:billing:9.2.1")

    // Serialización (semilla de conocimiento y salida del pipeline de corpus)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Tests unitarios (JVM puro: dominio sin dependencias Android)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
