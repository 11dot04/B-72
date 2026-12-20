plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    // Same id as the Flutter build, so this installs over it and can read its files.
    namespace = "com.b72.keep_canvas"
    // Defines the precise 37.1 minor API level
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.b72.keep_canvas"
        minSdk = 28          // variable fonts need 26
        targetSdk = 36
        versionCode = 100    // above the Flutter build's, so the update is accepted
        versionName = "1.0.0"
        // phones only need 64-bit ARM; leaving the other architectures out keeps their native libraries out of the APK
        ndk { abiFilters += "arm64-v8a" }
        manifestPlaceholders["appLabel"] = "B-72"
        // free key from themoviedb.org, stored as the TMDB_KEY repository secret; empty is fine
        buildConfigField("String", "TMDB_KEY", "\"${System.getenv("TMDB_KEY") ?: ""}\"")
        buildConfigField("String", "SPOTIFY_CLIENT_ID", "\"${System.getenv("SPOTIFY_CLIENT_ID") ?: ""}\"")
    }

    // A private release key, when one is supplied (RELEASE_KEYSTORE_FILE and friends, as environment variables or gradle properties).
    // Without it the release is signed with the sideload key below, exactly as before, so existing installs keep updating.
    fun secret(k: String): String? = System.getenv(k) ?: (project.findProperty(k) as String?)
    val releaseKeystore = secret("RELEASE_KEYSTORE_FILE")
    signingConfigs {
        if (releaseKeystore != null) create("release") {
            storeFile = file(releaseKeystore)
            storePassword = secret("RELEASE_KEYSTORE_PASSWORD")
            keyAlias = secret("RELEASE_KEY_ALIAS")
            keyPassword = secret("RELEASE_KEY_PASSWORD")
        }
        getByName("debug") {
            storeFile = file("../keystore/b72.jks")
            storePassword = "b72-sideload"
            keyAlias = "b72"
            keyPassword = "b72-sideload"
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("debug") }
        // Signed with the same key as the debug build, so a release installs over it and keeps its data.
        // Shrunk with R8 and its resources trimmed; the keep rules in proguard-rules.pro cover the assistant, the sentence encoder and ML Kit,
        // which use native code and reflection. -PnoMinify turns it off, should a build ever need to be compared against the unshrunk one.
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = !project.hasProperty("noMinify")
            isShrinkResources = !project.hasProperty("noMinify")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    // MediaPipe's text-generation library comes along with tasks-text; only the text embedder is used here
    packaging {
        jniLibs { excludes += "**/libmediapipe_tasks_textgenai_jni.so" }
    }

    androidResources {
        noCompress += "tflite"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Kotlin 2.3.0 fails on this task in minified builds when a library ships Java 25 class files (KT-83266).
// It only affects Compose lines in stack traces; R8's mapping.txt is still written.
composeCompiler {
    includeComposeMappingFile.set(false)
}

dependencies {
    val compose = "1.13.0-beta02"
    implementation("androidx.activity:activity-compose:1.12.0")
    implementation("androidx.navigation3:navigation3-runtime:1.2.2")
    implementation("androidx.navigation3:navigation3-ui:1.2.2")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.compose.ui:ui:$compose")
    implementation("androidx.compose.ui:ui-graphics:$compose")
    implementation("androidx.compose.foundation:foundation:$compose")
    implementation("androidx.compose.animation:animation:$compose")
    implementation("androidx.compose.material3:material3:1.5.0-beta02")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.graphics:graphics-shapes:1.1.0")
    implementation("androidx.palette:palette:1.0.0")
    // Text recognition and image labelling come from Google Play services rather than being bundled: the same API, and about 4 MB and 5.7 MB
    // less in the app. Their models are fetched once by Play services (the manifest asks for that at install time).
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.2")
    implementation("com.google.android.gms:play-services-mlkit-image-labeling:16.0.8")
    implementation("com.google.android.gms:play-services-mlkit-subject-segmentation:16.0.0-beta1")
    // dates, addresses and the like in a note's words (smart layout); handwriting to text (the drawing sheet)
    implementation("com.google.mlkit:entity-extraction:16.0.0-beta6")
    implementation("com.google.mlkit:digital-ink-recognition:19.0.0")
    // Gemini Nano through AICore, on the phones that have it (the assistant then needs no download)
    implementation("com.google.mlkit:genai-prompt:1.0.0-beta4")
    // the optional on-device sentence encoder behind "Related" (the model file is added to assets by the build)
    implementation("com.google.mediapipe:tasks-text:latest.release")
    // the optional on-device assistant (runs a downloaded .litertlm model; nothing is bundled)
    // "latest.release" moved on and now brings litert and litert-ynnpack, which both contain org.tensorflow.lite.* (a duplicate-class build failure).
    // The plain litert runtime is kept; ynnpack is only an optional faster CPU path.
    implementation("com.google.ai.edge.litertlm:litertlm-android:latest.release") {
        exclude(group = "com.google.ai.edge.litert", module = "litert-ynnpack")
    }
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    // Drive backup: the sign-in/consent screen for the app-data scope
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    testImplementation("junit:junit:4.13.2")
}
