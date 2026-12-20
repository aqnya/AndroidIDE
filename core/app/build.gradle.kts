/*
 *  This file is part of AndroidIDE.
 *
 *  AndroidIDE is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  AndroidIDE is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with AndroidIDE.  If not, see <https://www.gnu.org/licenses/>.
 */

@file:Suppress("UnstableApiUsage")

import com.google.protobuf.gradle.id
import com.itsaky.androidide.build.config.BuildConfig
import com.itsaky.androidide.desugaring.utils.JavaIOReplacements.applyJavaIOReplacements
import com.itsaky.androidide.plugins.AndroidIDEAssetsPlugin
import com.itsaky.androidide.plugins.LexerGeneratorPlugin
import com.itsaky.androidide.plugins.TerminalBootstrapPackagesPlugin

plugins {
  id("com.itsaky.androidide.core-app")
  id("com.android.application")
  id("kotlin-android")
  id("kotlin-kapt")
  id("kotlin-parcelize")
  id("androidx.navigation.safeargs.kotlin")
  id("com.itsaky.androidide.desugaring")
  id("com.google.devtools.ksp") version libs.versions.ksp
  id("com.google.protobuf")
}

apply {
  plugin(AndroidIDEAssetsPlugin::class.java)
  plugin(LexerGeneratorPlugin::class.java)
  plugin(TerminalBootstrapPackagesPlugin::class.java)
}

buildscript {
  dependencies {
    classpath(libs.logging.logback.core)
    classpath(libs.composite.desugaringCore)
  }
}

val packageVariant = System.getenv("TERMUX_PACKAGE_VARIANT") ?: "apt-android-7"

android {
  namespace = BuildConfig.packageName
  ndkVersion = BuildConfig.ndkVersion

  defaultConfig {
    applicationId = BuildConfig.packageName
    vectorDrawables.useSupportLibrary = true

    buildConfigField(
      "String",
      "TERMUX_PACKAGE_VARIANT",
      "\"$packageVariant\""
    )
    manifestPlaceholders["TERMUX_PACKAGE_NAME"] = BuildConfig.packageName
    manifestPlaceholders["TERMUX_APP_NAME"] = "AndroidIDE"

    externalNativeBuild {
      ndkBuild {
        cFlags(
          "-std=c11",
          "-Wall",
          "-Wextra",
          "-Werror",
          "-Os",
          "-fno-stack-protector",
          "-Wl,--gc-sections"
        )
      }
    }
  }

  externalNativeBuild {
    ndkBuild {
      path = file("src/main/cpp/Android.mk")
    }
  }

  androidResources {
    generateLocaleConfig = true
  }

  buildFeatures {
    aidl = true
  }

  buildTypes {
    release {
      isShrinkResources = true
    }
  }

  sourceSets {
    getByName("androidTest") {
      assets.srcDirs(rootProject.file("build/android-stubs"))
    }
  }

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      isReturnDefaultValues = true
    }
  }

  lint {
    abortOnError = false
    disable.addAll(
      arrayOf(
        "VectorPath",
        "NestedWeights",
        "ContentDescription",
        "SmallSp",
        "ProtectedPermissions"
      )
    )
  }

  packaging {
    resources {
      excludes.addAll(
        arrayOf(
          "META-INF/LICENSE",
          "META-INF/LICENSE.md",
          "META-INF/LICENSE.txt",
          "META-INF/LICENSE-notice.md",
          "META-INF/NOTICE",
          "META-INF/NOTICE.md",
          "META-INF/NOTICE.txt",
          "META-INF/DEPENDENCIES",
        )
      )
    }
  }
}

protobuf {
  protoc {
    artifact = "com.google.protobuf:protoc:4.27.0"
  }

  generateProtoTasks {
    all().forEach {
      it.builtins {
        id("java") {
          option("lite")
        }
      }
    }
  }
}

kapt {
  arguments {
    arg("eventBusIndex", "${BuildConfig.packageName}.events.AppEventsIndex")
  }
}

desugaring {
  replacements {
    includePackage("org.eclipse.jgit")
    applyJavaIOReplacements()
  }
}

configurations.matching { it.name.startsWith("androidTest") }.configureEach {
  exclude(group = "com.google.protobuf", module = "protobuf-lite")
}

dependencies {
  debugImplementation(libs.common.leakcanary)

  // Annotation processors
  kapt(libs.common.glide.ap)
  kapt(libs.google.auto.service)
  kapt(projects.annotation)
  ksp(projects.annotation)

  // Merged modules
  implementation(projects.annotation)
  implementation(projects.tooling)

  // AndroidIDE tree-sitter
  implementation(libs.androidide.ts)
  implementation(libs.androidide.ts.java)
  implementation(libs.androidide.ts.json)
  implementation(libs.androidide.ts.kotlin)
  implementation(libs.androidide.ts.log)
  implementation(libs.androidide.ts.xml)

  // Common libraries
  implementation(libs.common.editor)
  implementation(libs.common.utilcode)
  implementation(libs.common.glide)
  implementation(libs.common.jsoup)
  implementation(libs.common.kotlin)
  implementation(libs.common.kotlin.coroutines.android)
  implementation(libs.common.lang3)
  implementation(libs.common.jkotlin)
  implementation(libs.common.jsonrpc)
  implementation(libs.common.javaparser)
  implementation(libs.common.io)
  implementation(libs.common.retrofit)
  implementation(libs.common.retrofit.gson)
  implementation(libs.common.charts)
  implementation(libs.common.hiddenApiBypass)
  implementation(libs.common.termuxAmLib)
  implementation(libs.common.markwon.core)
  implementation(libs.common.markwon.extStrikethrough)
  implementation(libs.common.markwon.linkify)
  implementation(libs.common.markwon.recycler)
  implementation(libs.aapt2.annotations)
  implementation(libs.aapt2.common)

  implementation(libs.google.auto.service.annotations)
  implementation(libs.google.gson)
  implementation(libs.google.guava)
  implementation(libs.google.protobuf)
  implementation(libs.google.material)
  implementation(libs.google.flexbox)
  implementation(libs.common.javapoet)

  // XML
  implementation(libs.xml.remark)
  implementation(libs.xml.resolver)

  // Git
  implementation(libs.git.jgit)

  // AndroidX
  implementation(libs.androidx.splashscreen)
  implementation(libs.androidx.annotation)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.cardview)
  implementation(libs.androidx.collection)
  implementation(libs.androidx.constraintlayout)
  implementation(libs.androidx.coordinatorlayout)
  implementation(libs.androidx.core)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.drawer)
  implementation(libs.androidx.fragment.ktx)
  implementation(libs.androidx.grid)
  implementation(libs.androidx.nav.fragment)
  implementation(libs.androidx.nav.ui)
  implementation(libs.androidx.preference)
  implementation(libs.androidx.recyclerview)
  implementation(libs.androidx.transition)
  implementation(libs.androidx.vectors)
  implementation(libs.androidx.animated.vectors)
  implementation(libs.androidx.viewpager)
  implementation(libs.androidx.window.v1alpha9)
  implementation(libs.androidx.work)
  implementation(libs.androidx.work.ktx)
  implementation(libs.androidx.tracing)
  implementation(libs.androidx.tracing.ktx)

  // Composite builds
  implementation(libs.composite.appintro)
  implementation(libs.composite.desugaringCore)
  implementation(libs.composite.javapoet)
  implementation(libs.composite.fuzzysearch)
  implementation(libs.composite.javac)
  implementation(libs.composite.javaCompiler)
  implementation(libs.composite.jdkCompiler)
  implementation(libs.composite.jdkJdeps)
  implementation(libs.composite.jaxp)
  implementation(libs.composite.jdt)
  implementation(libs.composite.layoutlibApi)
  implementation(libs.composite.googleJavaFormat)

  // Logging
  implementation(libs.logging.logback.core)
  implementation(libs.logging.logback.classic) {
    exclude(group = "ch.qos.logback", module = "logback-core")
  }

  testImplementation(libs.tests.junit)
  testImplementation(libs.tests.junit.jupiter)
  testImplementation(libs.tests.google.truth)
  testImplementation(libs.tests.robolectric)
  testImplementation(libs.tests.mockito.kotlin)
  testImplementation(libs.tests.mockk)

  androidTestImplementation(libs.tests.androidx.junit)
  androidTestImplementation(libs.tests.androidx.test.core)
  androidTestImplementation(libs.tests.androidx.test.runner)
  androidTestImplementation(libs.tests.androidx.test.rules)
  androidTestImplementation(libs.tests.androidx.espresso.core)
  androidTestImplementation(libs.tests.androidx.espresso.contrib)
  androidTestImplementation(libs.tests.androidx.uiautomator)
  androidTestImplementation(libs.tests.junit)
  androidTestImplementation(libs.tests.google.truth)
  androidTestImplementation(libs.tests.barista) {
    exclude("org.jetbrains.kotlin")
  }
  androidTestImplementation(libs.androidx.benchmark.junit4)
  androidTestImplementation(libs.androidx.work)
  androidTestImplementation(libs.androidx.work.ktx)
  androidTestImplementation(libs.tests.androidx.work.testing)
}
