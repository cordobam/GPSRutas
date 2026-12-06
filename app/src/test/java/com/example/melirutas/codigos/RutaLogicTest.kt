package com.example.melirutas.codigos

import com.example.melirutas.data.db.ResumenRutaEntity
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RutaLogicTest {

    private val hora = RutaLogic.UNA_HORA_MILLIS

    private fun resumen(
        paquetes: Int? = null,
        paquetesEntregados: Int? = null,
        paradas: Int? = null,
        puntos: Int? = null,
        primera: Long? = null,
        ultima: Long? = null,
        capturaZonasPath: String? = null
    ) = ResumenRutaEntity(
        fecha = "2026-11-18",
        paquetes = paquetes,
        paquetesEntregados = paquetesEntregados,
        paradas = paradas,
        puntos = puntos,
        primerPedidoEn = primera,
        ultimoPedidoEn = ultima,
        capturaZonasPath = capturaZonasPath
    )

    @Test
    fun validarConteo_vacio_acepta() {
        val resultado = RutaLogic.validarConteo("", "", "", "")

        assertTrue(resultado is ValidacionConteo.Ok)
        resultado as ValidacionConteo.Ok
        assertNull(resultado.paquetes)
        assertNull(resultado.paquetesEntregados)
        assertNull(resultado.paradas)
        assertNull(resultado.puntos)
    }

    @Test
    fun validarConteo_valores_ok() {
        val resultado = RutaLogic.validarConteo("12", "10", "5", "30")

        assertTrue(resultado is ValidacionConteo.Ok)
        resultado as ValidacionConteo.Ok
        assertEquals(12, resultado.paquetes)
        assertEquals(10, resultado.paquetesEntregados)
        assertEquals(5, resultado.paradas)
        assertEquals(30, resultado.puntos)
    }

    @Test
    fun validarConteo_paquetesNoNumerico_error() {
        val resultado = RutaLogic.validarConteo("abc", "10", "5", "30")

        assertTrue(resultado is ValidacionConteo.Error)
        assertTrue((resultado as ValidacionConteo.Error).mensaje.contains("Paquetes"))
    }

    @Test
    fun validarConteo_entregadosMayorQueTotal_error() {
        val resultado = RutaLogic.validarConteo("10", "11", "5", "30")

        assertTrue(resultado is ValidacionConteo.Error)
        assertTrue((resultado as ValidacionConteo.Error).mensaje.contains("Entregados"))
    }

    @Test
    fun validarConteo_paradasNegativas_error() {
        val resultado = RutaLogic.validarConteo("12", "10", "-1", "30")

        assertTrue(resultado is ValidacionConteo.Error)
        assertTrue((resultado as ValidacionConteo.Error).mensaje.contains("Paradas"))
    }

    @Test
    fun validarConteo_puntosNoNumerico_error() {
        val resultado = RutaLogic.validarConteo("12", "10", "5", "x")

        assertTrue(resultado is ValidacionConteo.Error)
        assertTrue((resultado as ValidacionConteo.Error).mensaje.contains("Puntos"))
    }

    @Test
    fun resumen_sinDatos() {
        val resultado = RutaLogic.resumen(null)

        assertNull(resultado.paquetes)
        assertNull(resultado.paquetesEntregados)
        assertNull(resultado.paradas)
        assertNull(resultado.puntos)
        assertNull(resultado.primera)
        assertNull(resultado.ultima)
        assertNull(resultado.duracionMillis)
        assertNull(resultado.paquetesPorHora)
        assertNull(resultado.tasaEntrega)
        assertNull(resultado.capturaZonasPath)
    }

    @Test
    fun resumen_soloPaquetes_sinPromedio() {
        val resultado = RutaLogic.resumen(resumen(paquetes = 10))

        assertEquals(10, resultado.paquetes)
        assertNull(resultado.paquetesPorHora)
    }

    @Test
    fun resumen_menosDeUnaHora_usaMinimoUnaHora() {
        val primera = 10 * hora
        val resultado = RutaLogic.resumen(
            resumen(
                paquetes = 30,
                primera = primera,
                ultima = primera + 30L * 60L * 1000L
            )
        )

        assertEquals(30L * 60L * 1000L, resultado.duracionMillis)
        assertEquals(30.0, resultado.paquetesPorHora!!, 0.001)
    }

    @Test
    fun resumen_masDeUnaHora() {
        val primera = 10 * hora
        val resultado = RutaLogic.resumen(
            resumen(
                paquetes = 100,
                primera = primera,
                ultima = primera + 2 * hora
            )
        )

        assertEquals(2 * hora, resultado.duracionMillis)
        assertEquals(50.0, resultado.paquetesPorHora!!, 0.001)
    }

    @Test
    fun resumen_conEntregados_calculaTasaYUsaEntregadosPorHora() {
        val primera = 10 * hora
        val resultado = RutaLogic.resumen(
            resumen(
                paquetes = 100,
                paquetesEntregados = 80,
                primera = primera,
                ultima = primera + 2 * hora,
                capturaZonasPath = "resumen_zonas/2026-11-18.jpg"
            )
        )

        assertEquals(80, resultado.paquetesEntregados)
        assertEquals(0.8, resultado.tasaEntrega!!, 0.001)
        assertEquals(40.0, resultado.paquetesPorHora!!, 0.001)
        assertEquals("resumen_zonas/2026-11-18.jpg", resultado.capturaZonasPath)
    }

    @Test
    fun resumen_ceroPaquetes() {
        val primera = 10 * hora
        val resultado = RutaLogic.resumen(
            resumen(
                paquetes = 0,
                primera = primera,
                ultima = primera + hora
            )
        )

        assertEquals(0.0, resultado.paquetesPorHora!!, 0.001)
    }

    @Test
    fun resumen_horariosInvertidos() {
        val resultado = RutaLogic.resumen(
            resumen(
                paquetes = 10,
                primera = 2 * hora,
                ultima = hora
            )
        )

        assertNull(resultado.duracionMillis)
        assertNull(resultado.paquetesPorHora)
    }

    @Test
    fun resumen_conservaParadasYPuntos() {
        val resultado = RutaLogic.resumen(
            resumen(
                paquetes = 10,
                paradas = 8,
                puntos = 25,
                primera = 10 * hora,
                ultima = 11 * hora
            )
        )

        assertEquals(8, resultado.paradas)
        assertEquals(25, resultado.puntos)
        assertEquals(10.0, resultado.paquetesPorHora!!, 0.001)
    }

    @Test
    fun combinarFechaHora_usaFechaYHora() {
        val millis = RutaLogic.combinarFechaHora("2026-11-18", 14, 35)!!

        val calendario = Calendar.getInstance().apply { timeInMillis = millis }
        assertEquals(2026, calendario.get(Calendar.YEAR))
        assertEquals(Calendar.NOVEMBER, calendario.get(Calendar.MONTH))
        assertEquals(18, calendario.get(Calendar.DAY_OF_MONTH))
        assertEquals(14, calendario.get(Calendar.HOUR_OF_DAY))
        assertEquals(35, calendario.get(Calendar.MINUTE))
        assertEquals(0, calendario.get(Calendar.SECOND))
        assertEquals(0, calendario.get(Calendar.MILLISECOND))
    }

    @Test
    fun combinarFechaHora_fechaInvalida_devuelveNull() {
        assertNull(RutaLogic.combinarFechaHora("abc", 10, 0))
    }

    @Test
    fun horaDeYMinutoDe_extraenValores() {
        val millis = RutaLogic.combinarFechaHora("2026-11-18", 9, 7)!!

        assertEquals(9, RutaLogic.horaDe(millis))
        assertEquals(7, RutaLogic.minutoDe(millis))
    }
}
