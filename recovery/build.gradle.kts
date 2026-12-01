plugins { id("com.android.application") }
android {
    namespace = "io.github.hyperdream.recovery"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "io.github.hyperdream.recovery"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.0-recovery"
    }
    sourceSets.getByName("main").java.srcDir(rootProject.file("recovery-core/src/main/java"))
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
