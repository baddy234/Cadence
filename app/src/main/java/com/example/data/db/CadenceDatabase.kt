package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.MediaType
import com.example.data.model.TextTrackFormat
import com.example.data.model.TextTrackType

class CadenceTypeConverters {
    @TypeConverter fun fromMediaType(value: MediaType): String = value.name
    @TypeConverter fun toMediaType(value: String): MediaType = MediaType.valueOf(value)

    @TypeConverter fun fromTextTrackType(value: TextTrackType): String = value.name
    @TypeConverter fun toTextTrackType(value: String): TextTrackType = TextTrackType.valueOf(value)

    @TypeConverter fun fromTextTrackFormat(value: TextTrackFormat): String = value.name
    @TypeConverter fun toTextTrackFormat(value: String): TextTrackFormat = TextTrackFormat.valueOf(value)
}

@Database(
    entities = [
        MediaItemEntity::class,
        TextTrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        QueueEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(CadenceTypeConverters::class)
abstract class CadenceDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun textTrackDao(): TextTrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun queueDao(): QueueDao

    companion object {
        @Volatile
        private var INSTANCE: CadenceDatabase? = null

        fun getInstance(context: Context): CadenceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CadenceDatabase::class.java,
                    "cadence_media.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
