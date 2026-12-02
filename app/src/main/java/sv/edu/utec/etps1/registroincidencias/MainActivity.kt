package sv.edu.utec.etps1.registroincidencias

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import sv.edu.utec.etps1.registroincidencias.ui.theme.RegistroIncidenciasTheme
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

class IncidenciaViewModel(
    private val dao: IncidenciaDao
) : ViewModel() {
    var asignatura by mutableStateOf("")
        private set

    var actividad by mutableStateOf("")
        private set

    val incidencias: StateFlow<List<Incidencia>> = dao.listar()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun actualizarAsignatura(valor: String) {
        asignatura = valor
    }

    fun actualizarActividad(valor: String) {
        actividad = valor
    }

    fun limpiarCampos() {
        asignatura = ""
        actividad = ""
    }

    fun guardarIncidencia(
        calificacion: String,
        categoria: String,
        onExito: () -> Unit = {}
    ) {
        val estadoCalificacion = calificacion.ifBlank { "-" }
        val nuevaIncidencia = Incidencia(
            asignatura = asignatura.trim(),
            actividad = actividad.trim(),
            calificacion = estadoCalificacion,
            categoria = categoria
        )

        viewModelScope.launch {
            dao.insertar(nuevaIncidencia)
            limpiarCampos()
            onExito()
        }
    }
}

class MainActivity : ComponentActivity() {
    private val tag = "TPIS1_LIFECYCLE"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(tag, "onCreate")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            RegistroIncidenciasTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    RegistroIncidenciasApp()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(tag, "onStart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(tag, "onResume")
    }

    override fun onPause() {
        Log.d(tag, "onPause")
        super.onPause()
    }

    override fun onStop() {
        Log.d(tag, "onStop")
        super.onStop()
    }

    override fun onDestroy() {
        Log.d(tag, "onDestroy")
        super.onDestroy()
    }
}

@Composable
fun RegistroIncidenciasApp() {
    val context = LocalContext.current
    val db = remember(context) { AppDatabase.getInstance(context.applicationContext) }
    val vm: IncidenciaViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return IncidenciaViewModel(db.incidenciaDao()) as T
            }
        }
    )

    var calificacion by remember { mutableStateOf("") }
    var mensajeError by remember { mutableStateOf("") }
    var categoriaSeleccionada by remember { mutableStateOf("Actividad") }
    val categorias = listOf("Actividad", "Parcial")

    val historial by vm.incidencias.collectAsState()
    val focusAsignatura = remember { FocusRequester() }

    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    var mostrarErrorSensor by remember { mutableStateOf(false) }
    var sensorDisponible by remember { mutableStateOf(false) }
    var estadoInterpretado by remember { mutableStateOf("Esperando lecturas...") }
    var lecturasSensor by remember { mutableStateOf("X: 0.00 | Y: 0.00 | Z: 0.00") }

    LaunchedEffect(mostrarErrorSensor) {
        if (mostrarErrorSensor) {
            mensajeError = "Sensor de movimiento no disponible en este dispositivo."
            delay(3000.milliseconds)
            mensajeError = ""
            mostrarErrorSensor = false
        }
    }

    DisposableEffect(accelerometer) {
        if (accelerometer == null) {
            sensorDisponible = false
            mostrarErrorSensor = true
            estadoInterpretado = "Sensor no disponible o limitado"
            onDispose { }
        } else {
            sensorDisponible = true
            val listener = object : SensorEventListener {
                @SuppressLint("DefaultLocale")
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]

                    lecturasSensor = String.format("X: %.2f | Y: %.2f | Z: %.2f", x, y, z)

                    val gX = x / SensorManager.GRAVITY_EARTH
                    val gY = y / SensorManager.GRAVITY_EARTH
                    val gZ = z / SensorManager.GRAVITY_EARTH
                    val gForce = sqrt((gX * gX + gY * gY + gZ * gZ).toDouble())

                    if (gForce > 2.2) {
                        estadoInterpretado = "Movimiento o agitación detectada"
                        vm.limpiarCampos()
                        calificacion = ""
                        mensajeError = ""
                    } else {
                        estadoInterpretado = "Dispositivo estable / sin agitación"
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = "Registro Académico",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Lleva el control de tus evaluaciones. Agrega la materia, la actividad y la calificación obtenida.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium.merge(
                TextStyle(lineBreak = LineBreak.Paragraph.copy(strategy = LineBreak.Strategy.Balanced))
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = vm.asignatura,
            onValueChange = vm::actualizarAsignatura,
            label = { Text("Asignatura") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusAsignatura)
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedTextField(
            value = vm.actividad,
            onValueChange = vm::actualizarActividad,
            label = { Text("Título de la actividad") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedTextField(
            value = calificacion,
            onValueChange = { calificacion = it },
            label = { Text("Calificación (0 a 10)") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Tipo de evaluación:",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Start,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categorias.forEach { cat ->
                val isSelected = categoriaSeleccionada == cat
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) Color(0xFFE0E0E0) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color.Transparent else Color.LightGray,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { categoriaSeleccionada = cat }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat,
                        color = if (isSelected) Color.DarkGray else Color.Gray,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (mensajeError.isNotEmpty()) {
            Text(text = mensajeError, color = Color.Red, style = MaterialTheme.typography.bodySmall)
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = {
                if (vm.asignatura.isBlank() || vm.actividad.isBlank()) {
                    mensajeError = "La asignatura y la actividad son obligatorias."
                } else {
                    mensajeError = ""
                    vm.guardarIncidencia(
                        calificacion = calificacion,
                        categoria = categoriaSeleccionada
                    ) {
                        calificacion = ""
                        focusAsignatura.requestFocus()
                    }
                }
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A0A0A))
        ) {
            Text(text = "Guardar actividad")
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(thickness = 1.dp, color = Color.LightGray)
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Historial de registros",
            modifier = Modifier.fillMaxWidth(),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            textAlign = TextAlign.Start
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (historial.isEmpty()) {
            Text(text = "Aún no hay actividades registradas.", color = Color.Gray)
        } else {
            historial.forEach { registro ->
                val esPendiente = registro.calificacion == "-"

                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFECECEC))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = registro.actividad,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color(0xFF1C2833)
                            )
                            Text(
                                text = "${registro.asignatura} - ${registro.categoria}",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    color = obtenerColorCalificacion(registro.calificacion),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = registro.calificacion,
                                color = if (esPendiente) Color.White else Color(0xFF1C2833),
                                fontWeight = FontWeight.Bold,
                                fontSize = if (esPendiente) 24.sp else 16.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        HorizontalDivider(thickness = 1.dp, color = Color.LightGray)
        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F4F8)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Diagnóstico del dispositivo",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF1A237E)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (sensorDisponible) "Sensor: Acelerómetro (Disponible)" else "Sensor: No disponible / Emulador limitado",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (sensorDisponible) Color(0xFF2E7D32) else Color(0xFFC62828)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Lectura del sensor:",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
                Text(
                    text = lecturasSensor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.DarkGray
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = estadoInterpretado,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1565C0)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

fun obtenerColorCalificacion(calificacionTexto: String): Color {
    if (calificacionTexto == "-") return Color(0xFF9E9E9E)
    val calificacion = calificacionTexto.toFloatOrNull() ?: 0f
    return when {
        calificacion <= 5.9f -> Color(0xFFF44336)
        calificacion <= 6.9f -> Color(0xFFFF9800)
        calificacion <= 7.9f -> Color(0xFFFFEB3B)
        calificacion <= 8.9f -> Color(0xFFCDDC39)
        else -> Color(0xFF4CAF50)
    }
}

@Preview(showBackground = true)
@Composable
fun RegistroIncidenciasPreview() {
    RegistroIncidenciasTheme {
        Surface(color = Color.White) {
            Text(text = "Vista previa de RegistroIncidencias")
        }
    }
}