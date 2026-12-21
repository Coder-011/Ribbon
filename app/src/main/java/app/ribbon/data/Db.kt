package app.ribbon.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "entry", indices = [Index("entry_date")])
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "entry_date") val entryDate: String,
    @ColumnInfo(name = "created_at_utc") val createdAtUtc: String,
    @ColumnInfo(name = "updated_at_utc") val updatedAtUtc: String,
    @ColumnInfo(name = "tz_id") val tzId: String,
    @ColumnInfo(name = "tz_offset_min") val tzOffsetMin: Int,
    val title: String?,
    val body: String,
    val mood: Int?,
    val favorite: Boolean = false,
    @ColumnInfo(name = "word_count") val wordCount: Int
)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entry ORDER BY entry_date DESC, created_at_utc DESC")
    fun observeAll(): Flow<List<Entry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: Entry): Long

    @Query("DELETE FROM entry WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [Entry::class], version = 1, exportSchema = true)
abstract class RibbonDb : RoomDatabase() {
    abstract fun dao(): EntryDao
}
