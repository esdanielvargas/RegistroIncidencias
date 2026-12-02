package sv.edu.utec.etps1.registroincidencias

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Incidencia")
data class Incidencia(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val asignatura: String,
    val actividad: String,
    val calificacion: String,
    val categoria: String
)