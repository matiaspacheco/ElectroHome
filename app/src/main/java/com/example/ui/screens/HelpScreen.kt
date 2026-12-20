package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SafetyDisclaimerBanner
import com.example.ui.theme.ElectroHomeThemeExtras

private data class HelpItem(val question: String, val answer: String)

private val helpItems = listOf(
    HelpItem(
        "¿Qué está implementado en la versión 1.0?",
        "Todas las etapas locales (0 a 6): identidad visual ElectroHome, tema Claro/Oscuro/Auto, pantalla completa inmersiva, splash animado, proyectos CRUD en SQLite, catálogo eléctrico con alias configurable ('botineras'), editor interactivo de tableros DIN con conexiones y deshacer/rehacer, ambientes/puntos/circuitos con cálculos trazables, domótica cableada e inalámbrica con simulador local, informes técnicos PDF multipágina y respaldos JSON completos. La Etapa 7 (integración física con hardware real) cuenta con el contrato arquitectónico SmartHomeAdapterContract listo para futuros adaptadores."
    ),
    HelpItem(
        "¿Necesito conexión a Internet?",
        "No. Todas las funciones principales trabajan 100% offline usando SQLite local (Room v3), generación nativa de PDF multipágina y exportación/importación JSON mediante el selector nativo de Android."
    ),
    HelpItem(
        "¿Cuál es la diferencia entre Modo Guiado y Modo Técnico?",
        "Modo Guiado agrega explicaciones claras y consejos contextuales pensados para principiantes o estudiantes. Modo Técnico simplifica las ayudas y habilita campos adicionales como autoridad competente. Podés cambiar entre ambos en cualquier momento sin perder información."
    ),
    HelpItem(
        "¿Cómo funcionan las copias de seguridad?",
        "Desde Ajustes → Respaldar se genera un archivo JSON validado con tus proyectos, historial y preferencias. Desde Restaurar podés importar ese archivo con una vista previa antes de aplicar cambios. También podés exportar un proyecto individual desde su vista de detalle."
    ),
    HelpItem(
        "¿Los datos DEMO se mezclan con proyectos reales?",
        "No se carga ningún proyecto ficticio automáticamente. Si elegís 'Cargar DEMO' para probar la interfaz, el registro queda marcado explícitamente con la etiqueta DEMO y puede eliminarse cuando quieras."
    ),
    HelpItem(
        "¿La aplicación certifica instalaciones según AEA 90364?",
        "No. ElectroHome es una herramienta de planificación, asistencia técnica y documentación preliminar. Nunca reemplaza el proyecto firmado, las mediciones, la inspección ni la intervención de un profesional habilitado."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val extra = ElectroHomeThemeExtras.colors
    var expandedIndex by remember { mutableStateOf<Int?>(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ayuda y Guía Rápida") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_button_desc)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(helpItems) { index, item ->
                    val expanded = expandedIndex == index
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedIndex = if (expanded) null else index },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.subtleBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.question,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (expanded) "Contraer" else "Expandir",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            AnimatedVisibility(visible = expanded) {
                                Text(
                                    text = item.answer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    SafetyDisclaimerBanner()
                }
            }
        }
    }
}
