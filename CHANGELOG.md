# Historial de cambios (CHANGELOG)

Todas las modificaciones relevantes de **ElectroHome** se registran en este archivo siguiendo versionado semántico (`MAYOR.MENOR.PARCHE`) y compilación incremental (`versionCode`) sincronizados con `app/build.gradle.kts` y `BuildConfig`.

## [1.3.0] - Build 8 - 2026-12-20

### Nuevas funcionalidades (Salida gráfica de circuito y canalizaciones externas interactivas)
- **Componente físico «SALIDA DE CIRCUITO» (`SALIDA_CIRCUITO`):**
  - Nuevo ítem genérico en catálogo (`gen_salida_circuito`, 2 módulos DIN, 3 polos L/N/PE) con ilustración vectorial dedicada en `ComponentArtRenderer` y bornes independientes `in_l`, `in_n` e `in_pe` compatibles con protecciones y barras/borneras N/PE (manteniendo bloqueada la unión genérica `N ↔ PE`).
  - Incorporar un circuito desde **«CIRCUITOS DISPONIBLES»** (`AGREGAR AL TABLERO` / `CREAR SALIDA`) genera automáticamente una instancia real, movible, seleccionable y conectable de `SALIDA_CIRCUITO` en el tablero sin duplicar vínculos ni salidas.
  - La tarjeta gráfica muestra código, nombre/ambiente destino, sección y estado en vivo de los bornes **L / N / PE** (rellenos cuando están cableados, contorno cuando están pendientes).
- **Canalizaciones de salida externas en el canvas y recorrido editable:**
  - Nueva zona visual **«CANALIZACIONES DE SALIDA»** claramente separada debajo del gabinete con enlace discontinuo desde la salida del tablero a tarjetas interactivas (o acceso rápido `+ Canalización`).
  - `ConduitEditorDialog` (accesible desde el tablero y desde *Instalación → Canalizaciones*) suma **segmentos de recorrido editables** (`TRAMO`, `CAJA_PASO`, `DERIVACION`) con suma orientativa de longitud y **selección múltiple de puntos eléctricos reales** (`linked_point_ids_csv`) sin duplicar entidades.
- **Franja rápida de propiedades y trazabilidad unificada:**
  - Al seleccionar una `SALIDA_CIRCUITO` en `PanelEditorScreen` se muestra una franja con datos del circuito, ambiente, L/N/PE, puntos vinculados, canalización y accesos **`Ver ruta`**, **`Canalización`** y **`Configurar`**.
  - `InstallationOverviewPanel` (**Vista B**) e informe PDF (`PdfReportGenerator`) reflejan la ruta completa `Tablero → Protección → Salida → Circuito`, estado L/N/PE, segmentos de recorrido y puntos vinculados, conservando intacta la leyenda obligatoria.
  - `PanelIntegrationValidator` (`INT-03`) verifica que cada circuito incorporado posea su salida gráfica física.

### Correcciones y persistencia
- **Prevención de borrado en cascada al mover/editar componentes:** `BoardDao.upsertPlacement` pasó de `OnConflictStrategy.REPLACE` a `insertPlacementIfAbsent` (`IGNORE`) + `updatePlacement` dentro de `@Transaction`, evitando que mover o editar un componente borre sus cables en `board_connections`.
- **Room/SQLite v5 → v6 (`MIGRATION_5_6`, no destructiva):** Columnas aditivas `output_placement_id` en `board_circuit_links` y `route_segments_json`, `linked_point_ids_csv`, `exit_placement_id` en `conduits`.
- **Respaldo JSON v6 (`BackupManager`):** `CURRENT_SCHEMA_VERSION = 6` manteniendo lectura retrocompatible de respaldos v1–v5.

---

## [1.2.0] - Build 7 - 2026-12-20

### Nuevas funcionalidades (Prompt Maestro — Integración total de tablero, circuitos, borneras N/PE y canalizaciones)
- **Integración automática de circuitos del proyecto (`CIRCUITOS DEL PROYECTO`):**
  - El editor de tableros lista en vivo todos los circuitos creados en *Instalación eléctrica* con ambiente, cantidad de puntos, potencia, corriente estimada, protección, sección, canalización, estado de revisión y botón **`INCORPORAR AL TABLERO`**.
  - Vínculo único persistente (`board_circuit_links` con índice único `(board_id, circuit_id)`): **no duplica circuitos** y refleja cambios en nombre, potencia o ambiente sin borrar la distribución ni las coordenadas personalizadas de bornes.
- **Barras y borneras de Neutro (N) y Puesta a Tierra (PE) con bloqueo de seguridad:**
  - Nuevos elementos genéricos en catálogo: Interruptor General 2P 40A, DPS Tipo 1 y Tipo 3, Barra de Fase (L), Barra de Neutro (N), Barra de Puesta a Tierra (PE), Bornera de Distribución, Bornera de Neutro (N) configurable, Bornera de Protección (PE) configurable, Puente Eléctrico Aislado y Riel DIN 35 mm.
  - Polaridad estricta (`L`, `N`, `PE`) y capacidad configurable de bornes en `TerminalAnchorDefaults`.
  - Validador `ElectricalTerminalCompatibility`: **bloquea la unión genérica N ↔ PE dentro del tablero** (explicando dependencia del esquema TT/TN-S/TN-C-S, origen y normativa vigente) y bloquea incompatibilidades entre conductores `FASE`/`NEUTRO`/`PE` y bornes.
- **Canalizaciones externas y salidas del tablero (`conduits`):**
  - Nueva pestaña **Canalizaciones** en `ElectricalScreen` (CRUD completo para cañerías, conductos, bandejas, canaletas exteriores, cajas de paso y derivación), vinculables a circuitos y ambientes origen/destino, con cálculo honesto de ocupación geométrica (`NO_VERIFICADO` si faltan áreas reales).
  - Edición completa (conservando IDs) de ambientes, puntos eléctricos y circuitos en `ElectricalScreen` + selector opcional de ambiente principal en circuitos.
- **3 vistas unificadas sobre la misma fuente SQLite:**
  - Selector superior en `PanelEditorScreen`: **Tablero** (canvas DIN interactivo, 10 zonas configurables `PanelZone`, bornes independientes), **Instalación** (`InstallationOverviewPanel`: recorrido `TABLERO → Cto → Protección/L/N/PE → Canalización → Puntos`) y **Unifilar** (`UnifilarDiagramCanvas`: esquema unifilar dinámico con barras L/N/PE separadas).
- **Metadatos extendidos de conductores y validaciones de integración:**
  - `BoardConnectionEntity` y los diálogos de conexión suman material, aislación, cantidad de conductores, longitud, temperatura ambiente y método de instalación.
  - `PanelIntegrationValidator` audita reglas `INT-01..INT-05` diferenciando `CONFORME`, `NO_CONFORME`, `ADVERTENCIA`, `NO_VERIFICADO` y `NO_APLICA`.
- **Informe PDF ampliado:** Incorpora barras/borneras N y PE, esquema unifilar y salidas vinculadas, metadatos extendidos de conexiones, tabla de canalizaciones externas y reglas de integración, manteniendo intacta la leyenda obligatoria.

### Cambios de arquitectura y base de datos
- **Room/SQLite v4 → v5 (`MIGRATION_4_5`, no destructiva):** Nuevas tablas `conduits` y `board_circuit_links` (índice único `(board_id, circuit_id)`), y columnas aditivas con defaults en `circuits`, `board_placements` y `board_connections`.
- **Respaldo JSON v5 (`BackupManager`):** `CURRENT_SCHEMA_VERSION = 5`, exportando y restaurando atómicamente `conduits` y `boardCircuitLinks`, con compatibilidad retroactiva total para respaldos v1–v4.

---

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
