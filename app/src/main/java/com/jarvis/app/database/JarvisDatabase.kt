package com.jarvis.app.database

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Jarvis Database - Room database for app data
 */
@Database(
    entities = [
        UserPreferences::class,
        CommandHistory::class,
        ServiceHealth::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class JarvisDatabase : RoomDatabase() {
    
    abstract fun userPreferencesDao(): UserPreferencesDao
    abstract fun commandHistoryDao(): CommandHistoryDao
    abstract fun serviceHealthDao(): ServiceHealthDao
    
    companion object {
        @Volatile
        private var INSTANCE: JarvisDatabase? = null
        
        fun getInstance(context: Context): JarvisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
            }
        }
    }
}

/**
 * User Preferences Entity
 */
@Entity(tableName = "user_preferences")
data class UserPreferences(
    @PrimaryKey val id: String = "default",
    val theme: String = "default",
    val language: String = "en",
    val accessibilityEnabled: Boolean = true,
    val autoStartServices: Boolean = true,
    val gestureSensitivity: Float = 1.0f,
    val maxCommandHistory: Int = 1000,
    val healthCheckInterval: Long = 30000, // 30 seconds
    val crashReportingEnabled: Boolean = true,
    val analyticsEnabled: Boolean = true
)

/**
 * Command History Entity
 */
@Entity(tableName = "command_history")
data class CommandHistory(
    @PrimaryKey val id: String,
    val commandType: String,
    val parameters: String, // JSON string
    val timestamp: Long,
    val success: Boolean,
    val executionTime: Long,
    val errorMessage: String? = null
)

/**
 * Service Health Entity
 */
@Entity(tableName = "service_health")
data class ServiceHealth(
    @PrimaryKey val serviceName: String,
    val isHealthy: Boolean,
    val lastCheck: Long,
    val lastError: String? = null,
    val restartCount: Int = 0,
    val uptime: Long = 0
)

/**
 * DAO for User Preferences
 */
@Dao
interface UserPreferencesDao {
    @Query("SELECT * FROM user_preferences WHERE id = :id")
    suspend fun getPreferences(id: String = "default"): UserPreferences?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreferences(preferences: UserPreferences)
    
    @Update
    suspend fun updatePreferences(preferences: UserPreferences)
    
    @Query("DELETE FROM user_preferences WHERE id = :id")
    suspend fun deletePreferences(id: String = "default")
}

/**
 * DAO for Command History
 */
@Dao
interface CommandHistoryDao {
    @Query("SELECT * FROM command_history ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentCommands(limit: Int = 100): Flow<List<CommandHistory>>
    
    @Query("SELECT * FROM command_history WHERE commandType = :commandType ORDER BY timestamp DESC LIMIT :limit")
    fun getCommandsByType(commandType: String, limit: Int = 50): Flow<List<CommandHistory>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommand(command: CommandHistory)
    
    @Query("DELETE FROM command_history WHERE timestamp < :cutoff")
    suspend fun deleteOldCommands(cutoff: Long)
    
    @Query("DELETE FROM command_history")
    suspend fun deleteAllCommands()
    
    @Query("SELECT COUNT(*) FROM command_history")
    suspend fun getCommandCount(): Int
}

/**
 * DAO for Service Health
 */
@Dao
interface ServiceHealthDao {
    @Query("SELECT * FROM service_health WHERE serviceName = :serviceName")
    suspend fun getServiceHealth(serviceName: String): ServiceHealth?
    
    @Query("SELECT * FROM service_health")
    fun getAllServicesHealth(): Flow<List<ServiceHealth>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceHealth(health: ServiceHealth)
    
    @Update
    suspend fun updateServiceHealth(health: ServiceHealth)
    
    @Query("DELETE FROM service_health WHERE serviceName = :serviceName")
    suspend fun deleteServiceHealth(serviceName: String)
}

/**
 * Type Converters for Room
 */
class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>): String {
        return value.joinToString(",")
    }
    
    @TypeConverter
    fun toStringList(value: String): List<String> {
        return if (value.isEmpty()) emptyList() else value.split(",")
    }
    
    @TypeConverter
    fun fromBooleanList(value: List<Boolean>): String {
        return value.joinToString(",") { it.toString() }
    }
    
    @TypeConverter
    fun toBooleanList(value: String): List<Boolean> {
        return if (value.isEmpty()) emptyList() else value.split(",").map { it.toBoolean() }
    }
}