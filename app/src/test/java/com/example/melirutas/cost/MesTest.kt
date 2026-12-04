package com.example.melirutas.cost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MesTest {

    private fun millis(anio: Int, mes: Int, dia: Int, hora: Int = 12): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, anio)
            set(Calendar.MONTH, mes - 1)
            set(Calendar.DAY_OF_MONTH, dia)
            set(Calendar.HOUR_OF_DAY, hora)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun inicioDe_retornaPrimerDia() {
        val inicio = Mes.inicioDe(millis(2026, 4, 15, 18))
        val cal = Calendar.getInstance().apply { timeInMillis = inicio }
        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.APRIL, cal.get(Calendar.MONTH))
        assertEquals(1, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun sumarMeses_cambiaAnio() {
        val inicio = Mes.inicioDe(millis(2026, 12, 10))
        val siguiente = Mes.sumarMeses(inicio, 1)
        val cal = Calendar.getInstance().apply { timeInMillis = siguiente }
        assertEquals(2027, cal.get(Calendar.YEAR))
        assertEquals(Calendar.JANUARY, cal.get(Calendar.MONTH))
    }

    @Test
    fun contiene_incluyeLimitesDelMes() {
        val inicio = Mes.inicioDe(millis(2026, 4, 10))
        assertTrue(Mes.contiene(inicio, millis(2026, 4, 1, 0)))
        assertTrue(Mes.contiene(inicio, millis(2026, 4, 30, 23)))
        assertFalse(Mes.contiene(inicio, millis(2026, 5, 1, 0)))
        assertFalse(Mes.contiene(inicio, millis(2026, 3, 31, 23)))
    }

    @Test
    fun pertenece_comparaYyyyMmDd() {
        val inicio = Mes.inicioDe(millis(2026, 4, 10))
        assertTrue(Mes.pertenece("2026-04-01", inicio))
        assertTrue(Mes.pertenece("2026-04-30", inicio))
        assertFalse(Mes.pertenece("2026-05-01", inicio))
        assertFalse(Mes.pertenece("2025-04-15", inicio))
    }
}
