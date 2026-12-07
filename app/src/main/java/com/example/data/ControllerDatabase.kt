package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ControllerDao {
    @Query("SELECT * FROM controller_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<ControllerProfileEntity>>

    @Query("SELECT * FROM controller_profiles ORDER BY id ASC")
    suspend fun getProfilesOnce(): List<ControllerProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ControllerProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: ControllerProfileEntity)

    @Query("UPDATE controller_profiles SET isActive = (id = :activeId)")
    suspend fun setActiveProfileId(activeId: Int)

    @Query("DELETE FROM controller_profiles WHERE id != :keepId")
    suspend fun deleteOtherProfiles(keepId: Int)

    @Query("SELECT * FROM control_widgets WHERE profileId = :profileId ORDER BY id ASC")
    fun observeWidgetsForProfile(profileId: Int): Flow<List<ControlWidgetEntity>>

    @Query("SELECT * FROM control_widgets WHERE profileId = :profileId ORDER BY id ASC")
    suspend fun getWidgetsForProfileOnce(profileId: Int): List<ControlWidgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWidget(widget: ControlWidgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWidgets(widgets: List<ControlWidgetEntity>)

    @Update
    suspend fun updateWidget(widget: ControlWidgetEntity)

    @Query("DELETE FROM control_widgets WHERE id = :widgetId")
    suspend fun deleteWidgetById(widgetId: Int)

    @Query("DELETE FROM control_widgets WHERE profileId = :profileId")
    suspend fun deleteWidgetsForProfile(profileId: Int)

    @Query("SELECT * FROM paired_pc_hosts ORDER BY isPreferred DESC, lastConnectedTimestamp DESC")
    fun observePairedHosts(): Flow<List<PairedPcHostEntity>>

    @Query("SELECT * FROM paired_pc_hosts")
    suspend fun getPairedHostsOnce(): List<PairedPcHostEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPairedHost(host: PairedPcHostEntity)

    @Query("DELETE FROM paired_pc_hosts WHERE id = :id")
    suspend fun deletePairedHost(id: Int)
}

@Database(
    entities = [
        ControllerProfileEntity::class,
        ControlWidgetEntity::class,
        PairedPcHostEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class ControllerDatabase : RoomDatabase() {
    abstract fun controllerDao(): ControllerDao

    companion object {
        @Volatile
        private var INSTANCE: ControllerDatabase? = null

        fun getInstance(context: Context): ControllerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ControllerDatabase::class.java,
                    "tactilepad_controller.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
