# Historial de cambios (CHANGELOG)

Todas las modificaciones relevantes de **ElectroHome** se registran en este archivo siguiendo versionado semántico (`MAYOR.MENOR.PARCHE`) y compilación incremental (`versionCode`) sincronizados con `app/build.gradle.kts` y `BuildConfig`.

## [1.1.0] - Build 6 - 2026-12-19

### Nuevas funcionalidades (Editor profesional de tableros eléctricos)
- **Selector de sección de conductores (`ExposedDropdownMenuBox`):**
  - Nuevo componente `ConductorSectionSelector` con las 14 secciones normalizadas (`0,75` a `120 mm²`), extensible desde `ConductorSections.PRESET_OPTIONS`, más opción **"Sección personalizada…"** con validación numérica (coma o punto decimal).
  - Evaluación técnica contextual (`ConductorRecommendationEngine`) vinculable a un circuito real del proyecto: nunca marca una sección como universalmente recomendada, no inventa tablas de corriente admisible y muestra *"Selección pendiente de verificación técnica"* cuando faltan datos.
  - Cada conexión guarda su propia sección, circuito opcional y bornes lógicos de forma independiente.
- **Puntos de conexión independientes y movibles (coordenadas normalizadas `0,0..1,0`):**
  - Nuevo modelo `TerminalAnchor`, serializador compacto sin reflexión `TerminalAnchorCodec` y defaults por familia (`TerminalAnchorDefaults`).
  - Modo **"Editar bornes"** en `PanelEditorScreen` con áreas táctiles ampliadas, nombre y coordenadas `(X, Y)`, chips de selección directa, **"Restab. punto"**, **"Restab. todos"** y **"Guardar"**.
  - Arrastrar un punto mueve únicamente ese punto sin desplazar el dispositivo ni los demás bornes; las líneas vinculadas se actualizan en tiempo real preservando su identidad lógica, sección y circuito.
  - Opción persistente para mostrar/ocultar puntos de conexión (`AppPreferences.showConnectionPoints`).
- **Representación gráfica vectorial de componentes (`ComponentArtRenderer.kt`):**
  - Ilustraciones vectoriales técnicas reconocibles compartidas entre el canvas, tarjetas del catálogo, vista previa y barra de selección (termomagnéticos, diferenciales con botón `T`, protectores de tensión con visor `220V`, DPS con cartuchos, contactores, relés, temporizadores, guardamotores, portafusibles, medidores `kWh`, transformadores, fuentes, peines/barras, borneras, conductores, punteras, canaletas, gabinetes y accesorios). Sin logotipos inventados; equipos genéricos marcados como ilustrativos.
  - Se agregaron ítems genéricos de catálogo para `Portafusible DIN 1P (10×38)` y `Medidor de Energía DIN 1F` con carga incremental segura en `CatalogRepository.seedIfEmpty()`.
- **Catálogo visual y vista previa antes de agregar (`PanelCatalogDialogs.kt`):**
  - `VisualCatalogPickerDialog` organizado en las 8 categorías solicitadas (*Protecciones, Maniobra y control, Distribución, Medición, Alimentación, Conexiones y terminales, Gabinetes y accesorios, Domótica y automatización*), buscador, ilustraciones, especificaciones reales y botones de vista previa/agregar.
  - `ComponentPreviewDialog` con ilustración ampliada, vista previa de ubicación de bornes, ficha técnica y explicación *"¿Para qué sirve?"* para principiantes.
- **Usabilidad para principiantes y cableado interactivo:**
  - Guía rápida de 7 pasos (`PanelEditorGuideDialog`), leyenda visual de colores (`Ent.`, `Sal.`, `N`, `PE`), estado de conexión en la tarjeta del dispositivo y confirmación al eliminar equipos con cables conectados.
  - Líneas ortogonales enrutadas por canales con etiquetas centrales (código de circuito + sección en mm²) y selección directa tocando una línea para editarla (`EditConnectionDialog`) sin alterar las demás conexiones.
  - Diagrama de tablero en `PdfReportGenerator` actualizado para mostrar código de circuito y trazar las conexiones sobre los bornes normalizados.

### Optimizaciones de rendimiento
- **Canvas de 2 capas en `PanelCanvas.kt`:** Capa base estática (gabinete, barras N/PE, rieles DIN, cuerpos vectoriales) separada de la capa overlay dinámica (ghost de arrastre, cables, badges y manijas de bornes). Al mover un punto de conexión solo se redibuja el overlay y no hay escrituras SQLite hasta soltar (`onDragEnd`).

### Cambios de arquitectura y base de datos
- **Room/SQLite v3 → v4 (`MIGRATION_3_4`, no destructiva):** Se agregaron `terminals_json` en `board_placements` y `from_terminal_id`, `to_terminal_id`, `circuit_code` en `board_connections` (todos con default `''` para compatibilidad total con datos previos).
- **Respaldo JSON v4 (`BackupManager`):** Incrementado `CURRENT_SCHEMA_VERSION = 4` manteniendo lectura compatible de respaldos v1, v2 y v3.

---

## [1.0.1] - Build 5 - 2026-12-19

### Errores corregidos
- **Navegación y Splash (`NavController`):** Se eliminó el destino `SPLASH` del `NavHost` y se estableció `HOME` como `startDestination` real. `SplashScreen` ahora se muestra como overlay con `AnimatedVisibility` y estado `rememberSaveable`, eliminando la advertencia `Ignoring popBackStack to destination ...` al cambiar de pestaña inferior y evitando que el splash vuelva a reproducirse al rotar o cambiar el tema.
- **Pop seguro en navegación:** Se agregó `safePopBackStack()` en `MainActivity` verificando `Lifecycle.State.RESUMED` y existencia de entrada previa antes de ejecutar `popBackStack()`, más una guarda para evitar navegar a la ruta activa.
- **Eliminación de tablero inalcanzable:** Se agregó la opción *"Eliminar tablero actual"* al menú selector de tableros en `PanelEditorScreen.kt` para exponer el diálogo de confirmación `showDeleteBoardConfirm`, que antes existía sin punto de entrada en la interfaz.
- **Respaldo individual incompleto:** `ProjectRepository.buildSingleProjectBackupJson(...)` ahora exporta todas las entidades hijas del proyecto (tableros, colocaciones, conexiones, ambientes, circuitos, puntos eléctricos, dispositivos y reglas de domótica, y documentos), en lugar de solo `projects` e `history`.
- **Concurrencia en seed de catálogo:** Se agregó `seedMutex` en `CatalogRepository.seedIfEmpty()` para evitar inserciones duplicadas simultáneas cuando `CatalogViewModel` y `PanelViewModel` se inicializan en paralelo.
- **Concurrencia en Undo/Redo del editor:** Se protegió `undoStack`/`redoStack` con `historyMutex` en `PanelViewModel`, leyendo atómicamente el estado actual en Room antes de revertir/rehacer y capturando fallos con `runCatching`.
- **Restauración atómica de respaldos:** `MainViewModel.confirmPendingRestore` ahora ejecuta borrados e inserciones dentro de `database.withTransaction { ... }` en `Dispatchers.IO`, filtrando tableros por `validProjectIds` para evitar inconsistencias parciales.
- **Doble exportación de PDF:** Se agregó guarda `isGeneratingPdf` en `MainActivity` para prevenir generaciones concurrentes al tocar rápidamente Guardar/Compartir PDF.
- **Manejo de errores CRUD:** Se envolvieron las operaciones CRUD de `EngineeringWorkspaceViewModel` en `runCatching` emitiendo mensajes de error en español ante fallos.
- **Limpieza de imports:** Se eliminó el import no utilizado `Icons.Rounded.Person` en `SettingsScreen.kt`.

### Optimizaciones de rendimiento y arquitectura
- **Reescritura de `PanelCanvas` para fluidez 60fps:**
  - Caché de `Paint`, `Typeface`, `PathEffect` y `Path` reutilizables en `PanelCanvasPaints(isDark)` recordado por tema (elimina decenas de asignaciones nativas por frame).
  - Caché de `CanvasGeometry` (`remember(board.rows, board.modulesPerRow)`) y `placementsById` (`remember(placements)`).
  - `Modifier.clipToBounds()` en el contenedor del canvas y colores/acentos estáticos hoisted fuera del bucle de dibujo.
  - `pointerInput` estabilizado con clave `board.id` y `rememberUpdatedState` para evitar cancelaciones de gestos durante el arrastre.
  - Vista previa local en fase de dibujo durante el arrastre (`dragTargetRow`/`dragTargetMod` con resaltado discontinuo): cero escrituras SQLite mientras se mueve el dedo; se realiza una única escritura y un único snapshot Undo en `onDragEnd`.
- **Cálculos fuera del hilo principal:** Se reemplazaron propiedades calculadas `get()` en `MainViewModel`, `CatalogViewModel`, `PanelViewModel` y `EngineeringWorkspaceViewModel` por campos precalculados dentro de `combine` + `.flowOn(Dispatchers.Default)` y `.distinctUntilChanged()` en flujos de ID activo.
- **Parseo y serialización en segundo plano:** `MainViewModel` mueve la generación de JSON de respaldo a `Dispatchers.IO` y el parseo en `stageRestoreFromJson` a `Dispatchers.Default`.
- **Animación de `SplashScreen` en fase de dibujo:** Se reemplazaron `.alpha(...)`/`.scale(...)` por `.graphicsLayer { ... }` para evitar recomposiciones por frame, y se protegió `onFinished` con `rememberUpdatedState`.
- **Formateo de fechas thread-safe sin asignaciones por ítem:** `DateFormatUtil` ahora utiliza `ThreadLocal<SimpleDateFormat>`.
- **Claves estables en listas Compose:** Se agregaron claves únicas (`key = { ... }`) en `CatalogScreen` (`LazyRow` de filtros), `ProjectsScreen` (`LazyRow` de filtros) y `AutomationScreen` (`LazyColumn` de resultados de simulación usando el nuevo campo `SimulationStepResult.ruleId`).

### Cambios de arquitectura
- Sin migración de stack ni eliminación de funciones: se mantiene Kotlin + Jetpack Compose + Material 3 + Room/SQLite v3.
- `AutomationSimulator.SimulationStepResult` incorpora `ruleId: String` para identificación unívoca y estable en UI.

---

## [1.0.0] - Build 4 - 2026-12-19

### Versión inicial completa (Etapas 0–6 offline)
- Arquitectura completa Kotlin + Jetpack Compose + Material 3 + Room v3 (`electrohome_local.db`, 13 tablas con `MIGRATION_1_2` y `MIGRATION_2_3`).
- Gestión de proyectos, catálogo eléctrico extensible, diseñador gráfico de tableros DIN con conexiones y validaciones geométricas, ambientes/puntos/circuitos/cálculos preliminares trazables, domótica cableada/inalámbrica y simulador local.
- Generación de informes PDF multipágina nativos (`PdfDocument`) con leyenda obligatoria, exportación CSV y `FileProvider` para compartir.
- Respaldo y restauración JSON v3 con Moshi, temas claro/oscuro/sistema, pantalla About conectada dinámicamente a `BuildConfig`, fuentes locales (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`) e icono adaptativo personalizado.
- Identidad y créditos editables retirados de `SettingsScreen` conforme a instrucción previa del usuario.
