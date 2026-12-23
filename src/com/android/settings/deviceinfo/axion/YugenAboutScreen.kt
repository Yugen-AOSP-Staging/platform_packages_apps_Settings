/*
 * Copyright (C) 2025-2026 AxionOS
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

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import android.os.Build
import android.os.SystemProperties
import android.provider.Settings
import com.android.axion.compose.preferences.SettingsType
import com.android.axion.compose.preferences.rememberSettingString
import com.android.axion.compose.scaffold.AxionScaffold
import com.android.axion.deviceinfo.DeviceInfoProvider
import com.android.settings.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Stable
private class StableImageBitmap(val bitmap: ImageBitmap?)

private val DotMatrixFont = FontFamily(Font(R.font.dot_matrix))

private fun formatYugenVersion(rawVersion: String): String {
  if (rawVersion.isBlank()) return Build.VERSION.RELEASE
  val withoutDate = rawVersion
    .removePrefix("YugenProject_")
    .replace(Regex("-\\d{8}-\\d{4}$"), "")
  val device = SystemProperties.get("ro.custom.device", "")
  val version = when {
    device.isNotEmpty() && withoutDate.startsWith("$device-") ->
      withoutDate.removePrefix("$device-")
    withoutDate.isNotEmpty() && !withoutDate.first().isDigit() ->
      withoutDate.substringAfter('-', withoutDate)
    else -> withoutDate
  }
  return version.ifBlank { rawVersion }
}

private fun formatCameraInfo(raw: String): String {
  if (raw.isBlank()) return raw
  if (raw.contains("MP", ignoreCase = true)) return raw
  return raw.split(",")
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .joinToString(" + ") { "${it}MP" }
}

@Composable
fun YugenAboutScreen(
  onNavigateBack: () -> Unit = {},
  onNavigateToDeviceInfo: () -> Unit,
  onEditDeviceName: (String) -> Unit,
  showTopBar: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
  val deviceInfo = remember {
    val base = DeviceInfoProvider.getDeviceInfo(context)
    base.copy(
      axionVersion = formatYugenVersion(SystemProperties.get("ro.custom.version", "")),
      axionBuildType = SystemProperties.get("ro.custom.build_type", "Unofficial"),
      maintainer = SystemProperties.get("ro.custom.maintainer", "Unknown"),
      processor = SystemProperties.get("ro.custom.processor", "").ifEmpty { base.processor },
      rearCamera = SystemProperties.get("ro.custom.camera_rear", "").takeIf { it.isNotEmpty() }
        ?.let(::formatCameraInfo) ?: base.rearCamera,
      frontCamera = SystemProperties.get("ro.custom.camera_front", "").takeIf { it.isNotEmpty() }
        ?.let(::formatCameraInfo) ?: base.frontCamera,
      screenSize = SystemProperties.get("ro.custom.screen_size", "").ifEmpty { base.screenSize },
    )
  }
  val deviceName by rememberSettingString(
    key = Settings.Global.DEVICE_NAME,
    type = SettingsType.GLOBAL,
    default = deviceInfo.deviceName,
  )
  var showEditDialog by remember { mutableStateOf(false) }
  var wallpaperHolder by remember { mutableStateOf(StableImageBitmap(null)) }
  var deviceImageHolder by remember { mutableStateOf(StableImageBitmap(null)) }
  val density = LocalDensity.current

  LaunchedEffect(Unit) {
    val deviceImage = withContext(Dispatchers.IO) { DeviceImageProvider.loadDeviceImageBitmap() }
    if (deviceImage != null) {
      deviceImageHolder = StableImageBitmap(deviceImage.asImageBitmap())
    } else {
      val result = withContext(Dispatchers.IO) {
        try {
          val drawable = WallpaperManager.getInstance(context).drawable
          val original = (drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
          val illustrationHeightPx = with(density) { (320.dp * 0.75f).toPx() }.toInt()
          val aspectRatio = if (isTablet) 1.4f else 0.48f
          val targetW = if (isTablet) (illustrationHeightPx * aspectRatio).toInt() else (illustrationHeightPx * aspectRatio).toInt()
          val targetH = illustrationHeightPx
          val scale = maxOf(targetW.toFloat() / original.width, targetH.toFloat() / original.height)
          Bitmap.createScaledBitmap(
            original,
            (original.width * scale).toInt(),
            (original.height * scale).toInt(),
            true,
          ).asImageBitmap()
        } catch (e: Exception) {
          null
        }
      }
      wallpaperHolder = StableImageBitmap(result)
    }
  }

  Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer) {
    AxionScaffold(
      title = "About phone",
      onBackClick = onNavigateBack,
      collapsedByDefault = false,
      showTopBar = showTopBar,
    ) { paddingValues ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(paddingValues)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
      ) {
        HeroSection(
          version = deviceInfo.axionVersion,
          deviceName = deviceName,
          wallpaperHolder = wallpaperHolder,
          deviceImageHolder = deviceImageHolder,
          isTablet = isTablet,
          buildType = deviceInfo.axionBuildType,
          maintainer = deviceInfo.maintainer,
          onDeviceNameClick = { showEditDialog = true },
        )

        SpecsGrid(
          processor = deviceInfo.processor,
          rearCamera = "Rear: ${deviceInfo.rearCamera}",
          frontCamera = "Front: ${deviceInfo.frontCamera}",
          ram = deviceInfo.totalRam,
          storage = deviceInfo.storageTotal,
          battery = deviceInfo.batteryCapacity,
          screen = deviceInfo.screenSize.ifEmpty { deviceInfo.screenResolution },
          isTablet = isTablet,
        )

        DeviceDetailsSection(
          androidVersion = deviceInfo.androidVersion,
          onSeeAll = onNavigateToDeviceInfo,
        )

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  if (showEditDialog) {
    DeviceNameDialog(
      currentName = deviceName,
      onConfirm = { name ->
        DeviceInfoProvider.setDeviceName(context, name)
        onEditDeviceName(name)
      },
      onDismiss = { showEditDialog = false },
    )
  }
}

@Composable
private fun HeroSection(
  version: String,
  deviceName: String,
  wallpaperHolder: StableImageBitmap,
  deviceImageHolder: StableImageBitmap,
  isTablet: Boolean,
  buildType: String,
  maintainer: String,
  onDeviceNameClick: () -> Unit,
) {
  val gap = 4.dp
  val bannerHeight = 320.dp
  val surfaceColor = MaterialTheme.colorScheme.surfaceBright
  Box(modifier = Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
      BannerSection(
        version = version,
        deviceName = deviceName,
        wallpaperHolder = wallpaperHolder,
        deviceImageHolder = deviceImageHolder,
        isTablet = isTablet,
        onDeviceNameClick = onDeviceNameClick,
      )
      BuildStatusCard(buildType = buildType, maintainer = maintainer)
    }

    // Bridge the banner and status card on both upper columns with the same
    // small connector used by the upper three segments.
    Row(
      modifier =
        Modifier.align(Alignment.TopCenter)
          .offset(y = bannerHeight - 6.dp)
          .fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Surface(
          modifier = Modifier.width(48.dp).height(12.dp),
          shape = RoundedCornerShape(50),
          color = surfaceColor,
        ) {}
      }
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        Surface(
          modifier = Modifier.width(48.dp).height(12.dp),
          shape = RoundedCornerShape(50),
          color = surfaceColor,
        ) {}
      }
    }
  }
}

@Composable
private fun BannerSection(
  version: String,
  deviceName: String,
  wallpaperHolder: StableImageBitmap,
  deviceImageHolder: StableImageBitmap,
  isTablet: Boolean,
  onDeviceNameClick: () -> Unit,
) {
  val cardRadius = 20.dp
  val gap = 4.dp
  val surfaceColor = MaterialTheme.colorScheme.surfaceBright

  val density = LocalDensity.current
  var boxSize by remember { mutableStateOf(IntSize.Zero) }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(
      modifier =
        Modifier.fillMaxWidth().height(320.dp).onSizeChanged { boxSize = it },
    ) {
      Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap)) {
        Column(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          verticalArrangement = Arrangement.spacedBy(gap),
        ) {
          Surface(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            shape = RoundedCornerShape(cardRadius),
            color = surfaceColor,
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = "YUGEN",
                  style =
                    MaterialTheme.typography.titleMedium.copy(
                      fontFamily = DotMatrixFont,
                      fontWeight = FontWeight.Normal,
                      fontSize = 20.sp,
                      lineHeight = 24.sp,
                      letterSpacing = 0.sp,
                    ),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = version,
                  style =
                    MaterialTheme.typography.titleMedium.copy(
                      fontFamily = DotMatrixFont,
                      fontWeight = FontWeight.Normal,
                      fontSize = 20.sp,
                      lineHeight = 24.sp,
                      letterSpacing = 0.sp,
                    ),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          Surface(
            modifier = Modifier.weight(1f).fillMaxWidth().clickable(onClick = onDeviceNameClick),
            shape = RoundedCornerShape(cardRadius),
            color = surfaceColor,
          ) {
            Box(
              modifier = Modifier.fillMaxSize().padding(20.dp),
              contentAlignment = Alignment.BottomStart,
            ) {
              @OptIn(ExperimentalMaterial3ExpressiveApi::class)
              Text(
                deviceName,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        Surface(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          shape = RoundedCornerShape(cardRadius),
          color = surfaceColor,
        ) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            DeviceIllustration(
              wallpaperHolder = wallpaperHolder,
              deviceImageHolder = deviceImageHolder,
              isTablet = isTablet,
              modifier = Modifier.fillMaxHeight(0.75f).padding(horizontal = 24.dp),
            )
          }
        }
      }

      if (boxSize != IntSize.Zero) {
        val widthDp = with(density) { boxSize.width.toDp() }
        val heightDp = with(density) { boxSize.height.toDp() }

        Canvas(
          modifier =
            Modifier.align(Alignment.Center)
              .offset(x = -(widthDp / 4), y = 0.dp)
              .width(48.dp)
              .height(gap + 8.dp)
        ) {
          val w = size.width
          val h = size.height
          val r = h / 2
          val path =
            Path().apply {
              moveTo(r, 0f)
              quadraticTo(0f, h / 2, r, h)
              lineTo(w - r, h)
              quadraticTo(w, h / 2, w - r, 0f)
              lineTo(r, 0f)
              close()
            }
          drawPath(path, color = surfaceColor)
        }

        Canvas(
          modifier =
            Modifier.align(Alignment.Center)
              .offset(x = 0.dp, y = -(heightDp / 4))
              .width(gap + 8.dp)
              .height(48.dp)
        ) {
          val w = size.width
          val h = size.height
          val r = w / 2
          val path =
            Path().apply {
              moveTo(0f, r)
              quadraticTo(w / 2, 0f, w, r)
              lineTo(w, h - r)
              quadraticTo(w / 2, h, 0f, h - r)
              lineTo(0f, r)
              close()
            }
          drawPath(path, color = surfaceColor)
        }
      }
    }
  }
}

@Composable
private fun DeviceIllustration(
  wallpaperHolder: StableImageBitmap,
  deviceImageHolder: StableImageBitmap,
  isTablet: Boolean,
  modifier: Modifier = Modifier,
) {
  val deviceImage = deviceImageHolder.bitmap
  if (deviceImage != null) {
    val aspectRatio = deviceImage.width.toFloat() / deviceImage.height.toFloat()
    Image(
      bitmap = deviceImage,
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = modifier.aspectRatio(aspectRatio, matchHeightConstraintsFirst = true),
    )
    return
  }

  val deviceAspectRatio = if (isTablet) 1.4f else 0.48f
  val frameRadius = if (isTablet) 18.dp else 20.dp
  val bezelSize = if (isTablet) 2.dp else 3.dp
  val screenRadius = frameRadius - bezelSize

  Surface(
    modifier = modifier.aspectRatio(deviceAspectRatio),
    shape = RoundedCornerShape(frameRadius),
    color = Color(0xFF1A1A1A),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize().padding(bezelSize),
      shape = RoundedCornerShape(screenRadius),
      color = Color(0xFF1A1A2E),
    ) {
      wallpaperHolder.bitmap?.let { bitmap ->
        Image(
          bitmap = bitmap,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun SpecsGrid(
  processor: String,
  rearCamera: String,
  frontCamera: String,
  ram: String,
  storage: String,
  battery: String,
  screen: String,
  isTablet: Boolean,
) {
  val gap = 1.5.dp
  val large = 28.dp
  val small = 4.dp
  val surfaceColor = MaterialTheme.colorScheme.surfaceBright

  Column(verticalArrangement = Arrangement.spacedBy(gap)) {
    if (isTablet) {
      SpecRowCard(surfaceColor, RoundedCornerShape(topStart = large, topEnd = large, bottomStart = small, bottomEnd = small)) {
        SpecItem(Modifier.weight(1f), Icons.Outlined.Memory, "Processor", processor)
        SpecItem(Modifier.weight(1f), Icons.Outlined.CameraAlt, "Camera", "$rearCamera\n$frontCamera")
        SpecItem(Modifier.weight(1f), Icons.Outlined.DeveloperBoard, "RAM", ram)
      }
      SpecRowCard(surfaceColor, RoundedCornerShape(topStart = small, topEnd = small, bottomStart = large, bottomEnd = large)) {
        SpecItem(Modifier.weight(1f), Icons.Outlined.GridView, "Storage", storage)
        SpecItem(Modifier.weight(1f), Icons.Outlined.BatteryStd, "Battery", battery)
        SpecItem(Modifier.weight(1f), Icons.Outlined.Smartphone, "Screen", screen)
      }
    } else {
      SpecRowCard(surfaceColor, RoundedCornerShape(topStart = large, topEnd = large, bottomStart = small, bottomEnd = small)) {
        SpecItem(Modifier.weight(1f), Icons.Outlined.Memory, "Processor", processor)
        SpecItem(Modifier.weight(1f), Icons.Outlined.CameraAlt, "Camera", "$rearCamera\n$frontCamera")
      }
      SpecRowCard(surfaceColor, RoundedCornerShape(small)) {
        SpecItem(Modifier.weight(1f), Icons.Outlined.DeveloperBoard, "RAM", ram)
        SpecItem(Modifier.weight(1f), Icons.Outlined.GridView, "Storage", storage)
      }
      SpecRowCard(surfaceColor, RoundedCornerShape(topStart = small, topEnd = small, bottomStart = large, bottomEnd = large)) {
        SpecItem(Modifier.weight(1f), Icons.Outlined.BatteryStd, "Battery", battery)
        SpecItem(Modifier.weight(1f), Icons.Outlined.Smartphone, "Screen", screen)
      }
    }
  }
}

@Composable
private fun SpecRowCard(
  color: Color,
  shape: RoundedCornerShape,
  content: @Composable RowScope.() -> Unit,
) {
  Surface(modifier = Modifier.fillMaxWidth(), shape = shape, color = color) {
    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      content()
    }
  }
}

@Composable
private fun SpecItem(
  modifier: Modifier = Modifier,
  icon: ImageVector,
  title: String,
  value: String,
) {
  Column(modifier = modifier) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(24.dp),
    )
    Spacer(Modifier.height(12.dp))
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    Text(
      title,
      style = MaterialTheme.typography.titleSmallEmphasized,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun DeviceDetailsSection(androidVersion: String, onSeeAll: () -> Unit) {
  Column {
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    Text(
      "Device details",
      style = MaterialTheme.typography.labelLargeEmphasized,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(vertical = 8.dp),
    )

    Spacer(Modifier.height(8.dp))

    Text(
      "Android version",
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      androidVersion,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(Modifier.height(16.dp))

    Row(
      modifier = Modifier.fillMaxWidth().clickable(onClick = onSeeAll).padding(vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        Icons.Outlined.ChevronRight,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.width(8.dp))
      Text(
        "See all",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun BuildStatusCard(
  buildType: String,
  maintainer: String,
) {
  val isOfficial = buildType.lowercase() in listOf("official", "stable")
  val containerColor = MaterialTheme.colorScheme.surfaceBright
  val contentColor = MaterialTheme.colorScheme.onSurface
  val accentColor = if (isOfficial) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
  val pillContainerColor = if (isOfficial) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHighest
  val pillContentColor = if (isOfficial) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
  val badgeText = (buildType.ifBlank { if (isOfficial) "Official" else "Unofficial" }).uppercase()

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = containerColor,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.14f),
      ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              if (isOfficial) Icons.Outlined.Verified
              else Icons.Outlined.DeveloperBoard,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = accentColor,
          )
        }
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = "Memetainer",
          style = MaterialTheme.typography.labelMedium,
          color = contentColor.copy(alpha = 0.72f),
        )
        Text(
          text = maintainer.ifBlank { "Unknown" },
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.SemiBold,
          color = contentColor,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Surface(
        shape = RoundedCornerShape(50),
        color = pillContainerColor,
      ) {
        Text(
          text = badgeText,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = pillContentColor,
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun DeviceNameDialog(
  currentName: String,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember { mutableStateOf(currentName) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit device name") },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text("Device name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(
        onClick = {
          if (text.isNotBlank()) {
            onConfirm(text.trim())
          }
          onDismiss()
        }
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
