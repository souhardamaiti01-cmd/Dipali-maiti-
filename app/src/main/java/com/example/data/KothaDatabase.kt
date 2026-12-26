package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val text: String,
    val relatedContact: String? = null,
    val relatedPhone: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_contacts")
data class SavedContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val relationTag: String = "Quick Dial",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactName: String,
    val phoneNumber: String,
    val purpose: String,
    val talkingScript: String,
    val smsDraft: String,
    val actionMode: String, // "DIALED", "DIRECT_CALL", "SMS_DRAFT", "SCRIPT_ONLY"
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface KothaDao {
    @Query("SELECT * FROM messages ORDER BY createdAt ASC, id ASC")
    fun observeMessages(): Flow<List<MessageEntity>>

    @Insert
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM saved_contacts ORDER BY name ASC")
    fun observeSavedContacts(): Flow<List<SavedContactEntity>>

    @Query("SELECT * FROM saved_contacts ORDER BY name ASC")
    suspend fun getSavedContactsOnce(): List<SavedContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedContact(contact: SavedContactEntity): Long

    @Query("DELETE FROM saved_contacts WHERE id = :id")
    suspend fun deleteSavedContact(id: Long)

    @Query("SELECT * FROM call_logs ORDER BY createdAt DESC LIMIT 50")
    fun observeCallLogs(): Flow<List<CallLogEntity>>

    @Insert
    suspend fun insertCallLog(log: CallLogEntity): Long

    @Query("DELETE FROM call_logs")
    suspend fun clearCallLogs()
}

@Database(
    entities = [MessageEntity::class, SavedContactEntity::class, CallLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class KothaDatabase : RoomDatabase() {
    abstract fun kothaDao(): KothaDao

    companion object {
        @Volatile
        private var instance: KothaDatabase? = null

        fun getInstance(context: Context): KothaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KothaDatabase::class.java,
                    "kotha_local.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
