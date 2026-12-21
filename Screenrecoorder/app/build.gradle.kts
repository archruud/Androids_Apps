plugins { id("com.android.application") }
android {
    namespace = "org.archruud.screenrecords"
    compileSdk = 36
    defaultConfig {
        applicationId = "org.archruud.screenrecords"
        minSdk = 33
        targetSdk = 36
        versionCode = 4
        versionName = "0.1.3"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
