import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.wuji.app"
    compileSdk = 36

    // 版本号从工程根目录 version.txt 读取：第一行 versionCode，第二行 versionName
    // 发版时由 tools/release.sh 自增，避免手动改两处对不上。
    val vFile = rootProject.file("version.txt")
    val vLines = if (vFile.exists()) vFile.readLines().filter { it.isNotBlank() } else listOf("1", "1.0")
    val vCode = vLines.getOrNull(0)?.trim()?.toIntOrNull() ?: 1
    val vName = vLines.getOrNull(1)?.trim() ?: "1.0"

    defaultConfig {
        applicationId = "com.wuji.app"
        minSdk = 26
        targetSdk = 36
        versionCode = vCode
        versionName = vName
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("keystore/wuji-release.jks")
            storePassword = "wuji2026"
            keyAlias = "wuji"
            keyPassword = "wuji2026"
        }
    }

    buildTypes {
        debug {
            // 用正式签名，保证 debug 包也能覆盖安装后续的 release 包
            signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // 全部用 Material3 自绘，不再依赖 miuix（它的语义色为浅色卡片设计，
    // 在深色压底卡上每个组件都要反着覆盖，是之前 bug 的根源）。
    implementation("androidx.compose.ui:ui:1.11.1")
    implementation("androidx.compose.ui:ui-graphics:1.11.1")
    implementation("androidx.compose.foundation:foundation:1.11.1")
    implementation("androidx.compose.foundation:foundation-layout:1.11.1")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
