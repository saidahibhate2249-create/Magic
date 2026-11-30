package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ai.StudioAiOutput
import com.example.data.MenuItemEntity
import com.example.meta.MetaConnectionState
import com.example.meta.MetaPublishResult
import com.example.model.AppLanguage
import com.example.model.ContentTone
import com.example.model.LocalizedStrings
import com.example.model.StudioToolType
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.ui.components.DynamicCategoryRow
import com.example.ui.components.MetaTransparencyBanner
import com.example.util.ShareHelper
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.StudioFormState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    language: AppLanguage,
    formState: StudioFormState,
    menuItems: List<MenuItemEntity>,
    aiState: AiTaskState<StudioAiOutput>,
    metaState: MetaConnectionState,
    metaPublishState: AiTaskState<MetaPublishResult>,
    isMetaEnabled: Boolean = false,
    onSelectTool: (StudioToolType) -> Unit,
    onSelectMenuItem: (MenuItemEntity) -> Unit,
    onCategoryChange: (String) -> Unit,
    onProductChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onOfferChange: (String) -> Unit,
    onToneChange: (ContentTone) -> Unit,
    onGenerateClick: () -> Unit,
    onEditableOutputChange: (String) -> Unit,
    onSaveDraftClick: () -> Unit,
    onOpenPosterMaker: () -> Unit,
    onOpenMenuManager: () -> Unit,
    onSyncMenu: () -> Unit,
    onPublishToFacebookPage: (String) -> Unit,
    onOpenMetaAccount: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copy = LocalizedStrings.forLanguage(language)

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
            // 1. Studio Tool Switcher Tabs (Product Promo, IG Captions, Hashtags, Offer Generator, Reel Ideas)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = copy.studioToolsHeader,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioToolType.entries.forEach { tool ->
                            val selected = tool == formState.activeTool
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectTool(tool) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_tool_tab_${tool.id}"),
                                label = { Text(tool.localizedTitle(language)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = tool.icon,
                                        contentDescription = tool.localizedTitle(language),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }

            // 2. Real Cafe Menu Picker (synced from Admin Panel or local cache)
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
                                    .testTag("studio_sync_menu_button"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = "Sync Menu", modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = onOpenMenuManager,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_manage_menu_button"),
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
                                .testTag("studio_empty_menu_banner"),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "No synced menu items yet. Tap ${copy.menuManageBtn} to sync your website menu or add real items, or type an item below.",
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
                                val isPicked = item.id == formState.selectedMenuItemId
                                AssistChip(
                                    onClick = { onSelectMenuItem(item) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_menu_chip_${item.id}"),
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

            // 3. Product Inputs Card (with product photo preview if available)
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (formState.productImageUrl.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = formState.productImageUrl,
                                    contentDescription = formState.productName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = formState.productName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = listOf(formState.selectedCategoryName, formState.price)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = formState.productName,
                            onValueChange = onProductChange,
                            label = { Text(copy.productNameLabel) },
                            placeholder = { Text(copy.productNameHint) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_product_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = formState.selectedCategoryName,
                                onValueChange = onCategoryChange,
                                label = {
                                    Text(
                                        text = copy.menuCategoryLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(0.55f)
                                    .testTag("studio_category_input")
                            )
                            OutlinedTextField(
                                value = formState.price,
                                onValueChange = onPriceChange,
                                label = {
                                    Text(
                                        text = copy.priceLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                placeholder = { Text(copy.priceHint) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(0.45f)
                                    .testTag("studio_price_input")
                            )
                        }

                        OutlinedTextField(
                            value = formState.productDescription,
                            onValueChange = onDescriptionChange,
                            label = { Text(copy.menuDescriptionLabel) },
                            placeholder = { Text(copy.menuDescriptionHint) },
                            minLines = 2,
                            maxLines = 3,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_description_input")
                        )

                        OutlinedTextField(
                            value = formState.offer,
                            onValueChange = onOfferChange,
                            label = { Text(copy.offerLabel) },
                            placeholder = { Text(copy.offerHint) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_offer_input")
                        )

                        Text(
                            text = copy.toneLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ContentTone.entries.forEach { tone ->
                                FilterChip(
                                    selected = tone == formState.tone,
                                    onClick = { onToneChange(tone) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_tone_${tone.id}"),
                                    label = { Text(tone.localizedLabel(language)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = onGenerateClick,
                            enabled = aiState !is AiTaskState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("studio_generate_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (aiState is AiTaskState.Loading) copy.generatingAi else copy.generateAi,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 4. Loading / Error States
            if (aiState is AiTaskState.Loading) {
                item {
                    AiLoadingCard(message = copy.generatingAi)
                }
            } else if (aiState is AiTaskState.Error) {
                item {
                    AiErrorCard(
                        errorMessage = aiState.message,
                        retryLabel = copy.retryAction,
                        onRetry = onGenerateClick
                    )
                }
            }

            // 5. Editable Preview & Quick Actions
            if (formState.editableOutput.isNotBlank() || aiState is AiTaskState.Success) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_preview_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = copy.editablePreview,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (formState.bestTimeHint.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = "Best posting time",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = formState.bestTimeHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = formState.editableOutput,
                                onValueChange = onEditableOutputChange,
                                minLines = 6,
                                maxLines = 14,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("studio_editable_output")
                            )

                            if (formState.quickTags.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    formState.quickTags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier.clickable {
                                                ShareHelper.copyToClipboard(context, "Hashtag", tag)
                                                onNotify("Copied $tag")
                                            }
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val full = buildString {
                                            append(formState.editableOutput)
                                            if (formState.quickTags.isNotEmpty() && !formState.editableOutput.contains("#")) {
                                                append("\n\n").append(formState.quickTags.joinToString(" "))
                                            }
                                        }
                                        ShareHelper.copyToClipboard(context, "Magic Brew Post", full)
                                        onNotify("Copied to clipboard!")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_copy_button"),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(copy.copyAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                Button(
                                    onClick = onSaveDraftClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_save_draft_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(copy.saveDraftAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val ok = ShareHelper.shareText(
                                            context,
                                            formState.editableTitle.ifBlank { "Magic Brew Cafe & More" },
                                            formState.editableOutput
                                        )
                                        if (!ok) onNotify("No app available to share text.")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_share_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(copy.shareAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = onOpenPosterMaker,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_to_poster_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(copy.makePosterAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            val activePage = metaState.selectedPage
                            if (isMetaEnabled && metaState.isConnected && activePage != null) {
                                Button(
                                    onClick = {
                                        val full = buildString {
                                            append(formState.editableOutput)
                                            if (formState.quickTags.isNotEmpty() && !formState.editableOutput.contains("#")) {
                                                append("\n\n").append(formState.quickTags.joinToString(" "))
                                            }
                                        }
                                        onPublishToFacebookPage(full)
                                    },
                                    enabled = metaPublishState !is AiTaskState.Loading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_publish_meta_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (metaPublishState is AiTaskState.Loading) {
                                            copy.metaPostingToFb
                                        } else {
                                            "${copy.metaPostToFbBtn} (${activePage.name})"
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                if (isMetaEnabled) {
                    val activePage = metaState.selectedPage
                    val bannerBody = if (metaState.isConnected && activePage != null) {
                        val igText = activePage.instagramAccount?.let { " • @${it.username}" } ?: ""
                        "Ready to publish to ${activePage.name}$igText"
                    } else {
                        copy.metaNoticeBody
                    }
                    MetaTransparencyBanner(
                        title = if (metaState.isConnected) copy.metaConnectedTitle else copy.metaNoticeTitle,
                        body = bannerBody,
                        actionLabel = if (metaState.isConnected) copy.metaManageBtn else copy.metaConnectBtn,
                        isConnected = metaState.isConnected,
                        onActionClick = onOpenMetaAccount
                    )
                } else {
                    MetaTransparencyBanner(
                        title = copy.metaNoticeTitle,
                        body = copy.metaNoticeBody
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
