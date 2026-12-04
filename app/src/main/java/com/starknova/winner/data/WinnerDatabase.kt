package com.starknova.winner.data
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Team::class], version = 1, exportSchema = false)
abstract class WinnerDatabase : RoomDatabase() {
    abstract fun teamDao(): TeamDao
    companion object {
        @Volatile private var INSTANCE: WinnerDatabase? = null
        fun getInstance(context: Context): WinnerDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WinnerDatabase::class.java,
                    "winner_database"
                ).build().also { INSTANCE = it }
            }
    }
}
