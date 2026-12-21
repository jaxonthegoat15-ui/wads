plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.peanut.explorer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.peanut.explorer"
        minSdk = 26          // Quest 3 / 3S run Android 12L (API 32), 26 covers older test devices too
        targetSdk = 34
        versionCode = 1
        versionName = "0.2.0-skeleton"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
        viewBinding = true
    }

    // apktool, apksigner (build-tools zipalign/apksigner) and the Unity type-tree
    // definitions are large binary/text assets — they ship inside assets/ and are
    // extracted to app-private storage on first run. See core/apktool/ApktoolKit.kt.
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.4")
    implementation("androidx.fragment:fragment-ktx:1.8.2")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Shizuku: lets the app run privileged shell-level actions (installing/signing APKs,
    // reading other apps' data dirs) without root, via the Shizuku service the user starts.
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // Sora Editor: the in-app code editor (smali/XML/Java/general text) used by the
    // "Open in Code Editor" action from Apktool-Kit and Explorer. Real embeddable editor
    // widget with line numbers + syntax highlighting, not a hand-rolled EditText.
    implementation("io.github.Rosemoe.sora-editor:editor:0.23.1")
    implementation("io.github.Rosemoe.sora-editor:language-java:0.23.1")
    implementation("io.github.Rosemoe.sora-editor:language-textmate:0.23.1")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
