package com.ghost.appventaskotlin.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ghost.appventaskotlin.data.local.daos.ItemVentaDao
import com.ghost.appventaskotlin.data.local.daos.ProductoDao
import com.ghost.appventaskotlin.data.local.daos.VentaDao
import com.ghost.appventaskotlin.data.local.entities.ItemVenta
import com.ghost.appventaskotlin.data.local.entities.Producto
import com.ghost.appventaskotlin.data.local.entities.Venta

@Database(
    entities = [Producto::class, Venta::class, ItemVenta::class],
    version = 4,  // 🆕 CAMBIA de 3 a 4 (incrementa por los nuevos campos)
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productoDao(): ProductoDao
    abstract fun ventaDao(): VentaDao
    abstract fun itemVentaDao(): ItemVentaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // 🆕 MIGRACIÓN DE VERSIÓN 3 A 4
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Agregar las nuevas columnas de ubicación
                database.execSQL("ALTER TABLE ventas ADD COLUMN latitud REAL")
                database.execSQL("ALTER TABLE ventas ADD COLUMN longitud REAL")
                database.execSQL("ALTER TABLE ventas ADD COLUMN precision_ubicacion REAL")
                database.execSQL("ALTER TABLE ventas ADD COLUMN direccion TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_ventas_database"
                )
                    .addMigrations(MIGRATION_3_4)  // 🆕 AGREGAR LA MIGRACIÓN
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}