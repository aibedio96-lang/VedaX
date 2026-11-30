package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        IdentityPersonaEntity::class,
        PersonaFieldEntity::class,
        ShareAuditEntity::class,
        GhostTokenEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VedaXDatabase : RoomDatabase() {
    abstract fun vedaXDao(): VedaXDao

    companion object {
        @Volatile
        private var INSTANCE: VedaXDatabase? = null

        fun getInstance(context: Context): VedaXDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VedaXDatabase::class.java,
                    "vedax_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
