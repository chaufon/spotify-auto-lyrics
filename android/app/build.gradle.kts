plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "app.autolyrics"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.autolyrics"
        minSdk = 30
        targetSdk = 37
        // Release builds pass the version from the git tag; local builds use these defaults.
        versionCode = providers.gradleProperty("autolyrics.versionCode").orNull?.toInt() ?: 1
        versionName = providers.gradleProperty("autolyrics.versionName").orNull ?: "1.0"
    }

    val keystore = providers.gradleProperty("autolyrics.keystore").orNull
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = providers.gradleProperty("autolyrics.keystorePassword").get()
                keyAlias = providers.gradleProperty("autolyrics.keyAlias").get()
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Without a release key, release builds use the debug key.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val apkDir = variant.artifacts.get(com.android.build.api.artifact.SingleArtifact.APK)
        tasks.register<Copy>("apk") {
            description = "Builds the release app and writes android/build/auto-lyrics.apk."
            from(apkDir) {
                include("*.apk")
                rename { "auto-lyrics.apk" }
            }
            into(rootProject.layout.buildDirectory)
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
