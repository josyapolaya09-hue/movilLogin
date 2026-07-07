package com.example.movillogin.data.local

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.movillogin.data.local.dao.UsuarioDao
import com.example.movillogin.data.local.dao.AsistenciaDao
import com.example.movillogin.data.local.dao.JustificacionDao
import com.example.movillogin.data.local.dao.FeriadoDao
import com.example.movillogin.data.local.entity.UsuarioEntity
import com.example.movillogin.data.local.entity.AsistenciaEntity
import com.example.movillogin.data.local.entity.JustificacionEntity
import com.example.movillogin.data.local.entity.FeriadoEntity
import java.util.concurrent.Executors

@Database(
    entities = [
        UsuarioEntity::class, 
        AsistenciaEntity::class, 
        JustificacionEntity::class, 
        FeriadoEntity::class
    ], 
    version = 16, 
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun usuarioDao(): UsuarioDao
    abstract fun asistenciaDao(): AsistenciaDao
    abstract fun justificacionDao(): JustificacionDao
    abstract fun feriadoDao(): FeriadoDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "movil_login_db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(AppDatabaseCallback())
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            insertarAdmin(db)
        }

        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
            super.onDestructiveMigration(db)
            insertarAdmin(db)
        }

        private fun insertarAdmin(db: SupportSQLiteDatabase) {
            Executors.newSingleThreadExecutor().execute {
                try {
                    db.execSQL(
                        """
                        INSERT INTO usuarios (nombreCompleto, dni, cargo, telefono, correo, fechaIngreso, turno, horaEntradaAsignada, horaSalidaAsignada, diasTrabajados, estado, usuario, contrasena, creadoEn, actualizadoEn) 
                        VALUES ('Administrador', '00000000', 'Admin', '999999999', 'admin@rins.com', '01/01/2024', 'Mañana', '08:00', '17:00', '1,2,3,4,5', 'Activo', 'admin', 'admin123', '15/05/2024', '15/05/2024')
                        """.trimIndent()
                    )
                    Log.d("AppDatabase", "Usuario admin insertado correctamente")
                } catch (e: Exception) {
                    Log.e("AppDatabase", "Error al insertar admin: ${e.message}")
                }
            }
        }
    }
}
