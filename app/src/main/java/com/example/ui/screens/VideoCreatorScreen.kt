package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MenuItemEntity
import com.example.model.AppLanguage
import com.example.model.LocalizedStrings
import com.example.model.VideoStoryboardAiOutput
import com.example.ui.components.AiErrorCard
import com.example.ui.components.AiLoadingCard
import com.example.util.ShareHelper
import com.example.viewmodel.AiTaskState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoCreatorScreen(
    language: AppLanguage,
    menuItems: List<MenuItemEntity>,
    topic: String,
    style: String,
    duration: String,
    aiState: AiTaskState<VideoStoryboardAiOutput>,
    onTopicChange: (String) -> Unit,
    onStyleChange: (String) -> Unit,
    onDurationChange: (String) -> Unit,
    onGenerateClick: () -> Unit,
    onSaveDraft: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copy = LocalizedStrings.forLanguage(language)

    val videoStyles = listOf(
        "Product Showcase (15s)",
        "Behind the Scenes (30s)",
        "Limited Offer Deal",
        "Aesthetic Cafe Vibe"
    )

    val durationOptions = listOf("15s (Reels)", "30s (Shorts)", "60s (Promo)")

    var showApiSettings by remember { mutableStateOf(false) }
    var configuredApiEndpoint by remember { mutableStateOf("https://api.runwayml.com/v1/generate") }
    var configuredApiKey by remember { mutableStateOf("") }

    val storyboard = (aiState as? AiTaskState.Success)?.data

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
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "AI Video Creator",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Generate professional 4-scene Instagram Reels & Shorts video scripts, shot directions, and AI generation prompts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // CRITICAL TRANSPARENCY CARD: API Integration Pending
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_api_pending_banner"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Direct Video Rendering: API Integration Pending",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "• AI Storyboard & Script Generator: Fully Active (Powered by Gemini AI)\n" +
                                    "• Direct MP4 Video Rendering: Pending low-cost video API integration\n\n" +
                                    "No paid video APIs are required or active yet. You can freely generate complete multi-shot scripts, voiceovers, camera instructions, and copy the generation prompt for future video rendering.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Input Form Card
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
                        Text(
                            text = "Video Topic & Product",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        // Quick Select from Real Menu
                        if (menuItems.isNotEmpty()) {
                            Text(
                                text = "Quick-pick from your real menu:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(menuItems.take(8), key = { it.id }) { item ->
                                    val isPicked = topic.equals(item.name, ignoreCase = true)
                                    AssistChip(
                                        onClick = { onTopicChange(item.name) },
                                        label = { Text("${item.name} • ${item.price}") },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            labelColor = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = topic,
                            onValueChange = onTopicChange,
                            label = { Text("Video Subject / Food Item") },
                            placeholder = { Text("e.g. Signature Cold Brew with Salted Caramel Cream") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_topic_input")
                        )

                        Text(
                            text = "Video Creative Style",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            videoStyles.forEach { st ->
                                val selected = st == style
                                FilterChip(
                                    selected = selected,
                                    onClick = { onStyleChange(st) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    label = { Text(st) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Text(
                            text = "Target Duration",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            durationOptions.forEach { dur ->
                                val selected = dur.startsWith(duration)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onDurationChange(dur.take(3).trim()) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    label = { Text(dur) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Button(
                            onClick = onGenerateClick,
                            enabled = aiState !is AiTaskState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("video_generate_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (aiState is AiTaskState.Loading) copy.generatingAi else "Generate Video Storyboard & Script",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (aiState is AiTaskState.Loading) {
                item { AiLoadingCard(message = "Directing your 4-scene video storyboard & spoken script...") }
            } else if (aiState is AiTaskState.Error) {
                item {
                    AiErrorCard(
                        errorMessage = aiState.message,
                        retryLabel = copy.retryAction,
                        onRetry = onGenerateClick
                    )
                }
            }

            // Results Section
            if (storyboard != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = storyboard.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = storyboard.recommendedAudio,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        Text(
                            text = storyboard.conceptSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 4 Scene Storyboard Cards
                        storyboard.scenes.forEach { scene ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Scene ${scene.sceneNumber} • ${scene.timeWindow}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "9:16 Vertical",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "🎥 Visual Direction: ${scene.visualDescription}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (scene.textOverlay.isNotBlank()) {
                                        Text(
                                            text = "💬 On-Screen Text: \"${scene.textOverlay}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    if (scene.voiceoverScript.isNotBlank()) {
                                        Text(
                                            text = "🎙️ Voiceover Script: \"${scene.voiceoverScript}\"",
                                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // API Prompt Card
                        if (storyboard.apiPrompt.isNotBlank()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Text-to-Video AI Generation Prompt",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Video Prompt", storyboard.apiPrompt))
                                                onNotify("Video generation prompt copied!")
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Prompt", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Text(
                                        text = storyboard.apiPrompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Action Buttons: Share Script, Save Draft
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val fullScript = buildString {
                                        appendLine("🎬 ${storyboard.title}")
                                        appendLine("Audio: ${storyboard.recommendedAudio}")
                                        appendLine()
                                        storyboard.scenes.forEach { sc ->
                                            appendLine("Scene ${sc.sceneNumber} (${sc.timeWindow}):")
                                            appendLine("Visual: ${sc.visualDescription}")
                                            appendLine("Text: ${sc.textOverlay}")
                                            appendLine("Voiceover: ${sc.voiceoverScript}")
                                            appendLine()
                                        }
                                        appendLine("Magic Brew Cafe & More • Brewed with magic")
                                    }
                                    val ok = ShareHelper.shareText(context, "Magic Brew Video Script", fullScript)
                                    if (!ok) {
                                        ShareHelper.copyToClipboard(context, "Magic Brew Video Script", fullScript)
                                        onNotify("No share app found; script copied to clipboard.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("video_share_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Video Script")
                            }

                            OutlinedButton(
                                onClick = onSaveDraft,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("video_save_draft_button")
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save Draft")
                                Spacer(Modifier.width(4.dp))
                                Text("Save Draft")
                            }
                        }
                    }
                }
            }

            // Future API Configuration Panel (Collapsible)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Video Rendering API Settings (Future)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Connect low-cost video APIs when you are ready to render MP4s",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { showApiSettings = !showApiSettings },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("video_api_settings_toggle")
                            ) {
                                Text(if (showApiSettings) "Hide" else "Setup")
                            }
                        }

                        if (showApiSettings) {
                            OutlinedTextField(
                                value = configuredApiEndpoint,
                                onValueChange = { configuredApiEndpoint = it },
                                label = { Text("Video API Endpoint") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = configuredApiKey,
                                onValueChange = { configuredApiKey = it },
                                label = { Text("Video API Key (Optional / Pending)") },
                                placeholder = { Text("Enter API key when integration is activated") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = {
                                    onNotify("API integration is pending. Your storyboard & prompt are ready for manual rendering or future pipeline.")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Check API Status")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
