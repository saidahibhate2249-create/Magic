package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.BrandCustomization
import com.example.model.LocalizedStrings

data class BrandColorThemeOption(
    val id: String,
    val nameEn: String,
    val nameMr: String,
    val nameHi: String,
    val primaryHex: Long,
    val backgroundHex: Long
)

val availableColorThemes = listOf(
    BrandColorThemeOption("gold_espresso", "Gold & Espresso", "गोल्ड आणि एस्प्रेसो", "गोल्ड और एस्प्रेसो", 0xFFD4AF37, 0xFF1C130E),
    BrandColorThemeOption("warm_caramel", "Warm Caramel", "वॉर्म कॅरामेल", "वॉर्म कैरामेल", 0xFFE5A93C, 0xFF2A1C14),
    BrandColorThemeOption("velvet_crimson", "Velvet Crimson", "वेल्वेट क्रिम्सन", "वेलवेट क्रिमसन", 0xFFC0392B, 0xFF1A0A0A),
    BrandColorThemeOption("royal_coffee", "Royal Coffee", "रॉयल कॉफी", "रॉयल कॉफी", 0xFFE6C280, 0xFF120C08)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationCenterScreen(
    language: AppLanguage,
    customization: BrandCustomization,
    onSaveCustomization: (BrandCustomization) -> Unit,
    onResetToDefaults: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val copy = LocalizedStrings.forLanguage(language)

    var cafeName by remember(customization) { mutableStateOf(customization.cafeName) }
    var tagline by remember(customization) { mutableStateOf(customization.tagline) }
    var address by remember(customization) { mutableStateOf(customization.address) }
    var contactPhone by remember(customization) { mutableStateOf(customization.contactPhone) }
    var instagramHandle by remember(customization) { mutableStateOf(customization.instagramHandle) }
    var websiteUrl by remember(customization) { mutableStateOf(customization.websiteUrl) }
    var selectedThemeId by remember(customization) { mutableStateOf(customization.colorThemeId) }
    var defaultOffer by remember(customization) { mutableStateOf(customization.defaultOfferText) }
    var defaultCta by remember(customization) { mutableStateOf(customization.defaultFooterCta) }
    var showLogo by remember(customization) { mutableStateOf(customization.showLogoOnPosters) }

    val tfColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Customization Center",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Set your café brand name, contact, colors, logo and default offer. All AI posters and social posts use these preferences.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Brand Preview Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customization_live_preview_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Active Brand Identity Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (showLogo) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_magic_brew_logo),
                                    contentDescription = "Brand Logo",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cafeName.ifBlank { "Magic Brew Cafe & More" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "• ${tagline.ifBlank { "Brewed with magic" }} •",
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (address.isNotBlank()) {
                                    Text(
                                        text = "📍 $address",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (contactPhone.isNotBlank()) {
                                Text(
                                    text = "📞 $contactPhone",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (instagramHandle.isNotBlank()) {
                                Text(
                                    text = "📸 $instagramHandle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 1. Brand Identity Details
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
                            text = "Café Identity & Name",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = cafeName,
                            onValueChange = { cafeName = it },
                            label = { Text("Café / Business Name") },
                            placeholder = { Text("Magic Brew Cafe & More") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customization_cafe_name_input")
                        )

                        OutlinedTextField(
                            value = tagline,
                            onValueChange = { tagline = it },
                            label = { Text("Brand Tagline") },
                            placeholder = { Text("Brewed with magic") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customization_tagline_input")
                        )
                    }
                }
            }

            // 2. Contact & Location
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
                            text = "Location & Contact Information",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("Café Address / Location") },
                            placeholder = { Text("Near College Corner, Main Road") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customization_address_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { contactPhone = it },
                                label = { Text("WhatsApp / Phone") },
                                placeholder = { Text("+91 98765 43210") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = instagramHandle,
                                onValueChange = { instagramHandle = it },
                                label = { Text("Instagram Handle") },
                                placeholder = { Text("@magicbrewcafe") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = websiteUrl,
                            onValueChange = { websiteUrl = it },
                            label = { Text("Website URL") },
                            placeholder = { Text("https://magicbrew.vercel.app") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 3. Brand Color Palette Preset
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
                            text = "Brand Color Theme",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableColorThemes.forEach { theme ->
                                val selected = theme.id == selectedThemeId
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedThemeId = theme.id },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_chip_${theme.id}"),
                                    label = {
                                        Text(
                                            when (language) {
                                                AppLanguage.MARATHI -> theme.nameMr
                                                AppLanguage.HINDI -> theme.nameHi
                                                else -> theme.nameEn
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(androidx.compose.ui.graphics.Color(theme.primaryHex))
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
                }
            }

            // 4. Defaults & Logo Toggle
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
                            text = "Default Poster Settings",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = defaultOffer,
                            onValueChange = { defaultOffer = it },
                            label = { Text("Default Offer Ribbon") },
                            placeholder = { Text("SPECIAL DEAL") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = defaultCta,
                            onValueChange = { defaultCta = it },
                            label = { Text("Default Footer Call To Action") },
                            placeholder = { Text("Visit Magic Brew Cafe & More") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Show Logo on Posters & Cards",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Displays official Magic Brew gold emblem on exports",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = showLogo,
                                onCheckedChange = { showLogo = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }

            // 5. Save & Reset Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val updated = BrandCustomization(
                                cafeName = cafeName.trim().ifBlank { "Magic Brew Cafe & More" },
                                tagline = tagline.trim().ifBlank { "Brewed with magic" },
                                address = address.trim(),
                                contactPhone = contactPhone.trim(),
                                instagramHandle = instagramHandle.trim(),
                                websiteUrl = websiteUrl.trim(),
                                colorThemeId = selectedThemeId,
                                defaultOfferText = defaultOffer.trim().ifBlank { "SPECIAL DEAL" },
                                defaultFooterCta = defaultCta.trim().ifBlank { "Visit Magic Brew Cafe & More" },
                                showLogoOnPosters = showLogo
                            )
                            onSaveCustomization(updated)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("customization_save_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Brand Settings", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onResetToDefaults,
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("customization_reset_button"),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
