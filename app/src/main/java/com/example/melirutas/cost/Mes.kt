package com.example.melirutas.cost

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Meses calendario, para filtrar estadísticas del perfil.
 * Usa Calendar y no java.time porque minSdk 24 no trae java.time sin desugar.
 */
object Mes {

    /** Primer día 00:00 (hora local) del mes que contiene a `millis`. */
    fun inicioDe(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    /** Suma (o resta, con número negativo) meses corridos. */
    fun sumarMeses(inicioMes: Long, delta: Int): Long = Calendar.getInstance().apply {
        timeInMillis = inicioMes
        add(Calendar.MONTH, delta)
    }.timeInMillis

    /** true si `fecha` cae dentro del mes que arranca en `inicioMes`. */
    fun contiene(inicioMes: Long, fecha: Long): Boolean =
        fecha >= inicioMes && fecha < sumarMeses(inicioMes, 1)

    /** true si la fecha `yyyy-MM-dd` pertenece al mes que arranca en `inicioMes`. */
    fun pertenece(fechaYyyyMmDd: String, inicioMes: Long): Boolean = runCatching {
        val partes = fechaYyyyMmDd.split("-")
        if (partes.size != 3) return false
        val anio = partes[0].toInt()
        val mes = partes[1].toInt()
        val cal = Calendar.getInstance().apply { timeInMillis = inicioMes }
        anio == cal.get(Calendar.YEAR) && mes == cal.get(Calendar.MONTH) + 1
    }.getOrDefault(false)

    /** Etiqueta legible, ej. "abril 2026" según locale. */
    fun etiqueta(inicioMes: Long): String {
        val raw = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(java.util.Date(inicioMes))
        return raw.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }

    fun esActual(inicioMes: Long): Boolean = inicioDe(System.currentTimeMillis()) == inicioMes
}
