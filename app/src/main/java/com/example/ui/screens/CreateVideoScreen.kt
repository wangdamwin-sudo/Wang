package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FilterBAndW
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.AppLanguage
import com.example.ui.CreateUiState
import com.example.ui.GenerationMode
import com.example.ui.MusicMode
import com.example.ui.MusicStyle
import com.example.ui.VideoFilter
import com.example.ui.WangViewModel
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.FilterBwDark
import com.example.ui.theme.FilterBwLight
import com.example.ui.theme.FilterCyberPink
import com.example.ui.theme.FilterVintageDark
import com.example.ui.theme.FilterVintageLight
import com.example.ui.theme.FilterWarmAmber
import com.example.ui.theme.FilterWarmCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CreateVideoScreen(
    state: CreateUiState,
    viewModel: WangViewModel,
    modifier: Modifier = Modifier
) {
    val isHi = state.language == AppLanguage.HINDI
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> viewModel.setImageUri(uri) }

    val samplePrompts = if (isHi) {
        listOf(
            "हिमालय की बर्फीली चोटियों पर सुनहरे सूर्योदय का ड्रोन शॉट",
            "बारिश में मुंबई की चमकती सड़क पर चलती विंटेज कार, सिनेमैटिक लाइटिंग",
            "ताजमहल के ऊपर उड़ते सफेद कबूतर, सुबह की सुनहरी रोशनी"
        )
    } else {
        listOf(
            "Drone shot over misty Himalayan peaks at golden sunrise, 4k cinematic",
            "Cyberpunk Tokyo street in rain, neon reflections, slow camera push-in",
            "A peaceful lotus pond in morning sunlight, gentle ripples, cinematic"
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Studio Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_banner),
                    contentDescription = stringResource(id = R.string.cd_studio_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.88f),
                                    ObsidianBg.copy(alpha = 0.45f)
                                )
                            )
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            color = ElectricViolet.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (isHi) "AI वीडियो स्टूडियो" else "REAL AI VIDEO STUDIO",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = if (isHi) "टेक्स्ट या फोटो से सिनेमाई वीडियो बनाएं"
                            else "Turn Hindi or English prompts into MP4 videos",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Error Banner (surfaces real API / network / validation errors)
            AnimatedVisibility(visible = state.errorMessage != null) {
                Card(
                    modifier = Modifier.testTag("error_banner"),
                    colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralError)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = state.errorMessage.orEmpty(),
                            color = TextPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = viewModel::clearError,
                            modifier = Modifier.testTag("dismiss_error_button")
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(id = R.string.cd_dismiss_error),
                                tint = TextSecondary
                            )
                        }
                    }
                }
            }

            // Mode Switcher: Text-to-Video vs Image-to-Video
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModeTab(
                    selected = state.mode == GenerationMode.TEXT_TO_VIDEO,
                    label = if (isHi) "टेक्स्ट से वीडियो" else "Text to Video",
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_text_to_video"),
                    onClick = { if (!state.isGenerating) viewModel.setMode(GenerationMode.TEXT_TO_VIDEO) }
                )
                ModeTab(
                    selected = state.mode == GenerationMode.IMAGE_TO_VIDEO,
                    label = if (isHi) "फोटो से वीडियो" else "Image to Video",
                    icon = Icons.Rounded.Image,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_image_to_video"),
                    onClick = { if (!state.isGenerating) viewModel.setMode(GenerationMode.IMAGE_TO_VIDEO) }
                )
            }

            // Image Upload Card (Image-to-Video via zero-permission Photo Picker)
            AnimatedVisibility(visible = state.mode == GenerationMode.IMAGE_TO_VIDEO) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, BorderSubtle),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_image_card")
                        .clickable(enabled = !state.isGenerating) {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                ) {
                    if (state.selectedImageUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                        ) {
                            AsyncImage(
                                model = state.selectedImageUri,
                                contentDescription = stringResource(id = R.string.cd_selected_frame),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            FilledTonalButton(
                                onClick = { viewModel.setImageUri(null) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .testTag("remove_image_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isHi) "हटाएं" else "Remove")
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (isHi) "एनिमेट करने के लिए फोटो चुनें"
                                else "Tap to choose a starting image",
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = "JPG, PNG, WEBP",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Prompt Input (Hindi & English)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isHi) "वीडियो प्रॉम्प्ट (हिन्दी या English)"
                    else "Video Prompt (English or हिन्दी)",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                OutlinedTextField(
                    value = state.prompt,
                    onValueChange = viewModel::setPrompt,
                    enabled = !state.isGenerating,
                    minLines = 3,
                    maxLines = 6,
                    placeholder = {
                        Text(
                            if (isHi) "उदाहरण: बारिश में ताजमहल का सुंदर सिनेमैटिक शॉट..."
                            else "Describe your scene... e.g. A glowing lantern floating over a calm river at night",
                            color = TextSecondary
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceDark,
                        unfocusedContainerColor = SurfaceDark,
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = BorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prompt_input")
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    samplePrompts.forEachIndexed { idx, sample ->
                        SuggestionChip(
                            onClick = { if (!state.isGenerating) viewModel.setPrompt(sample) },
                            label = {
                                Text(
                                    sample.take(32) + if (sample.length > 32) "..." else "",
                                    maxLines = 1
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = SurfaceElevated,
                                labelColor = TextSecondary
                            ),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.testTag("sample_prompt_$idx")
                        )
                    }
                }
            }

            // Aspect Ratio Selector (9:16, 16:9, 1:1)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isHi) "वीडियो फॉर्मेट (Aspect Ratio)" else "Video Format",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        Triple("9:16", "Reels / Shorts", Icons.Rounded.StayCurrentPortrait),
                        Triple("16:9", "YouTube / HD", Icons.Rounded.StayCurrentLandscape),
                        Triple("1:1", "Square Post", Icons.Rounded.CropSquare)
                    ).forEach { (ratio, subtitle, icon) ->
                        val selected = state.aspectRatio == ratio
                        val tag = "ratio_${ratio.replace(":", "_")}"
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) ElectricViolet.copy(alpha = 0.2f) else SurfaceDark
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selected) ElectricViolet else BorderSubtle
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag(tag)
                                .clickable(enabled = !state.isGenerating) {
                                    viewModel.setAspectRatio(ratio)
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (selected) NeonCyan else TextSecondary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(ratio, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text(
                                    subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Duration Selector (4s - 15s)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isHi) "वीडियो की लंबाई" else "Video Duration",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4, 6, 8, 10, 15).forEach { sec ->
                        FilterChip(
                            selected = state.durationSec == sec,
                            onClick = { if (!state.isGenerating) viewModel.setDuration(sec) },
                            label = { Text("${sec}s") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = SurfaceDark,
                                selectedContainerColor = ElectricViolet,
                                selectedLabelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("duration_$sec")
                        )
                    }
                }
            }

            // Visual Filter Selector
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("filter_selector_section")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isHi) "फ़िल्टर (Visual Style)" else "Filter",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                    }
                    if (state.selectedFilter != VideoFilter.NONE) {
                        Surface(
                            color = ElectricViolet.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (isHi) state.selectedFilter.labelHi else state.selectedFilter.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VideoFilter.entries.forEach { filter ->
                        FilterOptionCard(
                            filter = filter,
                            selected = state.selectedFilter == filter,
                            enabled = !state.isGenerating,
                            isHindi = isHi,
                            onClick = { viewModel.setFilter(filter) }
                        )
                    }
                }
            }

            // AI Background Music Section
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderSubtle),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = NeonCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isHi) "ऑडियो और AI बैकग्राउंड म्यूजिक"
                            else "Audio & AI Background Music",
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            MusicMode.AI_MUSIC to (if (isHi) "AI म्यूजिक" else "AI Music"),
                            MusicMode.NATIVE_AUDIO to (if (isHi) "सीन ऑडियो" else "Scene Audio"),
                            MusicMode.NONE to (if (isHi) "म्यूट" else "Silent")
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = state.musicMode == mode,
                                onClick = { if (!state.isGenerating) viewModel.setMusicMode(mode) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = SurfaceElevated,
                                    selectedContainerColor = ElectricViolet,
                                    selectedLabelColor = TextPrimary
                                ),
                                modifier = Modifier.testTag("music_mode_${mode.apiValue}")
                            )
                        }
                    }

                    AnimatedVisibility(visible = state.musicMode == MusicMode.AI_MUSIC) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MusicStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = state.musicStyle == style,
                                        onClick = {
                                            if (!state.isGenerating) viewModel.setMusicStyle(style)
                                        },
                                        label = { Text(if (isHi) style.labelHi else style.labelEn) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = SurfaceElevated,
                                            selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                            selectedLabelColor = NeonCyan
                                        ),
                                        modifier = Modifier.testTag("music_style_${style.apiValue}")
                                    )
                                }
                            }

                            if (state.musicStyle == MusicStyle.CUSTOM) {
                                OutlinedTextField(
                                    value = state.customMusicPrompt,
                                    onValueChange = viewModel::setCustomMusicPrompt,
                                    enabled = !state.isGenerating,
                                    placeholder = {
                                        Text(
                                            if (isHi) "म्यूजिक स्टाइल लिखें (जैसे: soft piano and rain)"
                                            else "Describe music mood (e.g. emotional acoustic guitar)"
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_music_input")
                                )
                            }
                        }
                    }
                }
            }

            // Real Generation Progress OR Primary Generate CTA
            if (state.isGenerating) {
                Card(
                    modifier = Modifier.testTag("generation_progress_card"),
                    colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                    border = BorderStroke(1.dp, ElectricViolet),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.stageMessage,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${state.progress}%",
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (state.progress.coerceIn(0, 100)) / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = NeonCyan,
                            trackColor = SurfaceDark
                        )
                        OutlinedButton(
                            onClick = viewModel::cancelGeneration,
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("cancel_generation_button")
                        ) {
                            Text(if (isHi) "रद्द करें" else "Cancel", color = CoralError)
                        }
                    }
                }
            } else {
                Button(
                    onClick = viewModel::generateVideo,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("generate_video_button")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(ElectricViolet, NeonCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.MovieCreation,
                                contentDescription = null,
                                tint = ObsidianBg
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isHi) "AI वीडियो बनाएं" else "Generate AI Video",
                                color = ObsidianBg,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ModeTab(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) ElectricViolet else SurfaceDark
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) TextPrimary else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) TextPrimary else TextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun FilterOptionCard(
    filter: VideoFilter,
    selected: Boolean,
    enabled: Boolean,
    isHindi: Boolean,
    onClick: () -> Unit
) {
    val (swatchBrush, icon) = when (filter) {
        VideoFilter.NONE -> Brush.linearGradient(
            listOf(SurfaceElevated, SurfaceDark)
        ) to Icons.Rounded.FilterNone
        VideoFilter.BLACK_AND_WHITE -> Brush.linearGradient(
            listOf(FilterBwLight, FilterBwDark)
        ) to Icons.Rounded.FilterBAndW
        VideoFilter.VINTAGE -> Brush.linearGradient(
            listOf(FilterVintageLight, FilterVintageDark)
        ) to Icons.Rounded.FilterVintage
        VideoFilter.CYBERPUNK -> Brush.linearGradient(
            listOf(FilterCyberPink, NeonCyan)
        ) to Icons.Rounded.Bolt
        VideoFilter.WARM_FILM -> Brush.linearGradient(
            listOf(FilterWarmAmber, FilterWarmCoral)
        ) to Icons.Rounded.WbSunny
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) ElectricViolet.copy(alpha = 0.2f) else SurfaceDark
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) NeonCyan else BorderSubtle
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .width(102.dp)
            .minimumInteractiveComponentSize()
            .testTag("filter_${filter.apiValue}")
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(swatchBrush)
                    .border(1.dp, BorderSubtle.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (filter == VideoFilter.NONE) TextSecondary else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = if (isHindi) filter.labelHi else filter.labelEn,
                color = if (selected) TextPrimary else TextSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
