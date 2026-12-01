import com.vanniktech.maven.publish.AndroidSingleVariantLibrary

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("com.vanniktech.maven.publish")
}

android {
    namespace = "com.lamps.sdk.taku"
    compileSdk = 34

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    buildTypes {
        release {
            // Keep core and the ad SDK as external dependencies for the consuming app.
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

mavenPublishing {
    configure(AndroidSingleVariantLibrary(sourcesJar = false))
    signAllPublications()
}

dependencies {
    implementation(project(":core"))
    // 官网国内版最新 core-taku：已内置国内扩展（ExHandler）与激励视频。
    api("com.anythink.sdk:core-taku:${rootProject.property("TAKU_SDK_VERSION")}") {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    }
    // Taku ADX（酷盈）Necessary：adapter + SDK 本体；不引入 CSJ/GDT 等三方 adapter。
    api("com.anythink.sdk:adapter-taku-sdm:${rootProject.property("TAKU_ADX_ADAPTER_VERSION")}")
    api("com.smartdigimkttech.sdk:sdm-sdk-cn:${rootProject.property("TAKU_ADX_SDK_VERSION")}")
}
