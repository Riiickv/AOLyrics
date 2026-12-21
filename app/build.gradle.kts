import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val upload = Properties().apply { rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load) }

android {
    packaging { resources { excludes += setOf("META-INF/CONTRIBUTORS.md", "META-INF/LICENSE.md", "META-INF/NOTICE.md") } }
    namespace = "com.riiick.aolyrics"
    compileSdk { version = release(36) }

    defaultConfig {
        applicationId = (findProperty("appId") as String?) ?: "com.riiick.aolyrics"
        minSdk { version = release(33) }
        targetSdk { version = release(36) }
        versionCode = (findProperty("appCode") as String?)?.toInt() ?: 1
        versionName = "1.5"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        buildConfigField("boolean", "STORE", "false")
        buildConfigField("boolean", "UPDATES", "false")
        buildConfigField("String", "SONGBPM", "\"${providers.gradleProperty("songbpm").orNull.orEmpty()}\"")
        buildConfigField("boolean", "LRCLIB_ONLY", "${providers.gradleProperty("lrclibOnly").orNull == "true"}")
    }
    ndkVersion = "27.1.12297006"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            buildStagingDirectory = layout.buildDirectory.dir("cxx").get().asFile
        }
    }

    signingConfigs {
        if (!upload.isEmpty) create("upload") {
            storeFile = file(upload.getProperty("storeFile"))
            storePassword = upload.getProperty("storePassword")
            keyAlias = upload.getProperty("keyAlias")
            keyPassword = upload.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            vcsInfo { include = false }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        create("share") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
        }
        create("github") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".git"
            buildConfigField("boolean", "UPDATES", "true")
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
        }
        create("store") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            buildConfigField("boolean", "STORE", "true")
            buildConfigField("boolean", "LRCLIB_ONLY", "true")
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
        }
    }

    sourceSets {
        listOf("debug", "release", "share", "github").forEach { getByName(it).kotlin.directories += "src/full/kotlin" }
    }

    androidResources { noCompress += "ttf"; generateLocaleConfig = true }
    bundle { language { enableSplit = false } }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.graphics.shapes)
    implementation("com.atilika.kuromoji:kuromoji-ipadic:0.9.0")
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
}
