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

import com.android.SdkConstants
import com.itsaky.androidide.build.config.AGP_VERSION_MINIMUM
import com.itsaky.androidide.build.config.BuildConfig
import com.itsaky.androidide.build.config.CI
import com.itsaky.androidide.build.config.FDroidConfig
import com.itsaky.androidide.build.config.ProjectConfig
import com.itsaky.androidide.build.config.VersionUtils
import com.itsaky.androidide.build.config.downloadVersion
import com.itsaky.androidide.build.config.publishingVersion
import com.itsaky.androidide.build.config.replaceContents
import com.itsaky.androidide.build.config.simpleVersionName
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jetbrains.kotlin.incremental.createDirectory

plugins {
  id("java-gradle-plugin")
  id("java-library")
  id("org.jetbrains.kotlin.jvm")
  id("kotlin-kapt")
  id("com.github.johnrengelman.shadow") version "8.1.1"
  id("com.vanniktech.maven.publish.base")
}

description = "AndroidIDE tooling, Gradle plugin and shared JVM runtime library"

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<KotlinCompile>().configureEach {
  kotlinOptions.jvmTarget = "17"
}

val androidStubsConfiguration = configurations.create("androidStubs")

// The Gradle plugin dev plugin exposes gradleApi() through the api configuration.
// Do not leak Gradle's embedded slf4j (and other Gradle API classes) to consumers.
configurations.named("api") {
  dependencies.removeIf { it is org.gradle.api.artifacts.FileCollectionDependency }
}

val buildInfoGenDir: Provider<Directory> = project.layout.buildDirectory.dir("generated/buildInfo")
  .also { it.get().asFile.createDirectory() }

sourceSets {
  getByName("main").java.srcDir(buildInfoGenDir)
}

tasks.create("generateBuildInfo") {
  val buildInfoPath = "com/itsaky/androidide/buildinfo/BuildInfo.java"
  val buildInfo = buildInfoGenDir.get().file(buildInfoPath)
  val buildInfoIn = project.file("src/main/java/${buildInfoPath}.in")

  inputs.file(buildInfoIn)
  outputs.file(buildInfo.asFile)

  doLast {
    buildInfoIn.replaceContents(
      dest = buildInfo.asFile,
      comment = "//",
      candidates =
      arrayOf(
        "PACKAGE_NAME" to BuildConfig.packageName,
        "MVN_GROUP_ID" to BuildConfig.packageName,

        "VERSION_NAME" to rootProject.version.toString(),
        "VERSION_NAME_SIMPLE" to rootProject.simpleVersionName,
        "VERSION_NAME_PUBLISHING" to rootProject.publishingVersion,
        "VERSION_NAME_DOWNLOAD" to rootProject.downloadVersion,

        "FDROID_BUILD" to FDroidConfig.isFDroidBuild.toString(),
        "FDROID_BUILD_VERSION_NAME" to (FDroidConfig.fDroidVersionName ?: "null"),
        "FDROID_BUILD_VERSION_CODE" to (FDroidConfig.fDroidVersionCode ?: -1).toString(),

        "CI_BUILD" to CI.isCiBuild.toString(),
        "CI_GIT_BRANCH" to if (CI.isGitRepo) CI.branchName else "NOT-A-GIT-REPO",
        "CI_COMMIT_HASH" to if (CI.isGitRepo) CI.commitHash else "NOT-A-GIT-REPO",

        "REPO_HOST" to ProjectConfig.REPO_HOST,
        "REPO_OWNER" to ProjectConfig.REPO_OWNER,
        "REPO_NAME" to ProjectConfig.REPO_NAME,
        "PROJECT_SITE" to ProjectConfig.PROJECT_SITE,

        "AGP_VERSION_MININUM" to AGP_VERSION_MINIMUM,
        "AGP_VERSION_LATEST" to libs.versions.agp.tooling.get(),
        "AGP_VERSION_GRADLE_LATEST" to SdkConstants.GRADLE_LATEST_VERSION,

        "SNAPSHOTS_REPOSITORY" to VersionUtils.SONATYPE_SNAPSHOTS_REPO,
        "PUBLIC_REPOSITORY" to VersionUtils.SONATYPE_PUBLIC_REPO,
      )
    )
  }
}

tasks.configureEach {
  if ((name.startsWith("compile") || name.startsWith("kapt") || name.startsWith("ksp")) &&
    name != "generateBuildInfo"
  ) {
    dependsOn("generateBuildInfo")
  }
}

tasks.withType<JavaCompile>().configureEach {
  classpath += androidStubsConfiguration
}

tasks.named<Test>("test") {
  dependsOn("copyJar")
  useJUnitPlatform()
  testLogging {
    events("started", "passed", "skipped", "failed")
  }
}

tasks.withType<Jar> {
  manifest { attributes("Main-Class" to "${BuildConfig.packageName}.tooling.impl.Main") }
}

tasks.register("deleteExistingJarFiles") {
  delete {
    delete(project.layout.buildDirectory.dir("libs"))
  }
}

tasks.register("copyJar") {
  dependsOn("shadowJar")
  doLast {
    val libsDir = project.layout.buildDirectory.dir("libs")

    copy {
      from(libsDir)
      into(libsDir)
      include("*-all.jar")
      rename { "tooling-api-all.jar" }
    }
  }
}

tasks.named("jar") {
  dependsOn("deleteExistingJarFiles")
  finalizedBy("shadowJar")
}

tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
  mergeServiceFiles()
  isZip64 = true
}

configurations {
  val androidBuildTool = create("androidBuildTool")

  named("compileOnly") {
    extendsFrom(androidBuildTool)
  }
  named("testImplementation") {
    extendsFrom(androidBuildTool)
  }
}

dependencies {
  kapt(libs.google.auto.service)
  annotationProcessor(libs.google.auto.service)

  api(libs.androidx.annotation)
  api(libs.androidx.collection)
  api(libs.common.jkotlin)
  api(libs.common.jsonrpc)
  api(libs.google.auto.service.annotations)
  api(libs.google.gson)
  compileOnly(libs.tests.google.truth)
  testImplementation(libs.tests.google.truth)
  compileOnly(libs.tests.junit)
  testImplementation(libs.tests.junit)
  compileOnly(libs.tests.mockk)
  testImplementation(libs.tests.mockk)
  compileOnly(libs.tests.robolectric)
  testImplementation(libs.tests.robolectric)
  api(libs.tooling.builderModel)

  implementation(kotlin("stdlib"))
  implementation(libs.androidx.annotation)
  implementation(libs.common.ksp)
  implementation(libs.google.auto.service.annotations)
  implementation(libs.google.guava)
  implementation(libs.common.jsoup)
  implementation(libs.composite.jaxp)
  implementation(libs.logging.logback.core)
  implementation(libs.logging.logback.classic) {
    exclude(group = "ch.qos.logback", module = "logback-core")
  }
  implementation(libs.tooling.gradleApi)
  implementation(libs.xml.apis)
  implementation(libs.xml.remark)
  implementation(libs.xml.resolver)
  implementation(libs.xml.xercesImpl)
  implementation("de.greenrobot:java-common:2.3.1")
  implementation("net.ltgt.gradle.incap:incap:1.0.0")

  annotationProcessor("net.ltgt.gradle.incap:incap-processor:1.0.0")
  runtimeOnly(libs.tooling.slf4j)

  compileOnly(gradleApi())
  add("androidBuildTool", "com.android.tools.build:gradle:${AGP_VERSION_MINIMUM}")
  add("androidStubs", files(rootProject.file("build/android-stubs/android.jar")))

  testImplementation(gradleApi())
  testImplementation(gradleTestKit())
  testImplementation(libs.tests.junit.jupiter)
  testImplementation(libs.tests.google.truth)
  testRuntimeOnly(libs.tests.junit.platformLauncher)
  testRuntimeOnly("org.junit.vintage:junit-vintage-engine:5.10.2")
}

gradlePlugin {
  website.set(ProjectConfig.REPO_URL)
  vcsUrl.set(ProjectConfig.REPO_URL)

  plugins {
    create("initScriptPlugin") {
      id = "${BuildConfig.packageName}.init"
      implementationClass = "${BuildConfig.packageName}.gradle.AndroidIDEInitScriptPlugin"
      displayName = "AndroidIDE Init Script Gradle Plugin"
      description = "Init script Gradle plugin for projects that are built with AndroidIDE"
      tags.set(setOf("androidide", "init"))
    }

    create("gradlePlugin") {
      id = BuildConfig.packageName
      implementationClass = "${BuildConfig.packageName}.gradle.AndroidIDEGradlePlugin"
      displayName = "AndroidIDE Gradle Plugin"
      description = "Gradle plugin for projects that are built with AndroidIDE"
      tags.set(setOf("androidide", "gradle"))
    }

    create("logsenderPlugin") {
      id = "${BuildConfig.packageName}.logsender"
      implementationClass = "${BuildConfig.packageName}.gradle.LogSenderPlugin"
      displayName = "AndroidIDE LogSender Gradle Plugin"
      description = "Gradle plugin for applying LogSender-specific configuration to projects that are built with AndroidIDE"
      tags.set(setOf("androidide", "logsender"))
    }
  }
}
