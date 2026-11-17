import java.util.Properties

plugins {
    // AGP 9 compiles Kotlin itself (built-in Kotlin), so the kotlin-android plugin is not applied.
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

// Release signing. CI passes the keystore through environment variables; locally,
// ~/.irontrack/keystore.properties is used when it exists. Without either, the release APK is unsigned.
val releaseSigning: Properties? = System.getenv("RELEASE_KEYSTORE_FILE")?.let { path ->
    Properties().apply {
        setProperty("storeFile", path)
        setProperty("storePassword", System.getenv("RELEASE_KEYSTORE_PASSWORD") ?: "")
        setProperty("keyAlias", System.getenv("RELEASE_KEY_ALIAS") ?: "irontrack")
        setProperty("keyPassword", System.getenv("RELEASE_KEYSTORE_PASSWORD") ?: "")
    }
} ?: File(System.getProperty("user.home"), ".irontrack/keystore.properties")
    .takeIf { it.isFile }
    ?.let { file -> Properties().apply { file.inputStream().use(::load) } }

// CI sets VERSION_CODE to a number that grows with every push to main; the in-app updater compares it.
val appVersionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 2

android {
    namespace = "com.irontrack.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.irontrack.app"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = "1.$appVersionCode"
    }

    signingConfigs {
        if (releaseSigning != null) {
            create("release") {
                storeFile = file(releaseSigning.getProperty("storeFile"))
                storePassword = releaseSigning.getProperty("storePassword")
                keyAlias = releaseSigning.getProperty("keyAlias")
                keyPassword = releaseSigning.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

room {
    // Exported schemas are committed so every migration can be tested against the real old schema.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    // Installs the baseline profiles that Compose and AndroidX ship, so the app is compiled ahead
    // of time for smoother scrolling and animations (Play does this itself; sideloaded APKs need it).
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")

    val room = "2.8.5"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    testImplementation("junit:junit:4.13.2")
    // Migration tests open real SQLite databases on the JVM; org.json replaces Android's stub.
    // Same androidx.sqlite version that Room 2.8.5 uses, so tests and app share the SQLite API.
    //noinspection GradleDependency
    testImplementation("androidx.sqlite:sqlite-bundled-jvm:2.6.2")
    testImplementation("org.json:json:20260814")
}
