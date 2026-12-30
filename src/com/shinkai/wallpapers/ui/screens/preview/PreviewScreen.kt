package com.shinkai.wallpapers.ui.screens.preview

import android.app.WallpaperManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import com.shinkai.wallpapers.ShinkaiHttpClient
import com.shinkai.wallpapers.data.model.Wallpaper
import com.shinkai.wallpapers.ui.screens.home.components.StackedCardSheet
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Preview Screen: Composes dedicated reusable components:
 * - [PreviewTopBar] for top navigation & info
 * - [WallpaperPreviewCanvas] for the center floating phone preview
 * - [PreviewApplyBar] for bottom action button
 * - [ApplyWallpaperBottomSheet] for destination selection popup
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewScreen(
    wallpaper: Wallpaper,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") wallpaperList: List<Wallpaper> = emptyList(),
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isApplying by remember { mutableStateOf(false) }
  var showApplySheet by remember { mutableStateOf(false) }
  val applySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var selectedTargetFlag by remember {
    mutableIntStateOf(WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM)
  }

  BackHandler(onBack = onBack)

  Column(
      modifier =
          modifier
              .fillMaxSize()
              .background(MaterialTheme.colorScheme.surfaceContainerLow)
              .statusBarsPadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 1. Top Bar
    PreviewTopBar(
        title = wallpaper.name,
        onBack = onBack,
    )

    // 2. Foreground Stacked Card Sheet (matching Home / Walls / About / Settings)
    StackedCardSheet(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().weight(1f),
    ) {
      Column(
          modifier = Modifier.fillMaxSize().navigationBarsPadding(),
          horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        WallpaperPreviewCanvas(
            wallpaper = wallpaper,
            isApplying = isApplying,
            modifier = Modifier.weight(1f),
        )

        PreviewApplyBar(
            isApplying = isApplying,
            onApplyClick = { showApplySheet = true },
        )
      }
    }
  }

  // 4. Auriya-Style Apply BottomSheet
  if (showApplySheet) {
    ApplyWallpaperBottomSheet(
        selectedTargetFlag = selectedTargetFlag,
        sheetState = applySheetState,
        onDismissRequest = { showApplySheet = false },
        onSelectTarget = { flag ->
          selectedTargetFlag = flag
          showApplySheet = false
          isApplying = true
          scope.launch {
            val success = applyWallpaperToDevice(context, wallpaper, flag)
            if (success) {
              isApplying = false
              kotlinx.coroutines.delay(380)
              onBack()
            } else {
              isApplying = false
            }
          }
        },
    )
  }
}

private suspend fun applyWallpaperToDevice(
    context: Context,
    wallpaper: Wallpaper,
    flag: Int,
): Boolean =
    withContext(Dispatchers.IO) {
      try {
        val wm = WallpaperManager.getInstance(context)
        val primaryUrl = wallpaper.fullUrl.ifEmpty { wallpaper.assetPath }
        val diskCache = context.imageLoader.diskCache

        // Fast path: stream full-res directly from Coil's disk cache if already downloaded
        val snapshot = if (primaryUrl.isNotBlank()) diskCache?.openSnapshot(primaryUrl) else null
        if (snapshot != null) {
          snapshot.use { snap ->
            snap.data.toFile().inputStream().use { stream ->
              wm.setStream(stream, null, true, flag)
            }
          }
          return@withContext true
        }

        // Download full real-resolution image only when Apply is triggered
        val safeFileName = "${wallpaper.name.replace(Regex("[^A-Za-z0-9]"), "_")}.jpg"
        val wallsDir = File(context.cacheDir, "applied_wallpapers").apply { mkdirs() }
        val localFile = File(wallsDir, safeFileName)

        if (!localFile.exists()) {
          val downloaded =
              ShinkaiHttpClient.downloadToFile(primaryUrl, localFile) ||
                  (wallpaper.assetPath.isNotEmpty() &&
                      wallpaper.assetPath != primaryUrl &&
                      ShinkaiHttpClient.downloadToFile(wallpaper.assetPath, localFile))
          if (!downloaded) {
            return@withContext false
          }
        }

        localFile.inputStream().use { stream ->
          wm.setStream(stream, null, true, flag)
        }
        true
      } catch (e: Exception) {
        android.util.Log.e("PreviewScreen", "Failed to apply wallpaper", e)
        false
      }
    }

