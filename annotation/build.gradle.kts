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

plugins {
  id("java-library")
  id("org.jetbrains.kotlin.jvm")
  id("kotlin-kapt")
}

dependencies {
  kapt(libs.google.auto.service)
  annotationProcessor(libs.google.auto.service)

  implementation(kotlin("stdlib"))
  implementation(libs.androidx.annotation)
  implementation(libs.common.javapoet)
  implementation(libs.common.ksp)
  implementation(libs.google.auto.service.annotations)
  implementation(libs.common.jkotlin)
  implementation("de.greenrobot:java-common:2.3.1")

  compileOnly("net.ltgt.gradle.incap:incap:1.0.0")
  annotationProcessor("net.ltgt.gradle.incap:incap-processor:1.0.0")
  compileOnly(files(rootProject.file("build/android-stubs/android.jar")))
}
