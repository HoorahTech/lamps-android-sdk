import com.vanniktech.maven.publish.AndroidSingleVariantLibrary

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("com.vanniktech.maven.publish")
}

android {
    namespace = "com.lamps.sdk.wxpay"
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
            // Keep core and the WeChat SDK as external dependencies for the consuming app.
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
    api("com.tencent.mm.opensdk:wechat-sdk-android:${rootProject.property("WECHAT_SDK_VERSION")}")
}
