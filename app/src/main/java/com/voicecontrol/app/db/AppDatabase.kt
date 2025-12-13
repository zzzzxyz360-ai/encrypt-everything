package com.voicecontrol.app.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Delete
import androidx.room.Query

@Entity(tableName = "voice_macros")
data class VoiceMacro(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val voiceCommand: String,
    val actionType: String,
    val targetApp: String,
    val targetContact: String = "",
    val messageText: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "action_history")
data class ActionHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val voiceCommand: String,
    val actionType: String,
    val status: String,
    val timestamp: Long = System.currentTimeMillis(),
    val details: String = ""
)

@Dao
interface VoiceMacroDao {
    @Insert
    suspend fun insertMacro(macro: VoiceMacro)

    @Delete
    suspend fun deleteMacro(macro: VoiceMacro)

    @Query("SELECT * FROM voice_macros WHERE isEnabled = 1 ORDER BY voiceCommand ASC")
    suspend fun getAllEnabledMacros(): List<VoiceMacro>

    @Query("SELECT * FROM voice_macros WHERE voiceCommand LIKE :command LIMIT 1")
    suspend fun getMacroByCommand(command: String): VoiceMacro?

    @Query("UPDATE voice_macros SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun updateMacroStatus(id: Int, isEnabled: Boolean)
}

@Dao
interface ActionHistoryDao {
    @Insert
    suspend fun insertAction(action: ActionHistory)

    @Query("SELECT * FROM action_history ORDER BY timestamp DESC LIMIT 50")
    suspend fun getRecentActions(): List<ActionHistory>

    @Query("DELETE FROM action_history WHERE timestamp < :olderThanTimestamp")
    suspend fun deleteOldActions(olderThanTimestamp: Long)
}

@Database(
    entities = [VoiceMacro::class, ActionHistory::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun voiceMacroDao(): VoiceMacroDao
    abstract fun actionHistoryDao(): ActionHistoryDao

    companion object {
        const val DATABASE_NAME = "voice_control_db"
    }
}
