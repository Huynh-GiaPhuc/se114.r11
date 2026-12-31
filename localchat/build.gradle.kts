plugins { id("com.android.library") }

android {
    namespace = "com.smartnote.localchat"
    compileSdk = 35
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.8.0")
    implementation("org.jetbrains.kotlin:kotlin-stdlib:2.0.21")
}
