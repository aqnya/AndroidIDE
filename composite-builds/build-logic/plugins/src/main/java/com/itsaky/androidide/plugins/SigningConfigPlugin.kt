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

package com.itsaky.androidide.plugins

import com.android.build.gradle.BaseExtension
import com.itsaky.androidide.build.config.isFDroidBuild
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Configures the fixed signing key for application modules.
 *
 * @author Akash Yadav
 */
class SigningConfigPlugin : Plugin<Project> {

  companion object {

    private const val KEY_STORE_FILE = "core/app/dev.keystore"
    private const val KEY_ALIAS = "androidide"
    private const val KEY_PASSWORD = "ed68424fb109e5aa8146e4b86caa72e3"
  }

  override fun apply(target: Project) {
    target.run {

      if (isFDroidBuild) {
        logger.warn("!!! Do not apply ${javaClass.simpleName} when building for F-Droid.")
        return
      }

      val signingKey = rootProject.file(KEY_STORE_FILE)
      if (!signingKey.exists()) {
        logger.warn("Signing key not found at ${signingKey.absolutePath}.")
        return
      }

      // Create and apply the signing config to all build types
      extensions.getByType(BaseExtension::class.java).let { extension ->
        val config = extension.signingConfigs.create("common") {
          storeFile = signingKey
          keyAlias = KEY_ALIAS
          storePassword = KEY_PASSWORD
          keyPassword = KEY_PASSWORD
        }

        extension.buildTypes.forEach { buildType ->
          buildType.signingConfig = config
        }
      }
    }
  }
}
