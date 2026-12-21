package com.example.melirutas.codigos

import com.example.melirutas.data.db.ResumenRutaEntity
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class ValidacionConteo {
    data class Ok(
        val paquetes: Int?,
        val paquetesEntregados: Int?,
        val paradas: Int?,
        val puntos: Int?
    ) : ValidacionConteo()

    data class Error(val mensaje: String) : ValidacionConteo()
}

data class ResumenRuta(
    val paquetes: Int?,
    val paquetesEntregados: Int?,
    val paradas: Int?,
    val puntos: Int?,
    val primera: Long?,
    val ultima: Long?,
    val duracionMillis: Long?,
    val paquetesPorHora: Double?,
    val tasaEntrega: Double?,
    val capturaZonasPath: String?,
    val zonas: List<String> = emptyList()
)

object RutaLogic {

    const val UNA_HORA_MILLIS = 60L * 60L * 1000L

    fun validarConteo(
        paquetesTexto: String,
        paquetesEntregadosTexto: String,
        paradasTexto: String,
        puntosTexto: String
    ): ValidacionConteo {
        val (paquetes, errorPaquetes) = enteroOpcional(paquetesTexto, "Paquetes")
        if (errorPaquetes != null) return ValidacionConteo.Error(errorPaquetes)

        val (entregados, errorEntregados) = enteroOpcional(paquetesEntregadosTexto, "Entregados")
        if (errorEntregados != null) return ValidacionConteo.Error(errorEntregados)

        val (paradas, errorParadas) = enteroOpcional(paradasTexto, "Paradas")
        if (errorParadas != null) return ValidacionConteo.Error(errorParadas)

        val (puntos, errorPuntos) = enteroOpcional(puntosTexto, "Puntos")
        if (errorPuntos != null) return ValidacionConteo.Error(errorPuntos)

        if (paquetes != null && entregados != null && entregados > paquetes) {
            return ValidacionConteo.Error("Entregados no puede ser mayor que paquetes.")
        }

        return ValidacionConteo.Ok(
            paquetes = paquetes,
            paquetesEntregados = entregados,
            paradas = paradas,
            puntos = puntos
        )
    }

    fun resumen(resumen: ResumenRutaEntity?): ResumenRuta {
        val paquetes = resumen?.paquetes
        val entregados = resumen?.paquetesEntregados
        val paradas = resumen?.paradas
        val puntos = resumen?.puntos
        val primera = resumen?.primerPedidoEn
        val ultima = resumen?.ultimoPedidoEn

        val duracion = if (primera != null && ultima != null && ultima >= primera) {
            ultima - primera
        } else {
            null
        }

        val basePorHora = entregados ?: paquetes
        val porHora = if (basePorHora == null || duracion == null) {
            null
        } else {
            val horas = duracion.toDouble() / UNA_HORA_MILLIS.toDouble()
            basePorHora / horas.coerceAtLeast(1.0)
        }

        val tasaEntrega = if (paquetes != null && paquetes > 0 && entregados != null) {
            entregados.toDouble() / paquetes.toDouble()
        } else {
            null
        }

        return ResumenRuta(
            paquetes = paquetes,
            paquetesEntregados = entregados,
            paradas = paradas,
            puntos = puntos,
            primera = primera,
            ultima = ultima,
            duracionMillis = duracion,
            paquetesPorHora = porHora,
            tasaEntrega = tasaEntrega,
            capturaZonasPath = resumen?.capturaZonasPath,
            zonas = parsearZonas(resumen?.zonas)
        )
    }

    fun fechaDia(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

    fun horaDe(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

    fun minutoDe(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.MINUTE)

    /** Combina una fecha "yyyy-MM-dd" con la hora y minuto indicados. */
    fun combinarFechaHora(fecha: String, hora: Int, minuto: Int): Long? {
        val dia = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fecha)
        }.getOrNull() ?: return null

        return Calendar.getInstance().apply {
            time = dia
            set(Calendar.HOUR_OF_DAY, hora)
            set(Calendar.MINUTE, minuto)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatearDia(fecha: String): String = runCatching {
        val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(fecha)
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(entrada!!)
    }.getOrDefault(fecha)

    fun formatearFechaHora(millis: Long): String =
        SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(millis))

    fun formatearHora(millis: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))

    fun formatearDuracion(millis: Long): String {
        val minutos = millis / (60L * 1000L)
        val horas = minutos / 60L
        val resto = minutos % 60L
        return if (horas > 0L) "${horas}h ${resto}m" else "${minutos}m"
    }

    fun parsearZonas(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val json = JSONArray(raw)
            (0 until json.length()).mapNotNull { i ->
                json.optString(i).trim().takeIf { it.isNotEmpty() }
            }
        }.getOrDefault(emptyList())
    }

    fun serializarZonas(zonas: List<String>): String? {
        val limpias = zonas.map { it.trim() }.filter { it.isNotEmpty() }
        if (limpias.isEmpty()) return null
        return JSONArray(limpias).toString()
    }

    private fun enteroOpcional(texto: String, nombre: String): Pair<Int?, String?> {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return null to null

        val valor = limpio.toIntOrNull() ?: return null to "$nombre debe ser un número entero."
        if (valor < 0) return null to "$nombre no puede ser negativo."

        return valor to null
    }
}
