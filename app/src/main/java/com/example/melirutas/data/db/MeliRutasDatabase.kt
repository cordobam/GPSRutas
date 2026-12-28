package com.example.melirutas.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TripEntity::class,
        DeliveryCodeEntity::class,
        ResumenRutaEntity::class,
        FuelLoadEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class MeliRutasDatabase : RoomDatabase() {

    abstract fun tripDao(): TripDao

    abstract fun resumenRutaDao(): ResumenRutaDao

    abstract fun fuelLoadDao(): FuelLoadDao

    companion object {
        @Volatile
        private var instance: MeliRutasDatabase? = null

        /** Agrega el estado de pago sin perder los viajes ya guardados. */
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN pagadoEn INTEGER")
            }
        }

        /** Agrega el pago del viaje y el peaje sin perder los viajes ya guardados. */
        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN pagoViaje REAL")
                db.execSQL("ALTER TABLE trips ADD COLUMN peajeMonto REAL")
                db.execSQL("ALTER TABLE trips ADD COLUMN peajeDireccion TEXT")
            }
        }

        /** Agrega los códigos de entrega por día sin perder los viajes ya guardados. */
        private val MIGRACION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `delivery_codes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`fecha` TEXT NOT NULL, " +
                        "`codigo` INTEGER NOT NULL, " +
                        "`entregadoEn` INTEGER)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_delivery_codes_fecha_codigo` " +
                        "ON `delivery_codes` (`fecha`, `codigo`)"
                )
            }
        }

        /** Agrega el resumen de ruta por día sin tocar los datos existentes. */
        internal val MIGRACION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `resumen_ruta` (" +
                        "`fecha` TEXT NOT NULL, " +
                        "`paquetes` INTEGER, " +
                        "`paradas` INTEGER, " +
                        "`puntos` INTEGER, " +
                        "`primerPedidoEn` INTEGER, " +
                        "`ultimoPedidoEn` INTEGER, " +
                        "PRIMARY KEY(`fecha`))"
                )
            }
        }

        /** Agrega entregados y captura de zonas al resumen diario. */
        internal val MIGRACION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE resumen_ruta ADD COLUMN paquetesEntregados INTEGER")
                db.execSQL("ALTER TABLE resumen_ruta ADD COLUMN capturaZonasPath TEXT")
                db.execSQL(
                    "UPDATE resumen_ruta SET paquetesEntregados = paquetes " +
                        "WHERE paquetesEntregados IS NULL AND paquetes IS NOT NULL"
                )
            }
        }

        /** Marca cuándo se cobró a ML el viaje, independiente de la nafta saldada. */
        internal val MIGRACION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN cobroMlEn INTEGER")
            }
        }

        /** Agrega las zonas/barrios del día al resumen de ruta. */
        internal val MIGRACION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE resumen_ruta ADD COLUMN zonas TEXT")
            }
        }

        /** Agrega el historial de cargas de nafta. */
        internal val MIGRACION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `fuel_loads` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`fechaCarga` INTEGER NOT NULL, " +
                        "`monto` REAL NOT NULL, " +
                        "`precioPorLitro` REAL NOT NULL, " +
                        "`litros` REAL NOT NULL)"
                )
            }
        }

        fun getInstance(context: Context): MeliRutasDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MeliRutasDatabase::class.java,
                    "meli_rutas.db"
                )
                    .addMigrations(
                        MIGRACION_1_2,
                        MIGRACION_2_3,
                        MIGRACION_3_4,
                        MIGRACION_4_5,
                        MIGRACION_5_6,
                        MIGRACION_6_7,
                        MIGRACION_7_8,
                        MIGRACION_8_9
                    )
                    .build()
                    .also { instance = it }
            }
    }
}
