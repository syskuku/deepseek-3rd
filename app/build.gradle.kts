plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.dschat.app"
    compileSdk = 37

    defaultConfig {
        // 本地测试可传 -PappIdSuffix=.test 与正式包共存，不覆盖已安装版本
        val appIdSuffix = (project.findProperty("appIdSuffix") as String?) ?: ""
        applicationId = "com.dschat.app$appIdSuffix"
        manifestPlaceholders["appLabel"] = if (appIdSuffix.isEmpty()) "DeepSeek(3rd)" else "DeepSeek(3rd)测试"
        minSdk = 26
        targetSdk = 35
    versionCode = 28
    versionName = "0.8.8"
        androidResources.localeFilters += listOf("zh", "en")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // 用 debug 签名，便于直接安装体验；正式发布请替换为自有签名
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.03.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // Miuix 最新拆分模块：ui / glass 玻璃材质 / preference 下拉菜单 / 可变 Symbol 图标。
    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-glass:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-preference:0.9.5-rc06")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:0.9.5-rc06")
    // Miuix 弹层内部的 NavigationBackHandler 需要应用层提供 dispatcher owner；
    // 该依赖在 Miuix 的 POM 里是 runtime scope，直接使用它的 API 需显式声明。
    implementation("androidx.navigationevent:navigationevent-compose:1.0.2")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.security:security-crypto:1.0.0")

    // Markdown 渲染（助手回复）
    implementation("io.noties.markwon:core:4.6.2")
    implementation("io.noties.markwon:ext-strikethrough:4.6.2")
implementation("io.noties.markwon:ext-tables:4.6.2")
implementation("io.noties.markwon:ext-tasklist:4.6.2")
    implementation("io.noties.markwon:linkify:4.6.2")
    // KaTeX 风格公式（离线渲染）
    implementation("io.noties.markwon:ext-latex:4.6.2")
    // Markwon 原生渲染正文时需要图片插件，否则 <img> 只显示占位符（v0.5.0 图片读不出的原因）
    implementation("io.noties.markwon:image:4.6.2")
    implementation("io.noties.markwon:image-coil:4.6.2")
    implementation("ru.noties:jlatexmath-android:0.2.0")
    // 附件缩略图
    implementation("io.coil-kt:coil-compose:2.7.0")

    testImplementation("junit:junit:4.13.2")
}
