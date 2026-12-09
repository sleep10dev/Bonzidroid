import java.util.Properties

plugins {
    id("com.android.application")
}

// Assinatura de release: crie android/BonziBuddy/keystore.properties (fora do controle de versão)
// com storeFile, storePassword, keyAlias e keyPassword. Sem ele, o release sai sem assinatura.
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

android {
    namespace = "com.bonzibuddy.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.bonzibuddy.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 7
        versionName = "1.6"
    }
    signingConfigs {
        // Mesma chave pública de depuração dos APKs já distribuídos, para atualizar sem desinstalar.
        getByName("debug") {
            val shared = rootProject.file("build_manual/debug.keystore")
            if (shared.exists()) storeFile = shared
        }
        if (keystoreFile.exists()) create("release") {
            storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
