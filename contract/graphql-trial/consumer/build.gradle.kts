plugins { id("com.android.library") }

android {
    namespace = "trial.consumer"
    compileSdk = 37
    defaultConfig { minSdk = 36 }
}

dependencies { implementation(project(":")) }
