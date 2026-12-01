plugins { id("com.android.application") }
android {
    namespace = "io.github.hyperdream.nativelab"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    ndkVersion = "27.2.12479018"
    defaultConfig {
        applicationId = "io.github.hyperdream.nativelab"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "0.1-native-lab"
        val revision = providers.environmentVariable("GITHUB_SHA").map { it.take(8) }.getOrElse("00000000")
        buildConfigField("String", "BUILD_ID", "\"$revision\"")
        ndk { abiFilters += "arm64-v8a" }
        externalNativeBuild { cmake { arguments += "-DHD_BUILD=$revision" } }
    }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
    buildFeatures { buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
    testImplementation("junit:junit:4.13.2")
}
