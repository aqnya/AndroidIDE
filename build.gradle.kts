plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
}

android {
  namespace = "com.itsaky.androidide"
  compileSdk = 34

  defaultConfig {
    applicationId = "com.itsaky.androidide"
    minSdk = 26
    targetSdk = 34
    versionCode = 1
    versionName = "0.1.0"
  }

  buildTypes {
    release {
      isMinifyEnabled = false
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  kotlinOptions {
    jvmTarget = "17"
  }

  packaging {
    jniLibs {
      useLegacyPackaging = true
    }
  }
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.activity.ktx)
  implementation(libs.androidx.fragment.ktx)
  implementation(libs.material)
  implementation(libs.androidx.constraintlayout)
  implementation(libs.androidx.recyclerview)
  implementation(libs.androidx.drawerlayout)
  implementation(libs.androidx.coordinatorlayout)
  implementation(libs.androidx.cardview)
  implementation(libs.androidx.preference)
  implementation(libs.androidx.navigation.fragment)
  implementation(libs.androidx.navigation.ui)
  implementation(libs.androidx.splashscreen)
  implementation(libs.androidx.transition)
  implementation(libs.androidx.viewpager)
  implementation(libs.androidx.viewpager2)
  implementation(libs.androidx.legacy.core.ui)
  implementation(libs.commons.compress)
  implementation(libs.xz)
}
