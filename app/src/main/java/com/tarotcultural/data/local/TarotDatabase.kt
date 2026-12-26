package com.tarotcultural.data.local

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Listas de String persistidas como JSON (legible y estable para migraciones). */
class StringListConverter {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromList(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun toList(value: String): List<String> =
        if (value.isBlank()) emptyList() else json.decodeFromString(value)
}

@Entity(tableName = "card_knowledge")
data class KnowledgeEntity(
    @PrimaryKey val cardId: String,
    val canonicalName: String,
    val alternativeNames: List<String>,
    val symbolicKeywords: List<String>,
    val visualMotifs: List<String>,
    val literaryContexts: List<String>,
    val pictorialContexts: List<String>,
    val historicalContexts: List<String>,
    val socialContexts: List<String>,
    val longDescription: String,
    val academicSummary: String,
    val narrativeHooks: List<String>,
    val sourceSegments: List<String>,
    @ColumnInfo(defaultValue = "[]") val mythologicalContexts: List<String>,
    @ColumnInfo(defaultValue = "[]") val esotericContexts: List<String>,
    @ColumnInfo(defaultValue = "[]") val furtherReading: List<String>,
    @ColumnInfo(defaultValue = "[]") val classNotes: List<String>
)

/** Pares clave-valor internos (p. ej. la huella de la semilla ya sembrada). */
@Entity(tableName = "app_meta")
data class MetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface MetaDao {
    @Query("SELECT value FROM app_meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: MetaEntity)
}

/**
 * v1 → v2: columnas de mitología, esoterismo, lecturas y notas de clase, y la
 * tabla de metadatos. Los valores por defecto deben coincidir con los
 * `@ColumnInfo(defaultValue)` para que Room valide el esquema migrado.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (column in listOf(
            "mythologicalContexts", "esotericContexts", "furtherReading", "classNotes"
        )) {
            db.execSQL(
                "ALTER TABLE card_knowledge ADD COLUMN $column TEXT NOT NULL DEFAULT '[]'"
            )
        }
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS app_meta " +
                "(`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
        )
    }
}

@Entity(tableName = "transcript_segments")
data class SegmentEntity(
    @PrimaryKey val segmentId: String,
    val sourceName: String,
    val startMillis: Long?,
    val endMillis: Long?,
    val text: String,
    val assignedCards: List<String>,
    val themes: List<String>,
    val entities: List<String>
)

@Dao
interface KnowledgeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<KnowledgeEntity>)

    @Query("SELECT * FROM card_knowledge WHERE cardId = :cardId")
    suspend fun byId(cardId: String): KnowledgeEntity?

    @Query("SELECT * FROM card_knowledge WHERE cardId IN (:cardIds)")
    suspend fun byIds(cardIds: List<String>): List<KnowledgeEntity>

    @Query("SELECT * FROM card_knowledge ORDER BY cardId")
    fun observeAll(): Flow<List<KnowledgeEntity>>

    @Query("SELECT COUNT(*) FROM card_knowledge")
    suspend fun count(): Int
}

@Dao
interface SegmentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(segments: List<SegmentEntity>)

    @Query("SELECT * FROM transcript_segments")
    suspend fun all(): List<SegmentEntity>

    @Query("SELECT * FROM transcript_segments")
    fun observeAll(): Flow<List<SegmentEntity>>
}

@Database(
    entities = [KnowledgeEntity::class, SegmentEntity::class, MetaEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(StringListConverter::class)
abstract class TarotDatabase : RoomDatabase() {
    abstract fun knowledgeDao(): KnowledgeDao
    abstract fun segmentDao(): SegmentDao
    abstract fun metaDao(): MetaDao

    companion object {
        @Volatile
        private var instance: TarotDatabase? = null

        fun get(context: Context): TarotDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TarotDatabase::class.java,
                    "tarot_cultural.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
