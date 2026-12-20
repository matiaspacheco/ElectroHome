# ⚡ ElectroHome — Diseño eléctrico y domótica

[![Plataforma](https://img.shields.io/badge/plataforma-Android-3DDC84?logo=android&logoColor=white)](#)
[![Lenguaje](https://img.shields.io/badge/lenguaje-Kotlin-7F52FF?logo=kotlin&logoColor=white)](#)
[![UI](https://img.shields.io/badge/interfaz-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](#)
[![Estado](https://img.shields.io/badge/estado-En%20desarrollo-orange)](#)
[![Licencia](https://img.shields.io/badge/licencia-Por%20definir-lightgrey)](#)

Aplicación Android orientada al **diseño, organización, documentación y asistencia técnica de instalaciones eléctricas y proyectos de domótica residencial**. Su objetivo es reunir en una sola herramienta la planificación de circuitos, el armado visual de tableros, la selección de componentes, las verificaciones técnicas y la generación de documentación.

> **Estado del proyecto:** en desarrollo. Las funciones descritas representan el alcance funcional del proyecto; su disponibilidad puede variar según la versión publicada. Consulta el registro de cambios y la sección de funcionalidades para conocer qué está implementado y qué continúa en desarrollo.

---

## 📚 Tabla de contenidos

- [Descripción](#-descripción)
- [Objetivos](#-objetivos)
- [Características y alcance](#-características-y-alcance)
- [Editor visual de tableros](#-editor-visual-de-tableros)
- [Catálogo de componentes](#-catálogo-de-componentes)
- [Conductores y conexiones](#-conductores-y-conexiones)
- [Cálculos y verificaciones](#-cálculos-y-verificaciones)
- [Diseño de instalaciones](#-diseño-de-instalaciones)
- [Domótica y automatización](#-domótica-y-automatización)
- [Documentación y exportación PDF](#-documentación-y-exportación-pdf)
- [Experiencia de usuario](#-experiencia-de-usuario)
- [Funcionamiento sin conexión y datos](#-funcionamiento-sin-conexión-y-datos)
- [Tecnologías](#-tecnologías)
- [Arquitectura y calidad](#-arquitectura-y-calidad)
- [Instalación y ejecución](#-instalación-y-ejecución)
- [Versionado y registro de cambios](#-versionado-y-registro-de-cambios)
- [Seguridad y responsabilidad técnica](#-seguridad-y-responsabilidad-técnica)
- [Hoja de ruta](#-hoja-de-ruta)
- [Acerca de la aplicación](#-acerca-de-la-aplicación)
- [Créditos](#-créditos)
- [Contribuciones](#-contribuciones)
- [Licencia](#-licencia)
- [Aviso importante](#-aviso-importante)

---

## 🔎 Descripción

ElectroHome es una herramienta Android para organizar proyectos eléctricos y de automatización residencial desde el teléfono o dispositivo compatible.

El proyecto busca facilitar tanto el trabajo de diseño como el aprendizaje: los componentes deben poder reconocerse visualmente, las conexiones deben ser editables y la información técnica debe presentarse con explicaciones claras, sin ocultar las verificaciones que requiere una instalación real.

La aplicación está pensada para acompañar el proceso de diseño desde la creación del proyecto y sus ambientes hasta la composición del tablero, la definición de circuitos, la documentación y la revisión de advertencias.

## 🎯 Objetivos

- Centralizar la información de proyectos eléctricos y domóticos.
- Facilitar el armado visual de tableros eléctricos.
- Hacer más comprensibles los componentes y sus funciones.
- Permitir configurar conexiones y conductores de forma individual.
- Ayudar a organizar circuitos, cargas, ambientes y dispositivos.
- Presentar cálculos y verificaciones con sus datos y supuestos.
- Generar documentación técnica en PDF.
- Permitir trabajar sin conexión en las funciones locales.
- Mantener una base preparada para ampliar el catálogo y las integraciones futuras.

---

## 🧰 Características y alcance

### 1. Gestión de proyectos

- Crear, editar, consultar y eliminar proyectos.
- Duplicar proyectos como punto de partida para nuevos diseños.
- Archivar proyectos y organizarlos.
- Buscar y filtrar proyectos.
- Organizar ambientes, circuitos, cargas y componentes.
- Guardar cambios y recuperar el trabajo al volver a abrir un proyecto.
- Mantener los datos de cada proyecto separados y relacionados correctamente.

### 2. Diseño de instalaciones

- Organización de ambientes y sectores.
- Incorporación de puntos eléctricos y cargas.
- Definición y organización de circuitos.
- Soporte de diseños monofásicos y trifásicos.
- Asociación de cargas con sus circuitos.
- Registro de características y observaciones del diseño.
- Preparación de información para planos y documentación.

### 3. Editor gráfico de tableros

El editor de tableros es uno de los módulos centrales de la aplicación.

- Crear y configurar tableros y gabinetes.
- Organizar filas, módulos y espacios.
- Incorporar dispositivos eléctricos al tablero.
- Representar rieles DIN y ocupación modular cuando corresponda.
- Mover, seleccionar, editar y eliminar componentes.
- Organizar los elementos visualmente.
- Crear y editar conexiones entre bornes.
- Acercar, alejar y desplazar el área de trabajo.
- Deshacer y rehacer operaciones.
- Guardar y recuperar la composición del tablero.
- Ajustar los puntos de conexión de cada componente de manera independiente.

#### Puntos de conexión ajustables

Cada dispositivo puede contar con puntos de anclaje propios. La posición de cada punto debe poder editarse sin desplazar el dispositivo ni modificar los demás bornes.

El modelo de posiciones normalizadas permite conservar la ubicación de los puntos al cambiar el tamaño visual del componente o el zoom del tablero.

#### Representación física y esquemática

El alcance contempla dos formas complementarias de visualizar los componentes:

- **Vista física:** representación visual del dispositivo para reconocer su apariencia.
- **Vista esquemática:** símbolo o representación técnica con bornes y conexiones.

### 4. Catálogo visual de componentes

El catálogo está pensado para que el usuario pueda identificar un elemento antes de incorporarlo al tablero.

Categorías contempladas:

- Protecciones eléctricas.
- Maniobra y control.
- Distribución.
- Medición.
- Alimentación.
- Conexiones y terminales.
- Gabinetes y accesorios.
- Domótica y automatización.

Entre los componentes previstos se incluyen:

- Interruptores termomagnéticos.
- Interruptores diferenciales.
- Protectores contra sobretensiones (DPS).
- Contactores y relés.
- Guardamotores.
- Fusibles.
- Borneras y barras de distribución.
- Peines de conexión.
- Fuentes de alimentación.
- Medidores y transformadores.
- Rieles DIN, gabinetes y accesorios.

Cada ficha podrá incluir, según la información disponible:

- Imagen o ilustración.
- Nombre y categoría.
- Descripción sencilla.
- Función principal.
- Datos técnicos.
- Fabricante y modelo, cuando estén documentados.
- Cantidad de módulos DIN, cuando corresponda.
- Identificación de bornes y puntos de conexión.

El catálogo debe distinguir claramente entre datos reales de fabricante y representaciones genéricas ilustrativas. No se deben inventar especificaciones técnicas.

### 5. Conductores y conexiones

- Crear conexiones entre puntos de distintos componentes.
- Editar cada conexión de forma independiente.
- Definir sección del conductor en mm².
- Identificar origen, destino y circuito.
- Visualizar el recorrido de las conexiones.
- Asignar información de identificación y color cuando corresponda.
- Conservar las propiedades de cada conexión al guardar el proyecto.

#### Selector de sección

El editor contempla un selector desplegable de secciones preestablecidas:

`0,75 · 1 · 1,5 · 2,5 · 4 · 6 · 10 · 16 · 25 · 35 · 50 · 70 · 95 · 120 mm²`

También se contempla la posibilidad de ingresar una sección personalizada.

Las recomendaciones de sección no deben ser universales: dependen de la corriente, el tipo de circuito, el método de instalación, el material, la longitud, la temperatura, la caída de tensión, la protección y las demás condiciones aplicables. Cuando falten datos, la aplicación debe indicarlo y evitar presentar una selección como verificada.

### 6. Cálculos y verificaciones

El alcance contempla herramientas de asistencia para cálculos eléctricos y comprobaciones de diseño, con presentación de:

- Datos de entrada.
- Fórmulas utilizadas.
- Resultados y unidades.
- Supuestos adoptados.
- Límites y condiciones de aplicación.
- Advertencias y datos pendientes.
- Referencias técnicas cuando estén disponibles.

Las verificaciones deben diferenciar claramente entre:

- **Conforme:** se cumplen los criterios evaluados con los datos disponibles.
- **No conforme:** se detecta un incumplimiento en los criterios evaluados.
- **Advertencia:** existe una condición que requiere atención.
- **No verificado:** faltan datos o no se pudo realizar la comprobación.
- **No aplica:** el criterio no corresponde al caso.

La aplicación no debe inventar resultados ni presentar un cálculo parcial como una certificación.

### 7. Normativa y contexto de uso

El proyecto considera como referencias de trabajo el marco técnico aplicable en Argentina, incluyendo las reglamentaciones AEA pertinentes y normas IRAM/IEC que correspondan.

La aplicación debe permitir considerar provincia, localidad, distribuidora y condiciones particulares del proyecto. Los requisitos pueden variar según la jurisdicción y el tipo de instalación.

No se debe afirmar que un diseño cumple automáticamente con una norma si no se dispone de los datos, criterios y verificaciones necesarios. Las referencias normativas deben poder identificarse y mantenerse actualizadas.

### 8. Domótica y automatización

El módulo de domótica contempla la planificación y documentación de dispositivos y automatizaciones residenciales.

#### Tecnologías y protocolos contemplados

**Cableados:**
- KNX.
- RS-485.
- Modbus RTU/TCP.
- Ethernet.
- DALI.

**Inalámbricos:**
- Wi-Fi.
- Zigbee.
- Z-Wave.
- Matter.
- Thread.
- Bluetooth Low Energy (BLE).

Matter se considera un estándar que puede operar sobre redes IP compatibles, como Wi-Fi/Ethernet o Thread; no se modela como una tecnología de radio independiente.

#### Dispositivos contemplados

- Sensores.
- Actuadores.
- Iluminación.
- Persianas y cortinas.
- Bombas y válvulas.
- Medidores.
- Controladores.
- Gateways y concentradores.

#### Automatizaciones

El diseño visual de automatizaciones contempla una secuencia de:

**Disparador → Condiciones → Acciones → Temporizadores y excepciones**

La primera etapa del proyecto está orientada al diseño, documentación y simulación lógica. El control directo de dispositivos físicos dependerá de futuras integraciones y adaptadores compatibles.

Las automatizaciones no sustituyen las protecciones eléctricas ni los mecanismos de seguridad propios de cada equipo.

### 9. Documentación y exportación PDF

El alcance contempla la generación de informes PDF multipágina con presentación profesional.

Según los datos disponibles en el proyecto, el documento puede incluir:

- Portada e identificación del proyecto.
- Datos generales.
- Ambientes y planos.
- Puntos eléctricos.
- Circuitos y cargas.
- Cálculos y verificaciones.
- Composición del tablero.
- Diagrama unifilar.
- Conexiones y conductores.
- Protecciones.
- Listado de materiales.
- Dispositivos y automatizaciones domóticas.
- Advertencias, observaciones y datos pendientes.

Los informes deben distinguir los datos confirmados de los pendientes de verificación.

---

## 🎨 Experiencia de usuario

La interfaz busca combinar una estética moderna y tecnológica con una experiencia clara y accesible.

Características de diseño contempladas:

- Interfaz en español.
- Sistema métrico.
- Diseño adaptable a diferentes tamaños de pantalla.
- Tema claro.
- Tema oscuro.
- Tema automático según el sistema.
- Pantalla de inicio (splash screen).
- Navegación coherente.
- Panel principal con acceso a proyectos y módulos.
- Tarjetas visuales e iconografía consistente.
- Ayudas contextuales y explicaciones para principiantes.
- Estados de carga, confirmaciones y mensajes de error comprensibles.
- Modo de pantalla completa respetando las zonas seguras y gestos del sistema.

El objetivo es que una persona con conocimientos iniciales pueda reconocer los elementos y comprender el flujo de trabajo, sin reemplazar la formación ni el criterio profesional necesarios.

## 💾 Funcionamiento sin conexión y datos

El diseño del producto prioriza el funcionamiento local para crear, editar y consultar proyectos sin depender permanentemente de Internet.

El alcance de almacenamiento local contempla una base de datos SQLite o una implementación compatible ya definida por el proyecto.

Los datos que deben conservarse incluyen:

- Proyectos y ambientes.
- Puntos, cargas y circuitos.
- Tableros y dispositivos.
- Bornes y conexiones.
- Secciones de conductores.
- Posiciones personalizadas de puntos de conexión.
- Configuraciones de domótica.
- Automatizaciones.
- Resultados y observaciones de cálculos.
- Preferencias de usuario.

Las operaciones de guardado deben ser reales, verificables y resistentes al cierre inesperado de la aplicación. Las migraciones de la base de datos deben preservar los proyectos existentes.

## 🛠 Tecnologías

Tecnologías principales del proyecto:

| Tecnología | Uso |
|---|---|
| Kotlin | Lenguaje principal |
| Android | Plataforma |
| Jetpack Compose | Interfaz declarativa |
| Material 3 | Componentes y sistema visual |
| SQLite / solución local compatible | Persistencia de proyectos |
| Gradle | Configuración y compilación Android |

> Las librerías y versiones concretas deben consultarse en los archivos Gradle del repositorio. Esta documentación no fija versiones de dependencias que podrían cambiar durante el desarrollo.

## 🏗 Arquitectura y calidad

El proyecto busca mantener una separación clara entre interfaz, estado, lógica de negocio y persistencia.

Criterios técnicos:

- Operaciones de entrada/salida fuera del hilo principal.
- Corrutinas y Flows para trabajo asíncrono cuando corresponda.
- Estados de interfaz controlados y observables.
- Ciclo de vida Android respetado.
- Recomposiciones de Compose optimizadas.
- Componentes visuales reutilizables.
- Modelos de datos consistentes.
- Validación de entradas.
- Manejo explícito de errores.
- Persistencia comprobable.
- Pruebas de lógica y de integración.
- Optimización del editor gráfico y de sus eventos táctiles.

## 🚀 Instalación y ejecución

### Requisitos

- Android Studio compatible con la configuración del proyecto.
- JDK requerido por la versión de Gradle del repositorio.
- Android SDK indicado por el proyecto.
- Dispositivo Android o emulador compatible.

### Clonar el repositorio

```bash
git clone https://github.com/USUARIO/NOMBRE-DEL-REPOSITORIO.git
cd NOMBRE-DEL-REPOSITORIO
```

Abrir el proyecto desde Android Studio y esperar a que finalice la sincronización de Gradle.

### Compilar

En Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

En Linux o macOS:

```bash
./gradlew assembleDebug
```

El APK de depuración suele generarse dentro de:

```text
app/build/outputs/apk/debug/
```

La ruta exacta depende de la configuración del módulo y las variantes del proyecto.

> No publiques claves, contraseñas, archivos de firma privados ni secretos dentro del repositorio. Utiliza configuración local o variables seguras para los datos sensibles.

## 🔢 Versionado y registro de cambios

El proyecto utiliza versionado semántico:

`MAYOR.MENOR.PARCHE`

Además, cada compilación debe tener un `versionCode` único y creciente.

Reglas de mantenimiento:

- Incrementar `versionCode` en cada modificación, corrección u optimización que genere una nueva compilación distribuible.
- Actualizar `versionName` de acuerdo con el tipo de cambio.
- Registrar cada actualización en `CHANGELOG.md`.
- Obtener los datos de versión de la configuración real de Gradle.
- Mostrar versión y build reales en la pantalla **Acerca de**.
- No reiniciar ni reutilizar números de compilación.

Consulta [`CHANGELOG.md`](CHANGELOG.md) para ver el historial de versiones, siempre que esté incluido en el repositorio.

## 🔐 Seguridad y responsabilidad técnica

La aplicación es una herramienta de diseño y asistencia técnica. La información generada debe ser revisada por una persona competente antes de utilizarse para ejecutar una instalación real.

Los datos de catálogo, cálculos, protecciones, conductores y normativa deben contar con fuentes verificables. Cuando no haya información suficiente, la aplicación debe indicarlo en lugar de asumir valores.

La primera etapa de domótica se orienta al modelado y documentación. Una futura integración con dispositivos físicos deberá incorporar controles de seguridad, estados seguros, operación manual y manejo de fallas.

## 🗺 Hoja de ruta

La siguiente lista representa áreas de evolución del proyecto. No implica que todas estén terminadas en la versión actual.

- [ ] Completar y validar el editor gráfico de tableros.
- [ ] Incorporar catálogo visual ampliable.
- [ ] Incorporar vistas físicas y esquemáticas de componentes.
- [ ] Permitir ajustar de forma independiente los puntos de conexión.
- [ ] Incorporar selector de secciones y validaciones contextuales.
- [ ] Completar las verificaciones de cálculos eléctricos.
- [ ] Ampliar la documentación y exportación PDF.
- [ ] Completar el modelado de domótica y automatizaciones.
- [ ] Mejorar las pruebas automatizadas y de rendimiento.
- [ ] Evaluar futuras integraciones con equipos y protocolos compatibles.
- [ ] Incorporar mecanismos de respaldo y restauración de proyectos.

Actualiza las casillas a medida que cada función se implemente y se pruebe realmente.

## ℹ️ Acerca de la aplicación

**ElectroHome**

Herramienta Android para el diseño, organización y documentación de instalaciones eléctricas y proyectos de domótica.

**Desarrollador:** Matías Pacheco

**Desarrollo:** Proyecto creado por Matías Pacheco con asistencia de ChatGPT y Google AI Studio.

**Tecnologías:** Kotlin, Android y Jetpack Compose.

**Versión:** obtenida dinámicamente de la compilación instalada.

**Build:** obtenido dinámicamente de la compilación instalada.

## 🙌 Créditos

- **Desarrollador y responsable del proyecto:** Matías Pacheco.
- **Asistencia de IA:** ChatGPT y Google AI Studio.
- **Plataforma:** Android.
- **Tecnologías principales:** Kotlin y Jetpack Compose.

Las herramientas de inteligencia artificial se utilizan como apoyo al diseño, desarrollo, revisión y documentación. La responsabilidad sobre el código, las decisiones de implementación y la validación del producto corresponde al responsable del proyecto.

## 🤝 Contribuciones

Las sugerencias, reportes de errores y propuestas de mejora son bienvenidos.

Antes de enviar una contribución:

1. Describe claramente el problema o la mejora.
2. Indica los pasos para reproducir un error.
3. Incluye capturas o registros relevantes cuando sea posible.
4. Evita publicar datos personales, credenciales o información sensible.
5. Comprueba que los cambios no rompan proyectos guardados ni funciones existentes.

Para cambios importantes, abre primero una incidencia para conversar el enfoque.

## 📄 Licencia

La licencia del repositorio debe definirse antes de aceptar reutilización, modificación o redistribución del código.

Hasta que se agregue un archivo `LICENSE`, no debe asumirse que el proyecto es de código abierto ni que se permite su reutilización.

## ⚠️ Aviso importante

Esta aplicación es una herramienta de diseño y asistencia técnica. No reemplaza el estudio de las reglamentaciones vigentes, la evaluación de las condiciones reales de instalación ni la intervención de profesionales habilitados cuando corresponda.

Los cálculos y recomendaciones dependen de los datos ingresados, de los supuestos utilizados y de las condiciones particulares del proyecto.

**La documentación generada debe ser revisada antes de utilizarse en obra.**

> **Documento de diseño y asistencia técnica. Requiere revisión profesional. No constituye certificación de una instalación eléctrica ni declaración automática de conformidad normativa.**

---

<p align="center">
  Desarrollado con dedicación por <strong>Matías Pacheco</strong><br>
  <sub>Diseño eléctrico · Tableros · Domótica · Documentación técnica</sub>
</p>
