plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // 添加序列化插件
    kotlin("plugin.serialization") version "1.9.10"

}

android {
    namespace = "com.example.sudoku"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.sudoku"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
    }

    composeOptions { // 添加 composeOptions 以指定 Kotlin Compiler Extension Version
        kotlinCompilerExtensionVersion = "1.5.15" // 请根据你的 Compose BOM 版本和 Kotlin 版本选择兼容的版本
        // 参考：https://developer.android.com/jetpack/compose/setup#kotlin
    }

    // 网络安全配置 - 允许HTTP请求（仅用于开发，生产环境应使用HTTPS）
    packagingOptions {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // ViewModel + Compose 集成
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")

    // LiveData + Compose 集成
    implementation("androidx.compose.runtime:runtime-livedata")

    // 网络相关依赖
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // JSON序列化
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")

    // implementation("androidx.core:core-ktx:1.12.0") // 这个是重复的，libs.androidx.core.ktx 已经包含了
    // 标准Android依赖
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose BOM（统一管理 Compose 版本）
    implementation(platform(libs.androidx.compose.bom)) // 确保你的 libs.versions.toml 中定义了 composeBom 的版本
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3) // 适用于 Material Design 3 图标，如 Settings

    // 添加 Material Icons Extended (CloudDownload 在这里)
    // 让 BOM 管理版本，所以不需要在这里指定版本号
    implementation("androidx.compose.material:material-icons-extended")


    // 测试依赖
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
