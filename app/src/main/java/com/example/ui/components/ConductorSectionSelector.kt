package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.CircuitEntity
import com.example.domain.model.ConductorEvaluationContext
import com.example.domain.model.ConductorSections
import com.example.domain.model.SectionRecommendationLevel
import com.example.domain.model.WireType
import com.example.ui.theme.ElectroHomeThemeExtras

/**
 * Material 3 ExposedDropdownMenuBox for selecting a conductor cross-section per connection.
 * Includes all 14 preset metric sizes (0,75..120 mm²) plus a validated custom value option,
 * and displays honest data-driven technical explanations without universal recommendations.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConductorSectionSelector(
    selectedSection: String,
    wireType: WireType,
    evaluationContext: ConductorEvaluationContext,
    linkedCircuit: CircuitEntity?,
    onSectionChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = ElectroHomeThemeExtras.colors
    var expanded by remember { mutableStateOf(false) }

    val isPreset = remember(selectedSection) {
        ConductorSections.PRESET_OPTIONS.any { it.label.equals(selectedSection.trim(), ignoreCase = true) }
    }
    var customMode by remember { mutableStateOf(!isPreset && selectedSection.isNotBlank()) }
    var customInput by remember(selectedSection) {
        mutableStateOf(
            if (isPreset) "" else selectedSection.replace("mm²", "", ignoreCase = true).replace("mm2", "", ignoreCase = true).trim()
        )
    }

    val customError = remember(customMode, customInput) {
        if (!customMode || customInput.isBlank()) null
        else if (ConductorSections.parseSectionMm2(customInput) == null) {
            "Ingresá un valor numérico válido (> 0 y ≤ 1000 mm²)"
        } else null
    }

    val recommendation = remember(selectedSection, evaluationContext) {
        ConductorSections.evaluate(selectedSection, evaluationContext)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = if (customMode) "Personalizada (${selectedSection.ifBlank { "sin definir" }})" else selectedSection.ifBlank { "Seleccionar sección" },
                onValueChange = {},
                readOnly = true,
                label = { Text("Sección del conductor") },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(Color(wireType.hexColor), CircleShape)
                    )
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .testTag("conductor_section_dropdown")
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 300.dp)
            ) {
                ConductorSections.PRESET_OPTIONS.forEach { option ->
                    val hint = remember(option, evaluationContext, linkedCircuit) {
                        ConductorSections.contextualHintForOption(option, evaluationContext, linkedCircuit)
                    }
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.label,
                                    fontWeight = if (option.label == selectedSection) FontWeight.Bold else FontWeight.Normal
                                )
                                if (hint != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = if (hint.startsWith("ΔV alta") || hint.startsWith("Revisar")) {
                                            extra.warningBg
                                        } else {
                                            extra.automationBg
                                        },
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = hint,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hint.startsWith("ΔV alta") || hint.startsWith("Revisar")) {
                                                extra.warning
                                            } else {
                                                extra.automationAccent
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        },
                        onClick = {
                            customMode = false
                            onSectionChange(option.label)
                            expanded = false
                        }
                    )
                }
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    text = {
                        Text(
                            "Sección personalizada…",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    onClick = {
                        customMode = true
                        expanded = false
                    }
                )
            }
        }

        if (customMode) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { raw ->
                    customInput = raw
                    val parsed = ConductorSections.parseSectionMm2(raw)
                    if (parsed != null) {
                        onSectionChange(ConductorSections.formatSectionMm2(parsed))
                    } else if (raw.isNotBlank()) {
                        onSectionChange(raw.trim())
                    }
                },
                label = { Text("Valor personalizado (mm²)") },
                placeholder = { Text("Ej: 185 o 1,25") },
                suffix = { Text("mm²") },
                isError = customError != null,
                supportingText = customError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("conductor_section_custom_input")
            )
        }

        // Honest explanation banner
        val bg = when (recommendation.level) {
            SectionRecommendationLevel.ADVERTENCIA -> extra.warningBg
            SectionRecommendationLevel.ORIENTATIVA -> extra.automationBg
            SectionRecommendationLevel.VERIFICAR -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        }
        val fg = when (recommendation.level) {
            SectionRecommendationLevel.ADVERTENCIA -> extra.warning
            SectionRecommendationLevel.ORIENTATIVA -> extra.automationAccent
            SectionRecommendationLevel.VERIFICAR -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Surface(
            color = bg,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = if (recommendation.level == SectionRecommendationLevel.ADVERTENCIA) {
                        Icons.Rounded.WarningAmber
                    } else {
                        Icons.Rounded.Info
                    },
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = recommendation.shortBadge?.let { "$wireType · ${wireType.label} — $it" }
                            ?: "${wireType.label} · ${selectedSection.ifBlank { "Sin sección" }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                    Text(
                        text = recommendation.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
