package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.MyCommandAiOutput
import com.example.data.MenuItemEntity
import com.example.model.AppLanguage
import com.example.model.BrandCustomization
import com.example.model.LocalizedStrings
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.util.PosterExporter
import com.example.util.ShareHelper
import com.example.viewmodel.AiTaskState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyCommandScreen(
    language: AppLanguage,
    menuItems: List<MenuItemEntity>,
    commandText: String,
    posterSize: String,
    referenceImageUri: Uri?,
    exactText: String,
    aiState: AiTaskState<MyCommandAiOutput>,
    brandCustomization: BrandCustomization = BrandCustomization(),
    onCommandChange: (String) -> Unit,
    onPosterSizeChange: (String) -> Unit,
    onReferenceImageSelected: (Uri?) -> Unit,
    onExactTextChange: (String) -> Unit,
    onGenerateClick: () -> Unit,
    onRegenerateClick: () -> Unit,
    onEditOutput: (headline: String, subheadline: String, badgeText: String, footerCta: String, socialCaption: String) -> Unit,
    onSaveDraft: () -> Unit,
    onOpenMenuManager: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copy = LocalizedStrings.forLanguage(language)

    var isExporting by remember { mutableStateOf(false) }

    val posterSizes = listOf("Instagram Square (1:1)", "Instagram Story (9:16)", "Facebook Post (16:9)")

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                val spoken = matches[0]
                onCommandChange(if (commandText.isBlank()) spoken else "$commandText $spoken")
                onNotify("Voice instruction captured!")
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.code)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe your poster or offer in ${language.displayName}...")
            }
            try {
                speechLauncher.launch(intent)
            } catch (e: Exception) {
                onNotify("Speech recognition not supported on this device.")
            }
        } else {
            onNotify("Microphone permission is required for voice instructions.")
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        onReferenceImageSelected(uri)
        if (uri != null) {
            onNotify("Reference image attached!")
        }
    }

    val aiOutput = (aiState as? AiTaskState.Success)?.data
    var isEditing by remember(aiOutput) { mutableStateOf(false) }
    var editHeadline by remember(aiOutput) { mutableStateOf(aiOutput?.headline ?: "") }
    var editSubheadline by remember(aiOutput) { mutableStateOf(aiOutput?.subheadline ?: "") }
    var editBadgeText by remember(aiOutput) { mutableStateOf(aiOutput?.badgeText ?: "") }
    var editFooterCta by remember(aiOutput) { mutableStateOf(aiOutput?.footerCta ?: "") }
    var editSocialCaption by remember(aiOutput) { mutableStateOf(aiOutput?.socialCaption ?: "") }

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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "My Command • AI Post Creator",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Describe your post in English, Marathi or Hindi. AI creates your poster and caption using your saved brand settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Describe Your Post",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                                    .testTag("my_command_mic_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Voice Instruction",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        OutlinedTextField(
                            value = commandText,
                            onValueChange = onCommandChange,
                            placeholder = {
                                Text("e.g. Create a luxurious gold Instagram post for our signature Cold Coffee with 20% off today evening...")
                            },
                            minLines = 4,
                            maxLines = 8,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("my_command_input")
                        )

                        Text(
                            text = "Poster Size / Format",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            posterSizes.forEach { size ->
                                val selected = size == posterSize
                                FilterChip(
                                    selected = selected,
                                    onClick = { onPosterSizeChange(size) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("my_command_size_${size.take(3)}"),
                                    label = { Text(size) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("my_command_ref_image_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (referenceImageUri != null) "Reference Image Attached" else "Upload Reference Image",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (referenceImageUri != null) {
                                OutlinedButton(
                                    onClick = { onReferenceImageSelected(null) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Remove")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = exactText,
                            onValueChange = onExactTextChange,
                            label = { Text("Mandatory Exact Text (Prices, Offers, Spelling)") },
                            placeholder = { Text("e.g. Rs. 149 only - Valid till 9 PM") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("my_command_exact_text_input")
                        )

                        Button(
                            onClick = onGenerateClick,
                            enabled = aiState !is AiTaskState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("my_command_generate_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (aiState is AiTaskState.Loading) copy.generatingAi else "Generate Poster & Caption",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (aiState is AiTaskState.Loading) {
                item { AiLoadingCard(message = "AI is crafting your custom poster and caption...") }
            } else if (aiState is AiTaskState.Error) {
                item {
                    AiErrorCard(
                        errorMessage = aiState.message,
                        retryLabel = copy.retryAction,
                        onRetry = onGenerateClick
                    )
                }
            }

            if (aiOutput != null && aiOutput.clarifyingQuestion.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Clarifying Question from AI:",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = aiOutput.clarifyingQuestion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            if (aiOutput != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Generated Poster Preview ($posterSize)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            MyCommandPosterPreview(
                                headline = aiOutput.headline,
                                subheadline = aiOutput.subheadline,
                                badgeText = aiOutput.badgeText,
                                footerCta = aiOutput.footerCta,
                                exactText = exactText,
                                posterSize = posterSize,
                                referenceImageUri = referenceImageUri,
                                brandCustomization = brandCustomization
                            )
                        }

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
                                            val productBitmap = referenceImageUri?.let {
                                                PosterExporter.loadProductBitmap(context, it.toString())
                                            }
                                            val bmp = PosterExporter.renderPosterBitmapAsync(
                                                context = context,
                                                template = com.example.model.PosterTemplate.VELVET_GOLD,
                                                categoryLabel = brandCustomization.cafeName,
                                                productName = aiOutput.headline,
                                                price = exactText,
                                                offerBadge = aiOutput.badgeText,
                                                headline = aiOutput.headline,
                                                subheadline = aiOutput.subheadline,
                                                footerCta = aiOutput.footerCta,
                                                productImage = productBitmap,
                                                brandCustomization = brandCustomization,
                                                posterSize = posterSize
                                            )
                                            PosterExporter.savePosterToGallery(context, bmp)
                                                .onSuccess { onNotify("Poster saved to Pictures/MagicBrew!") }
                                                .onFailure { err -> onNotify("Save failed: ${err.localizedMessage}") }
                                        } finally {
                                            isExporting = false
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("my_command_download_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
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
                                            val productBitmap = referenceImageUri?.let {
                                                PosterExporter.loadProductBitmap(context, it.toString())
                                            }
                                            val bmp = PosterExporter.renderPosterBitmapAsync(
                                                context = context,
                                                template = com.example.model.PosterTemplate.VELVET_GOLD,
                                                categoryLabel = brandCustomization.cafeName,
                                                productName = aiOutput.headline,
                                                price = exactText,
                                                offerBadge = aiOutput.badgeText,
                                                headline = aiOutput.headline,
                                                subheadline = aiOutput.subheadline,
                                                footerCta = aiOutput.footerCta,
                                                productImage = productBitmap,
                                                brandCustomization = brandCustomization,
                                                posterSize = posterSize
                                            )
                                            PosterExporter.getShareablePosterUri(context, bmp)
                                                .onSuccess { uri ->
                                                    val ok = ShareHelper.shareImage(
                                                        context,
                                                        uri,
                                                        "${aiOutput.headline} — ${brandCustomization.cafeName}"
                                                    )
                                                    if (!ok) onNotify("No app available to share poster.")
                                                }
                                                .onFailure { err -> onNotify("Share failed: ${err.localizedMessage}") }
                                        } finally {
                                            isExporting = false
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("my_command_share_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(copy.shareAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = onSaveDraft,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("my_command_save_draft_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = copy.saveDraftAction)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    editHeadline = aiOutput.headline
                                    editSubheadline = aiOutput.subheadline
                                    editBadgeText = aiOutput.badgeText
                                    editFooterCta = aiOutput.footerCta
                                    editSocialCaption = aiOutput.socialCaption
                                    isEditing = !isEditing
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("my_command_edit_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEditing) "Close Edit" else "Edit Post")
                            }

                            OutlinedButton(
                                onClick = onRegenerateClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("my_command_regenerate_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Regenerate")
                            }
                        }

                        if (isEditing) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Edit Generated Poster & Caption",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = editBadgeText,
                                        onValueChange = { editBadgeText = it },
                                        label = { Text("Offer / Badge Ribbon") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = editHeadline,
                                        onValueChange = { editHeadline = it },
                                        label = { Text("Poster Headline") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = editSubheadline,
                                        onValueChange = { editSubheadline = it },
                                        label = { Text("Subheadline") },
                                        minLines = 2,
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = editFooterCta,
                                        onValueChange = { editFooterCta = it },
                                        label = { Text("Footer CTA") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = editSocialCaption,
                                        onValueChange = { editSocialCaption = it },
                                        label = { Text("Social Media Caption") },
                                        minLines = 3,
                                        maxLines = 6,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            onEditOutput(
                                                editHeadline,
                                                editSubheadline,
                                                editBadgeText,
                                                editFooterCta,
                                                editSocialCaption
                                            )
                                            isEditing = false
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("my_command_save_edits_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Apply Edits")
                                    }
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Social Media Caption",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("Magic Brew Post", aiOutput.socialCaption)
                                            clipboard.setPrimaryClip(clip)
                                            onNotify("Caption copied to clipboard!")
                                        },
                                        modifier = Modifier.testTag("my_command_copy_caption")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Caption", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                Text(
                                    text = aiOutput.socialCaption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MyCommandPosterPreview(
    headline: String,
    subheadline: String,
    badgeText: String,
    footerCta: String,
    exactText: String = "",
    posterSize: String = "Instagram Square (1:1)",
    referenceImageUri: Uri?,
    brandCustomization: BrandCustomization = BrandCustomization()
) {
    val isStory = posterSize.contains("Story", ignoreCase = true) || posterSize.contains("9:16")
    val isWide = posterSize.contains("Facebook", ignoreCase = true) || posterSize.contains("16:9")
    val ratio = when {
        isStory -> 9f / 16f
        isWide -> 16f / 9f
        else -> 1f
    }
    val accentColor = when (brandCustomization.colorThemeId) {
        "warm_caramel" -> Color(0xFFE5A93C)
        "velvet_crimson" -> Color(0xFFC0392B)
        "royal_coffee" -> Color(0xFFE6C280)
        else -> MaterialTheme.colorScheme.primary
    }

    BoxWithConstraints(
        modifier = Modifier
            .then(if (isStory) Modifier.widthIn(max = 310.dp) else Modifier)
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(MaterialTheme.shapes.large)
            .border(2.dp, accentColor, MaterialTheme.shapes.large)
            .testTag("my_command_live_preview")
    ) {
        val compact = isWide || maxHeight < 290.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 8.dp else 12.dp)
                .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .padding(if (compact) 10.dp else 16.dp)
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
                    if (brandCustomization.showLogoOnPosters && !compact) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_magic_brew_logo),
                            contentDescription = "Brand Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = brandCustomization.cafeName.uppercase(),
                            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compact) {
                            Text(
                                text = "• ${brandCustomization.tagline} •",
                                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (badgeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = accentColor
                    ) {
                        Text(
                            text = badgeText.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                horizontal = if (compact) 10.dp else 14.dp,
                                vertical = if (compact) 3.dp else 6.dp
                            )
                        )
                    }
                }

                Text(
                    text = headline,
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (exactText.isNotBlank()) {
                    Text(
                        text = exactText,
                        style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!compact) {
                    if (referenceImageUri != null) {
                        AsyncImage(
                            model = referenceImageUri,
                            contentDescription = "Reference Image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.5.dp, accentColor, RoundedCornerShape(14.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestaurantMenu,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                if (subheadline.isNotBlank()) {
                    Text(
                        text = subheadline,
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = if (compact) 1 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = accentColor
                ) {
                    Text(
                        text = footerCta.ifBlank { brandCustomization.defaultFooterCta },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            vertical = if (compact) 6.dp else 10.dp,
                            horizontal = 12.dp
                        )
                    )
                }
            }
        }
    }
}
