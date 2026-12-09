import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "cl.carrerarentable"
    compileSdk = 36

    defaultConfig {
        applicationId = "cl.kmrentable.app"
        minSdk = 26
        targetSdk = 36
        // En GitHub Actions se pasa -PbuildNumber=<n> y cada compilación queda como versión 1.<n>.
        val buildNumber = (project.findProperty("buildNumber") as String?)?.toIntOrNull() ?: 1
        versionCode = buildNumber
        versionName = "1.$buildNumber"
    }

    // Firma fija para que cada versión se pueda instalar encima de la anterior.
    // En GitHub Actions la clave vive en la caché privada del workflow (no en el código)
    // y llega por variables de entorno. Sin ellas (compilación local) se usa la firma de depuración.
    val keystorePath = System.getenv("KMR_KEYSTORE")
    val keystorePass = System.getenv("KMR_STORE_PASS")
    val fixedSigning = if (keystorePath != null && keystorePass != null) {
        signingConfigs.create("kmrentable") {
            storeFile = file(keystorePath)
            storePassword = keystorePass
            keyAlias = "kmrentable"
            keyPassword = keystorePass
        }
    } else null

    // Clave de SUBIDA para Google Play (secreto de GitHub, ver play/CLAVE-DE-SUBIDA.md).
    // Google Play vuelve a firmar la app con su propia clave; esta solo identifica nuestras subidas.
    val uploadPath = System.getenv("KMR_UPLOAD_KEYSTORE")
    val uploadPass = System.getenv("KMR_UPLOAD_PASS")
    val uploadSigning = if (uploadPath != null && uploadPass != null) {
        signingConfigs.create("playUpload") {
            storeFile = file(uploadPath)
            storePassword = uploadPass
            keyAlias = "kmrentable-upload"
            keyPassword = uploadPass
        }
    } else null

    buildTypes {
        debug {
            // El APK se firma con la clave de subida (no vence); si no está, con la clave de la caché.
            (uploadSigning ?: fixedSigning)?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = false
            signingConfig = uploadSigning ?: fixedSigning ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":core"))
    // Reconocimiento de texto en imágenes, modelo incluido en la app (funciona sin internet).
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
