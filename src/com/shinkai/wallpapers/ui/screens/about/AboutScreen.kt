package com.shinkai.wallpapers.ui.screens.about

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinkai.wallpapers.R
import com.shinkai.wallpapers.ui.components.ShinkaiLoadingIndicator
import com.shinkai.wallpapers.ui.screens.about.components.AboutBannerHeroCard
import com.shinkai.wallpapers.ui.screens.about.components.ContributorCard
import com.shinkai.wallpapers.ui.screens.settings.components.itemShapeFor
import com.shinkai.wallpapers.ui.theme.ExpTitleTypography

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    viewModel: AboutViewModel = viewModel(),
) {
    BackHandler(onBack = onBack)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val openUrl: (String) -> Unit = { rawUrl ->
        val url = rawUrl.trim().ifBlank { "https://github.com/ShinkaiProject" }
        val finalUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {

        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.about_title),
                    style = ExpTitleTypography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.about_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 20.dp,
                        bottom = 120.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                item(key = "hero", contentType = "hero") {
                    AboutBannerHeroCard(modifier = Modifier.padding(bottom = 18.dp))
                }

                item(key = "contributors_header", contentType = "header") {
                    Text(
                        text = stringResource(R.string.about_contributors_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 10.dp),
                    )
                }

                when (val state = uiState) {
                    is AboutUiState.Loading -> {
                        item(key = "loading", contentType = "loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                ShinkaiLoadingIndicator(
                                    size = 40.dp,
                                )
                            }
                        }
                    }

                    is AboutUiState.Success -> {
                        val total = state.contributors.size
                        itemsIndexed(
                            items = state.contributors,
                            key = { _, c -> c.login },
                            contentType = { _, _ -> "contributor" },
                        ) { index, contributor ->
                            ContributorCard(
                                contributor = contributor,
                                shape = itemShapeFor(index, total),
                                context = context,
                                onClick = { openUrl(contributor.htmlUrl) },
                            )
                        }
                    }
                }
            }
        }
    }
}
