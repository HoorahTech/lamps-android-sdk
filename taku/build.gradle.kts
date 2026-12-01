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
    api("com.anythink.sdk:core:${rootProject.property("TAKU_SDK_VERSION")}") {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    }
    // 国内扩展：提供 com.anythink.pd.ExHandler。缺了它时塔酷内部 android_id/AID 会一直为空，
    // 调试工具会在所有真机上提示 cannot obtain the android_id。
    api("com.anythink.sdk:core-china:${rootProject.property("TAKU_SDK_VERSION")}") {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    }
    api("com.anythink.sdk:rewardedvideo:${rootProject.property("TAKU_SDK_VERSION")}")
}
