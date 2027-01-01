import java.util.Properties

// ---------------------------------------------------------------------------
// Release signing.
//
// The key is yours, and it stays on your machine. It is never in this project:
// `keystore.properties` (next to settings.gradle.kts, git-ignored) names it and
// holds its passwords. If that file is missing, a release build stops here with
// the message below instead of quietly producing something unsigned.
// ---------------------------------------------------------------------------
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

/** Null when the file is missing, otherwise the file the four fields point at. */
val releaseKeystoreFile: File? = if (keystorePropertiesFile.exists()) {
    keystoreProperties.getProperty("storeFile")
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { rootProject.file(it) }
} else {
    null
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "com.moustafa.taskiz"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.moustafa.taskiz"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "1.0.3"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("release") {
            // Values are read from keystore.properties. They are validated
            // before any release task runs, so an empty value here cannot slip
            // through into an unsigned artifact.
            storeFile = releaseKeystoreFile
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
            // minSdk is 26, so v1 (the JAR signature for API 23 and older) is
            // not needed; v2 installs on 7.0+ and v3 is what a key rotation
            // would need later.
            enableV1Signing = false
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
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
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Paparazzi renders inside the test JVM, so it needs room for layoutlib.
tasks.withType<Test>().configureEach {
    maxHeapSize = "900m"
    jvmArgs("-XX:MaxMetaspaceSize=512m")
}

// Fail loudly, and early, when a release is asked for without a usable key.
// Debug builds and unit tests are untouched by this check.
gradle.taskGraph.whenReady {
    val releaseArtifactTask = allTasks.any { t ->
        t.project == project && t.name.contains("Release") && (
            t.name.startsWith("assemble") ||
                t.name.startsWith("bundle") ||
                t.name.startsWith("package") ||
                t.name.startsWith("install") ||
                t.name.startsWith("sign")
            )
    }
    if (!releaseArtifactTask) return@whenReady

    if (!keystorePropertiesFile.exists()) {
        throw GradleException(
            """
            |
            |======================================================================
            | keystore.properties is missing.
            |
            | A release build has to be signed with your key, and the file that
            | points at your key is not here:
            |
            |     ${keystorePropertiesFile.absolutePath}
            |
            | Fix: copy keystore.properties.example to keystore.properties, then
            | fill in the four fields (storeFile, storePassword, keyAlias,
            | keyPassword). The full steps are in the signing guide .md file in the
            | project root.
            |======================================================================
            """.trimMargin()
        )
    }

    val missing = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
        .filter { keystoreProperties.getProperty(it).isNullOrBlank() }
    if (missing.isNotEmpty()) {
        throw GradleException(
            "keystore.properties is missing a value for: ${missing.joinToString(", ")}. " +
                "See the signing guide .md file in the project root."
        )
    }
    val keystore = releaseKeystoreFile
    if (keystore == null || !keystore.exists()) {
        throw GradleException(
            "The keystore named in keystore.properties was not found: " +
                "${keystore?.absolutePath ?: keystoreProperties.getProperty("storeFile")}. " +
                "storeFile is a path relative to the project root, or an absolute path. " +
                "See the signing guide .md file in the project root."
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines.android)

    // No WorkManager: reminders are exact alarms, and a job queue is exactly what
    // made them arrive only while the app was open. See reminders/ReminderScheduler.

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    // android.jar only stubs org.json, so the JVM tests need a real one to read
    // the backup format the app writes.
    testImplementation(libs.org.json)
    testImplementation(libs.kotlinx.coroutines.test)

    // Paparazzi renders the screens off-device so layout, RTL and the type can
    // be checked without an emulator. Test-only, so it never ships in the APK.
    testImplementation(libs.paparazzi)
}
