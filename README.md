# Registro Académico (RegistroIncidencias)
Aplicación Android orientada al registro, reporte y seguimiento de problemas relacionados con equipos, infraestructura o servicios.

## Tecnologías empleadas
* Android Studio
* Kotlin
* Jetpack Compose
* Control de versiones con Git y GitHub

## Estado del proyecto
**Características funcionales:**
* Interfaz inicial interactiva con campos de entrada (`OutlinedTextField`) equipados con **teclados contextuales** para capturar la asignatura, el título de la actividad y la calificación.
* **Selección de categorías táctil** mediante chips interactivos (`Modifier.clickable`) para clasificar entre "Actividad" y "Parcial".
* Implementación de estado reactivo utilizando `remember`, `mutableStateOf` y `mutableStateListOf` para almacenar el historial de registros.
* **Interfaz semántica dinámica** que genera tarjetas con círculos de colores vivos basados en la calificación obtenida, o identificadores grises para actividades pendientes ("-").
* Validación de datos obligatorios, limpieza automática del formulario y redirección de enfoque tras cada guardado exitoso.
* **Integración de hardware:** Uso del sensor acelerómetro (mediante `SensorManager` y un efecto controlado `DisposableEffect`) para limpiar el formulario al detectar una sacudida, incluyendo manejo de excepciones mediante mensajes temporales si el sensor no está disponible.

**Pendiente de implementación:**
* Persistencia de los datos capturados (conexión a base de datos local o API remota).
* Sincronización remota o API externa, y mejoras opcionales (edición, eliminación o detalle por ID).

## Registro de avances
* **Semana 01:** Creación del proyecto base en Android Studio con plantilla Empty Activity para Jetpack Compose, configuración inicial del entorno, SDK y primera ejecución exitosa de la aplicación en el emulador.
* **Semana 02:** Diseño y estructuración de la interfaz móvil inicial mediante la incorporación de componentes básicos de Jetpack Compose (`Column`, `Text`, `OutlinedTextField`, `Button` y `Card`) aplicando un orden visual vertical y espaciado con `Modifier`.
* **Semana 05:** Configuración formal del control de versiones mediante Git y GitHub, establecimiento de la estructura base del repositorio remoto y documentación inicial del proyecto a través del archivo `README`.
* **Semana 06:** Se transformó la interfaz estática en una pantalla con interacción. Ahora los campos capturan texto en tiempo real y la interfaz responde mostrando un mensaje de confirmación temporal usando la memoria del estado de la aplicación (`remember` y `mutableStateOf`).
* **Semana 07:** Se implementó un historial de registros en pantalla mediante una lista reactiva (`mutableStateListOf`), validación de entrada de datos obligatorios y limpieza automática de los campos de texto del formulario tras cada guardado exitoso.
* **Semana 10:** Se configuró el teclado contextual en los campos de entrada mediante `KeyboardOptions`, implementando `KeyboardType.Text`, `KeyboardType.Number` y `KeyboardCapitalization.Sentences` para adaptar el formato de escritura, junto con `ImeAction.Next` e `ImeAction.Done` para optimizar la navegación del cursor. Adicionalmente, se integró una interacción táctil de alto nivel utilizando `Modifier.clickable` para la selección dinámica de la categoría de la evaluación.
* **Semana 11:** Integración inicial de hardware utilizando `SensorManager` para leer los eventos del acelerómetro. Se implementó un flujo que limpia el formulario de captura al agitar el dispositivo, asegurando el manejo seguro del ciclo de vida del sensor con `DisposableEffect` y mostrando retroalimentación en pantalla si el hardware no está disponible.
* **Semana 12:** Incorporación de la sección "Diagnóstico del dispositivo". Se añadió lectura en tiempo real del acelerómetro ($X, Y, Z$), verificación de disponibilidad de hardware, interpretación comprensible del estado del sensor para el usuario ("Estable" vs "Movimiento detectado") y gestión controlada del ciclo de vida del recurso mediante `DisposableEffect`.
* **Semana 14:** Instrumentación de la clase `MainActivity` implementando los callbacks principales del ciclo de vida (`onCreate`, `onStart`, `onResume`, `onPause`, `onStop`, `onDestroy`) para registrar y documentar mediante Logcat los cambios de estado ante las acciones del usuario y del sistema.
* **Semana 15:** Implementación de `rememberSaveable` en las variables de estado de la interfaz para garantizar la conservación y restauración automática de los datos (como los campos de texto y entradas transitorias) frente a cambios de configuración y recreaciones de la Activity (por ejemplo, al rotar la pantalla del dispositivo).
* **Semana 16:** Implementación de `ViewModel` para separar el estado de la interfaz gráfica. Se trasladaron variables del formulario y eventos hacia el `ViewModel`, preservando los datos ante rotaciones de pantalla y mejorando la arquitectura mediante el flujo de datos unidireccional.
* **Semana 18:** Implementación de persistencia local mediante Room (SQLite) con `Incidencia` (`@Entity`), `IncidenciaDao` (`@Dao`) y `AppDatabase` (`@Database`), conectada a `IncidenciaViewModel` y la interfaz en Jetpack Compose con `Flow` y corrutinas para conservar registros al cerrar y reabrir la aplicación.

## Instrucciones de ejecución
1. Clona este repositorio en tu entorno local.
2. Abre Android Studio y selecciona la opción "Open" para cargar el directorio del proyecto.
3. Espera a que la sincronización de Gradle finalice por completo antes de ejecutar la aplicación en el emulador o dispositivo físico.

_**Autor:** Daniel Marcelo López Vargas_