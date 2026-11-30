package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.PosterAiCopy
import com.example.data.MenuItemEntity
import com.example.meta.MetaConnectionState
import com.example.meta.MetaPublishResult
import com.example.model.AppLanguage
import com.example.model.LocalizedStrings
import com.example.model.PosterTemplate
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.ui.components.DynamicCategoryRow
import com.example.util.PosterExporter
import com.example.util.ShareHelper
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.PosterState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosterMakerScreen(
    language: AppLanguage,
    posterState: PosterState,
    menuItems: List<MenuItemEntity>,
    aiState: AiTaskState<PosterAiCopy>,
    metaState: MetaConnectionState,
    metaPublishState: AiTaskState<MetaPublishResult>,
    brandCustomization: com.example.model.BrandCustomization = com.example.model.BrandCustomization(),
    onTemplateChange: (PosterTemplate) -> Unit,
    onSelectMenuItem: (MenuItemEntity) -> Unit,
    onCategoryNameChange: (String) -> Unit,
    onFieldsChange: (
        productName: String?,
        price: String?,
        offerBadge: String?,
        headline: String?,
        subheadline: String?,
        footerCta: String?
    ) -> Unit,
    onGeneratePosterCopy: () -> Unit,
    onSavePosterDraft: () -> Unit,
    onOpenMenuManager: () -> Unit,
    onSyncMenu: () -> Unit,
    onPublishPosterToFacebookPage: (Bitmap, String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copy = LocalizedStrings.forLanguage(language)

    var isExporting by remember { mutableStateOf(false) }
    var selectedMenuCatFilter by remember { mutableStateOf("") }
    val menuCategories = remember(menuItems) {
        menuItems.map { it.category.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
    }
    val visibleMenuItems = remember(menuItems, selectedMenuCatFilter) {
        if (selectedMenuCatFilter.isBlank()) menuItems
        else menuItems.filter { it.category.equals(selectedMenuCatFilter, ignoreCase = true) }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "AI Poster Maker",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // 1. Template Switcher
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PosterTemplate.entries.forEach { tpl ->
                        val selected = tpl == posterState.template
                        FilterChip(
                            selected = selected,
                            onClick = { onTemplateChange(tpl) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("poster_tpl_${tpl.id}"),
                            label = {
                                Text(
                                    text = tpl.localizedLabel(language),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // 2. Real Cafe Menu Item Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = copy.selectCategory,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onSyncMenu,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("poster_sync_menu_button"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = "Sync Menu", modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = onOpenMenuManager,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("poster_manage_menu_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = copy.menuManageBtn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (menuItems.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenMenuManager)
                                .testTag("poster_empty_menu_banner"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "No synced menu items yet. Tap ${copy.menuManageBtn} to sync your website menu or add real items, or fill the fields below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        if (menuCategories.isNotEmpty()) {
                            DynamicCategoryRow(
                                categories = menuCategories,
                                selectedCategory = selectedMenuCatFilter,
                                onCategorySelected = { selectedMenuCatFilter = it },
                                allLabel = "All (${menuItems.size})"
                            )
                        }

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(visibleMenuItems, key = { it.id }) { item ->
                                val isPicked = item.id == posterState.selectedMenuItemId
                                AssistChip(
                                    onClick = { onSelectMenuItem(item) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("poster_menu_chip_${item.id}"),
                                    leadingIcon = if (item.imageUrl.isNotBlank()) {
                                        {
                                            AsyncImage(
                                                model = item.imageUrl,
                                                contentDescription = item.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = "${item.name} • ${item.price}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        labelColor = if (isPicked) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPicked) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 3. Live 3:4 Editable Poster Preview
            item {
                PosterLivePreviewCard(
                    posterState = posterState,
                    brandCustomization = brandCustomization
                )
            }

            // 4. Download / Share / Save Draft Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (isExporting) return@Button
                            isExporting = true
                            scope.launch {
                                try {
                                    val productBitmap = PosterExporter.loadProductBitmap(context, posterState.imageUrl)
                                    val bmp = PosterExporter.renderPosterBitmapAsync(
                                        context = context,
                                        template = posterState.template,
                                        categoryLabel = posterState.categoryName,
                                        productName = posterState.productName,
                                        price = posterState.price,
                                        offerBadge = posterState.offerBadge,
                                        headline = posterState.headline,
                                        subheadline = posterState.subheadline,
                                        footerCta = posterState.footerCta,
                                        productImage = productBitmap,
                                        brandCustomization = brandCustomization
                                    )
                                    PosterExporter.savePosterToGallery(context, bmp)
                                        .onSuccess {
                                            onNotify("Poster saved to Pictures/MagicBrew!")
                                        }
                                        .onFailure { err ->
                                            onNotify("Save failed: ${err.localizedMessage ?: "Unknown error"}")
                                        }
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("poster_download_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(copy.downloadPngAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            if (isExporting) return@OutlinedButton
                            isExporting = true
                            scope.launch {
                                try {
                                    val productBitmap = PosterExporter.loadProductBitmap(context, posterState.imageUrl)
                                    val bmp = PosterExporter.renderPosterBitmapAsync(
                                        context = context,
                                        template = posterState.template,
                                        categoryLabel = posterState.categoryName,
                                        productName = posterState.productName,
                                        price = posterState.price,
                                        offerBadge = posterState.offerBadge,
                                        headline = posterState.headline,
                                        subheadline = posterState.subheadline,
                                        footerCta = posterState.footerCta,
                                        productImage = productBitmap,
                                        brandCustomization = brandCustomization
                                    )
                                    PosterExporter.getShareablePosterUri(context, bmp)
                                        .onSuccess { uri ->
                                            val ok = ShareHelper.shareImage(
                                                context,
                                                uri,
                                                "${posterState.headline.ifBlank { posterState.productName }} — ${brandCustomization.cafeName}"
                                            )
                                            if (!ok) onNotify("No app available to share poster.")
                                        }
                                        .onFailure { err ->
                                            onNotify("Share failed: ${err.localizedMessage ?: "Unknown error"}")
                                        }
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("poster_share_button"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(copy.shareAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = onSavePosterDraft,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("poster_save_draft_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = copy.saveDraftAction, modifier = Modifier.size(18.dp))
                    }
                }
            }

            val activePage = metaState.selectedPage
            if (metaState.isConnected && activePage != null) {
                item {
                    Button(
                        onClick = {
                            if (isExporting) return@Button
                            isExporting = true
                            scope.launch {
                                try {
                                    val productBitmap = PosterExporter.loadProductBitmap(context, posterState.imageUrl)
                                    val bmp = PosterExporter.renderPosterBitmapAsync(
                                        context = context,
                                        template = posterState.template,
                                        categoryLabel = posterState.categoryName,
                                        productName = posterState.productName,
                                        price = posterState.price,
                                        offerBadge = posterState.offerBadge,
                                        headline = posterState.headline,
                                        subheadline = posterState.subheadline,
                                        footerCta = posterState.footerCta,
                                        productImage = productBitmap,
                                        brandCustomization = brandCustomization
                                    )
                                    val caption = "${posterState.headline}\n${posterState.productName} • ${posterState.price} (${posterState.offerBadge})\n${posterState.subheadline}\n${posterState.footerCta}"
                                    onPublishPosterToFacebookPage(bmp, caption)
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        enabled = !isExporting && metaPublishState !is AiTaskState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("poster_publish_meta_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (metaPublishState is AiTaskState.Loading) {
                                copy.metaPostingToFb
                            } else {
                                "${copy.metaPostPosterToFbBtn} (${activePage.name})"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 5. AI Copy Generator + Editable Fields
            item {
                Button(
                    onClick = onGeneratePosterCopy,
                    enabled = aiState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("poster_ai_generate_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (aiState is AiTaskState.Loading) copy.generatingAi else "AI Write Poster Copy (${language.nativeLabel})"
                    )
                }
            }

            if (aiState is AiTaskState.Loading) {
                item { AiLoadingCard(message = copy.generatingAi) }
            } else if (aiState is AiTaskState.Error) {
                item {
                    AiErrorCard(
                        errorMessage = aiState.message,
                        retryLabel = copy.retryAction,
                        onRetry = onGeneratePosterCopy
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = copy.editablePreview,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        val colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )

                        OutlinedTextField(
                            value = posterState.headline,
                            onValueChange = { onFieldsChange(null, null, null, it, null, null) },
                            label = { Text("Poster Headline") },
                            singleLine = true,
                            colors = colors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("poster_headline_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = posterState.productName,
                                onValueChange = { onFieldsChange(it, null, null, null, null, null) },
                                label = { Text(copy.productNameLabel) },
                                placeholder = { Text(copy.productNameHint) },
                                singleLine = true,
                                colors = colors,
                                modifier = Modifier.weight(0.62f)
                            )
                            OutlinedTextField(
                                value = posterState.price,
                                onValueChange = { onFieldsChange(null, it, null, null, null, null) },
                                label = { Text(copy.priceLabel) },
                                placeholder = { Text(copy.priceHint) },
                                singleLine = true,
                                colors = colors,
                                modifier = Modifier.weight(0.38f)
                            )
                        }
                        OutlinedTextField(
                            value = posterState.categoryName,
                            onValueChange = onCategoryNameChange,
                            label = { Text(copy.menuCategoryLabel) },
                            singleLine = true,
                            colors = colors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = posterState.offerBadge,
                            onValueChange = { onFieldsChange(null, null, it, null, null, null) },
                            label = { Text("Offer Ribbon") },
                            singleLine = true,
                            colors = colors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = posterState.subheadline,
                            onValueChange = { onFieldsChange(null, null, null, null, it, null) },
                            label = { Text("Subheadline") },
                            minLines = 2,
                            maxLines = 3,
                            colors = colors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = posterState.footerCta,
                            onValueChange = { onFieldsChange(null, null, null, null, null, it) },
                            label = { Text("Footer CTA") },
                            singleLine = true,
                            colors = colors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PosterLivePreviewCard(
    posterState: PosterState,
    brandCustomization: com.example.model.BrandCustomization = com.example.model.BrandCustomization()
) {
    var previewImageFailed by remember(posterState.imageUrl) { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.large)
            .testTag("poster_live_preview")
    ) {
        val compact = maxHeight < 460.dp
        val outerPad = if (compact) 8.dp else 12.dp
        val innerPadH = if (compact) 12.dp else 18.dp
        val innerPadV = if (compact) 12.dp else 18.dp
        val photoSize = (maxHeight * 0.165f).coerceIn(54.dp, 88.dp)

        when (posterState.template) {
            PosterTemplate.VELVET_GOLD -> {
                Image(
                    painter = painterResource(id = R.drawable.img_poster_velvet),
                    contentDescription = "Velvet gold cafe poster background",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.56f))
                )
            }
            PosterTemplate.WARM_CARAMEL -> {
                Image(
                    painter = painterResource(id = R.drawable.img_poster_warm_gold),
                    contentDescription = "Warm caramel cafe poster background",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f))
                )
            }
            PosterTemplate.ESPRESSO_ROYAL -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.surfaceContainer,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
            }
        }

        // Inner gold hairline frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPad)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = innerPadH, vertical = innerPadV)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (brandCustomization.showLogoOnPosters) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_magic_brew_logo),
                            contentDescription = "Brand Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (compact) 24.dp else 30.dp)
                                .clip(CircleShape)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = brandCustomization.cafeName.uppercase(),
                            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "• ${brandCustomization.tagline} •",
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                val badgeText = posterState.offerBadge.ifBlank { posterState.categoryName }.uppercase()
                if (badgeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                horizontal = if (compact) 12.dp else 16.dp,
                                vertical = if (compact) 4.dp else 6.dp
                            )
                        )
                    }
                }

                Text(
                    text = posterState.headline.ifBlank { posterState.productName.ifBlank { "Select a Café Menu Item" } },
                    style = if (compact) {
                        MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, lineHeight = 24.sp)
                    } else {
                        MaterialTheme.typography.headlineMedium
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (posterState.imageUrl.isNotBlank() && !previewImageFailed) {
                    AsyncImage(
                        model = posterState.imageUrl,
                        contentDescription = posterState.productName,
                        contentScale = ContentScale.Crop,
                        onError = { previewImageFailed = true },
                        modifier = Modifier
                            .size(photoSize)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                    )
                } else if (posterState.imageUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(photoSize)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestaurantMenu,
                            contentDescription = posterState.productName,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(photoSize * 0.45f)
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(
                            vertical = if (compact) 8.dp else 12.dp,
                            horizontal = if (compact) 12.dp else 16.dp
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (posterState.categoryName.isNotBlank()) {
                            Text(
                                text = posterState.categoryName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = posterState.productName.ifBlank { "Pick from Café Menu" },
                            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (posterState.price.isNotBlank()) {
                            Text(
                                text = posterState.price,
                                style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (posterState.subheadline.isNotBlank()) {
                    Text(
                        text = posterState.subheadline,
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = posterState.footerCta.ifBlank { "Visit Magic Brew Cafe & More" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            vertical = if (compact) 8.dp else 10.dp,
                            horizontal = 12.dp
                        )
                    )
                }
            }
        }
    }
}
