package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.CatSyllableKind
import com.example.audio.CatVoice
import com.example.audio.OtterSyllableKind
import com.example.audio.OtterVoice
import com.example.ui.CompanionSpecies
import com.example.ui.catVoiceDrawableRes
import com.example.ui.otterVoiceDrawableRes
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAcousticColors

@Composable
internal fun CompanionSpeciesSwitcher(
    selectedSpecies: CompanionSpecies,
    activeCatVoice: CatVoice,
    activeOtterVoice: OtterVoice,
    onSelectSpecies: (CompanionSpecies) -> Unit,
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(CompanionSpecies.CAT, CompanionSpecies.OTTER).forEach { item ->
                val selected = selectedSpecies == item
                val iconRes = if (item == CompanionSpecies.CAT) {
                    catVoiceDrawableRes(activeCatVoice)
                } else {
                    otterVoiceDrawableRes(activeOtterVoice)
                }
                val label = if (item == CompanionSpecies.CAT) {
                    stringResource(R.string.companion_species_cat)
                } else {
                    stringResource(R.string.companion_species_otter)
                }
                Surface(
                    onClick = { onSelectSpecies(item) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        acoustic.navHaloGlow.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = if (selected) {
                        BorderStroke(1.6.dp, acoustic.navHaloRim)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("species_tab_${item.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CatPersonaSelectorRow(
    selectedVoice: CatVoice,
    onSelectVoice: (CatVoice) -> Unit
) {
    val acoustic = LocalAcousticColors.current
    val topRow = listOf(CatVoice.MY_CAT, CatVoice.ORANGE_TABBY, CatVoice.TUXEDO)
    val bottomRow = listOf(CatVoice.CALICO, CatVoice.KITTEN)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(topRow, bottomRow).forEach { catRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                catRow.forEach { voice ->
                    val selected = selectedVoice == voice
                    Surface(
                        onClick = { onSelectVoice(voice) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            acoustic.navHaloGlow.copy(alpha = 0.20f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) acoustic.navHaloRim else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cat_voice_${voice.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(catVoiceDrawableRes(voice)),
                                contentDescription = null,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = catVoiceLabel(voice),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NapTailResponseModeToggle(
    tailOnlyNap: Boolean,
    onSetTailOnlyNap: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val acoustic = LocalAcousticColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val options = listOf(
                false to stringResource(R.string.cat_nap_mode_tail_purr),
                true to stringResource(R.string.cat_nap_mode_tail_only)
            )
            options.forEach { (isTailOnlyOption, label) ->
                val selected = tailOnlyNap == isTailOnlyOption
                Surface(
                    onClick = { onSetTailOnlyNap(isTailOnlyOption) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                    },
                    border = if (selected) {
                        BorderStroke(1.4.dp, acoustic.navHaloRim)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(
                            if (isTailOnlyOption) "cat_nap_mode_tail_only" else "cat_nap_mode_tail_purr"
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun OtterFamilyRosterGrid(
    selectedVoice: OtterVoice,
    onSelectVoice: (OtterVoice) -> Unit
) {
    val acoustic = LocalAcousticColors.current
    val cousinsAndNephews = listOf(
        OtterVoice.COUSIN,
        OtterVoice.SCHOLAR,
        OtterVoice.CROWN_NEPHEW,
        OtterVoice.BLISS_NEPHEW
    )
    val siblings = listOf(
        OtterVoice.CLASSIC,
        OtterVoice.BROTHER,
        OtterVoice.SISTER
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(cousinsAndNephews, siblings).forEach { familyRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                familyRow.forEach { voice ->
                    val selected = selectedVoice == voice
                    Surface(
                        onClick = { onSelectVoice(voice) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            acoustic.navHaloGlow.copy(alpha = 0.20f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.6.dp else 1.dp,
                            color = if (selected) acoustic.navHaloRim else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("otter_voice_${voice.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(otterVoiceDrawableRes(voice)),
                                contentDescription = null,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = otterVoiceLabel(voice),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompanionPhraseBreakdownCard(
    title: String,
    emptyHint: String,
    syllableLabels: List<String>,
    envelope: List<Float>,
    isTalkingNow: Boolean
) {
    val acoustic = LocalAcousticColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (syllableLabels.isEmpty()) {
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val barColor = if (isTalkingNow) acoustic.navHaloRim else MaterialTheme.colorScheme.primary
                val barBgColor = MaterialTheme.colorScheme.surfaceVariant

                if (envelope.isNotEmpty()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("otter_phrase_envelope_canvas")
                    ) {
                        val count = envelope.size
                        val slotW = size.width / count.coerceAtLeast(1)
                        val barW = (slotW * 0.68f).coerceIn(2.dp.toPx(), 10.dp.toPx())
                        val corner = CornerRadius(barW * 0.5f, barW * 0.5f)
                        for (i in 0 until count) {
                            val amp = envelope[i].coerceIn(0.08f, 1f)
                            val barH = size.height * amp
                            val left = i * slotW + (slotW - barW) * 0.5f
                            val top = (size.height - barH) * 0.5f
                            drawRoundRect(
                                color = if (amp > 0.14f) barColor else barBgColor,
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = corner
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    syllableLabels.forEach { badgeText ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ParameterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    sliderTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(sliderTag)
        )
    }
}

@Composable
internal fun catVoiceLabel(voice: CatVoice): String = when (voice) {
    CatVoice.MY_CAT -> stringResource(R.string.cat_voice_my_cat)
    CatVoice.ORANGE_TABBY -> stringResource(R.string.cat_voice_tabby)
    CatVoice.TUXEDO -> stringResource(R.string.cat_voice_tuxedo)
    CatVoice.CALICO -> stringResource(R.string.cat_voice_calico)
    CatVoice.KITTEN -> stringResource(R.string.cat_voice_kitten)
}

@Composable
internal fun catSyllableLabel(kind: CatSyllableKind): String = when (kind) {
    CatSyllableKind.MEOW -> stringResource(R.string.cat_syllable_meow)
    CatSyllableKind.MRROW -> stringResource(R.string.cat_syllable_mrrow)
    CatSyllableKind.TRILL_CHIRRUP -> stringResource(R.string.cat_syllable_chirrup)
    CatSyllableKind.MEW -> stringResource(R.string.cat_syllable_mew)
    CatSyllableKind.PURR_MURMUR -> stringResource(R.string.cat_syllable_purr)
    CatSyllableKind.CHATTER -> stringResource(R.string.cat_syllable_chatter)
}

@Composable
internal fun otterVoiceLabel(voice: OtterVoice): String = when (voice) {
    OtterVoice.CLASSIC -> stringResource(R.string.otter_voice_classic)
    OtterVoice.BROTHER -> stringResource(R.string.otter_voice_brother)
    OtterVoice.SISTER -> stringResource(R.string.otter_voice_sister)
    OtterVoice.COUSIN -> stringResource(R.string.otter_voice_cousin)
    OtterVoice.SCHOLAR -> stringResource(R.string.otter_voice_scholar)
    OtterVoice.CROWN_NEPHEW -> stringResource(R.string.otter_voice_crown_nephew)
    OtterVoice.BLISS_NEPHEW -> stringResource(R.string.otter_voice_bliss_nephew)
}

@Composable
internal fun otterSyllableLabel(kind: OtterSyllableKind): String = when (kind) {
    OtterSyllableKind.COO -> stringResource(R.string.otter_syllable_coo)
    OtterSyllableKind.CHIRP -> stringResource(R.string.otter_syllable_chirp)
    OtterSyllableKind.CHATTER_TRILL -> stringResource(R.string.otter_syllable_trill)
    OtterSyllableKind.SQUEAK -> stringResource(R.string.otter_syllable_squeak)
    OtterSyllableKind.WHISTLE_WHINE -> stringResource(R.string.otter_syllable_whistle)
}
