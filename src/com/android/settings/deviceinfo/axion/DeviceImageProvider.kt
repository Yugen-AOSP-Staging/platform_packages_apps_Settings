/*
 * Copyright (C) 2026 YugenProject
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.settings.deviceinfo.axion

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.SystemProperties
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Loads the per-device render shown on the About page for official builds.
 *
 * Images are shipped in the ROM by vendor/custom from a separate repo and
 * installed under /<partition>/etc/yugen/device_images/<codename>.(webp|png).
 * Everything is local so opening the About page never waits on the network.
 */
internal object DeviceImageProvider {
  private val SEARCH_DIRS =
    listOf(
      "/product/etc/yugen/device_images",
      "/system/etc/yugen/device_images",
      "/system_ext/etc/yugen/device_images",
      "/vendor/etc/yugen/device_images",
    )

  private val EXTENSIONS = listOf("webp", "png")

  private val bitmapCache = ConcurrentHashMap<String, Bitmap>()
  private val missingFiles = ConcurrentHashMap.newKeySet<String>()

  fun isOfficialBuild(): Boolean =
    SystemProperties.get("ro.custom.build_type", "").equals("Official", ignoreCase = true)

  /** Returns the decoded device image, or null to fall back to the wallpaper frame. */
  fun loadDeviceImageBitmap(): Bitmap? {
    if (!isOfficialBuild()) return null

    for (codename in codenameCandidates()) {
      for (dir in SEARCH_DIRS) {
        for (extension in EXTENSIONS) {
          val file = File(dir, "$codename.$extension")
          val path = file.absolutePath
          bitmapCache[path]?.let {
            return it
          }
          if (missingFiles.contains(path) || !file.isFile) continue

          val bitmap =
            try {
              BitmapFactory.decodeFile(path)
            } catch (_: Throwable) {
              null
            }
          if (bitmap != null) {
            bitmapCache[path] = bitmap
            return bitmap
          }
          missingFiles.add(path)
        }
      }
    }
    return null
  }

  private fun codenameCandidates(): List<String> {
    val candidates = LinkedHashSet<String>()
    val properties =
      listOf(
        "ro.custom.device",
        "ro.product.device",
        "ro.product.vendor.device",
      )
    for (property in properties) {
      val value = SystemProperties.get(property, "").trim()
      if (value.isEmpty()) continue
      candidates.add(value)
      val lower = value.lowercase(Locale.US)
      candidates.add(lower)
      val sanitized = lower.replace(Regex("[^a-z0-9_-]"), "")
      if (sanitized.isNotEmpty()) candidates.add(sanitized)
    }
    return candidates.toList()
  }
}
