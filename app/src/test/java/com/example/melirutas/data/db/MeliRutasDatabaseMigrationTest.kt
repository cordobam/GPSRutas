package com.example.melirutas.data.db

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy

class MeliRutasDatabaseMigrationTest {

    @Test
    fun migracion_4_5_creaResumenRutaSinSentenciasDestructivas() {
        val captura = CapturaSql()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            captura
        ) as SupportSQLiteDatabase

        val migracion = MeliRutasDatabase.MIGRACION_4_5

        assertEquals(4, migracion.startVersion)
        assertEquals(5, migracion.endVersion)

        migracion.migrate(db)

        assertEquals(1, captura.sentencias.size)
        val sql = captura.sentencias.single()
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `resumen_ruta`"))
        assertTrue(sql.contains("`fecha` TEXT NOT NULL"))
        assertTrue(sql.contains("`paquetes` INTEGER"))
        assertTrue(sql.contains("`paradas` INTEGER"))
        assertTrue(sql.contains("`puntos` INTEGER"))
        assertTrue(sql.contains("`primerPedidoEn` INTEGER"))
        assertTrue(sql.contains("`ultimoPedidoEn` INTEGER"))
        assertTrue(sql.contains("PRIMARY KEY(`fecha`)"))
        assertFalse(sql.contains("DROP", ignoreCase = true))
        assertFalse(sql.contains("DELETE", ignoreCase = true))
        assertFalse(sql.contains("ALTER", ignoreCase = true))
        assertFalse(sql.contains("delivery_codes", ignoreCase = true))
        assertFalse(sql.contains("trips", ignoreCase = true))
    }

    @Test
    fun migracion_5_6_agregaEntregadosYCapturaConBackfill() {
        val captura = CapturaSql()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            captura
        ) as SupportSQLiteDatabase

        val migracion = MeliRutasDatabase.MIGRACION_5_6

        assertEquals(5, migracion.startVersion)
        assertEquals(6, migracion.endVersion)

        migracion.migrate(db)

        assertEquals(3, captura.sentencias.size)
        assertTrue(captura.sentencias[0].contains("ALTER TABLE resumen_ruta ADD COLUMN paquetesEntregados INTEGER"))
        assertTrue(captura.sentencias[1].contains("ALTER TABLE resumen_ruta ADD COLUMN capturaZonasPath TEXT"))
        assertTrue(captura.sentencias[2].contains("UPDATE resumen_ruta SET paquetesEntregados = paquetes"))
        assertTrue(captura.sentencias.none { it.contains("DROP", ignoreCase = true) })
        assertTrue(captura.sentencias.none { it.contains("DELETE FROM", ignoreCase = true) })
    }

    @Test
    fun migracion_6_7_agregaCobroMlSinTocarDatos() {
        val captura = CapturaSql()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            captura
        ) as SupportSQLiteDatabase

        val migracion = MeliRutasDatabase.MIGRACION_6_7

        assertEquals(6, migracion.startVersion)
        assertEquals(7, migracion.endVersion)

        migracion.migrate(db)

        assertEquals(1, captura.sentencias.size)
        val sql = captura.sentencias.single()
        assertTrue(sql.contains("ALTER TABLE trips ADD COLUMN cobroMlEn INTEGER"))
        assertFalse(sql.contains("DROP", ignoreCase = true))
        assertFalse(sql.contains("DELETE", ignoreCase = true))
        assertFalse(sql.contains("resumen_ruta", ignoreCase = true))
        assertFalse(sql.contains("delivery_codes", ignoreCase = true))
    }

    @Test
    fun migracion_7_8_agregaZonasSinTocarDatos() {
        val captura = CapturaSql()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            captura
        ) as SupportSQLiteDatabase

        val migracion = MeliRutasDatabase.MIGRACION_7_8

        assertEquals(7, migracion.startVersion)
        assertEquals(8, migracion.endVersion)

        migracion.migrate(db)

        assertEquals(1, captura.sentencias.size)
        val sql = captura.sentencias.single()
        assertTrue(sql.contains("ALTER TABLE resumen_ruta ADD COLUMN zonas TEXT"))
        assertFalse(sql.contains("DROP", ignoreCase = true))
        assertFalse(sql.contains("DELETE", ignoreCase = true))
        assertFalse(sql.contains("trips", ignoreCase = true))
        assertFalse(sql.contains("delivery_codes", ignoreCase = true))
    }

    @Test
    fun migracion_8_9_creaFuelLoadsSinBorrarDatos() {
        val captura = CapturaSql()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
            captura
        ) as SupportSQLiteDatabase

        val migracion = MeliRutasDatabase.MIGRACION_8_9

        assertEquals(8, migracion.startVersion)
        assertEquals(9, migracion.endVersion)

        migracion.migrate(db)

        assertEquals(1, captura.sentencias.size)
        val sql = captura.sentencias.single()
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS `fuel_loads`"))
        assertTrue(sql.contains("`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"))
        assertTrue(sql.contains("`fechaCarga` INTEGER NOT NULL"))
        assertTrue(sql.contains("`monto` REAL NOT NULL"))
        assertTrue(sql.contains("`precioPorLitro` REAL NOT NULL"))
        assertTrue(sql.contains("`litros` REAL NOT NULL"))
        assertFalse(sql.contains("DROP", ignoreCase = true))
        assertFalse(sql.contains("DELETE", ignoreCase = true))
        assertFalse(sql.contains("ALTER", ignoreCase = true))
        assertFalse(sql.contains("trips", ignoreCase = true))
        assertFalse(sql.contains("resumen_ruta", ignoreCase = true))
    }

    private class CapturaSql : InvocationHandler {
        val sentencias = mutableListOf<String>()

        override fun invoke(proxy: Any, method: Method, args: Array<Any?>?): Any? {
            if (method.name == "execSQL" && args?.get(0) is String) {
                sentencias += args[0] as String
            }
            return null
        }
    }
}
