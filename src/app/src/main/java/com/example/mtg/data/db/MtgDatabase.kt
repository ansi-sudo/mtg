package com.example.mtg.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.Legality
import com.example.mtg.data.model.MtgColor
import com.example.mtg.data.model.Rarity

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey val id: String,
    val name: String,
    val typeLine: String,
    val manaCost: String,
    val colorIdentity: String,
    val rarity: String,
    val setCode: String,
    val setName: String,
    val collectorNumber: String,
    val artist: String,
    val imageNormal: String?,
    val imageArtCrop: String?,
    val imageBack: String?,
    val priceEur: Double?,
    val priceEurFoil: Double?,
    val legalities: String,
    val cardmarketUrl: String?,
    val priceUsd: Double? = null,
    val priceUsdFoil: Double? = null,
    val tcgplayerUrl: String? = null,
    val pricesUpdatedAt: Long,
    val sideways: Boolean = false,
)

@Entity(tableName = "copies", indices = [Index("cardId"), Index("containerId")])
data class CopyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: String,
    val quantity: Int,
    val finish: String,
    val condition: String,
    val language: String,
    val containerId: String,
    val addedAt: Long,
)

@Entity(tableName = "containers")
data class ContainerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val createdAt: Long,
)

@Entity(tableName = "decks")
data class DeckEntity(
    @PrimaryKey val id: String,
    val name: String,
    val format: String,
    val status: String?,
    val coverCardId: String?,
    val createdAt: Long,
    val commanderCardId: String? = null,
    val fanLeftCardId: String? = null,
    val fanRightCardId: String? = null,
)

@Entity(tableName = "deck_cards", primaryKeys = ["deckId", "cardId"], indices = [Index("cardId")])
data class DeckCardEntity(
    val deckId: String,
    val cardId: String,
    val quantity: Int,
    val position: Int,
)

@Entity(tableName = "value_history")
data class ValueSnapshotEntity(
    @PrimaryKey val day: Long,
    val value: Double,
    val valueUsd: Double? = null,
)

@Dao
interface MtgDao {
    @Query("SELECT * FROM cards") suspend fun cards(): List<CardEntity>
    @Upsert suspend fun upsertCards(cards: List<CardEntity>)
    @Query("DELETE FROM cards WHERE id NOT IN (SELECT cardId FROM copies) AND id NOT IN (SELECT cardId FROM deck_cards) AND id NOT IN (SELECT coverCardId FROM decks WHERE coverCardId IS NOT NULL) AND id NOT IN (SELECT commanderCardId FROM decks WHERE commanderCardId IS NOT NULL) AND id NOT IN (SELECT fanLeftCardId FROM decks WHERE fanLeftCardId IS NOT NULL) AND id NOT IN (SELECT fanRightCardId FROM decks WHERE fanRightCardId IS NOT NULL)")
    suspend fun deleteUnusedCards()

    @Query("SELECT * FROM copies") suspend fun copies(): List<CopyEntity>
    @Upsert suspend fun upsertCopy(copy: CopyEntity): Long
    @Query("DELETE FROM copies WHERE id = :id") suspend fun deleteCopy(id: Long)
    @Query("DELETE FROM copies WHERE containerId = :containerId") suspend fun deleteCopiesIn(containerId: String)

    @Query("SELECT * FROM containers ORDER BY createdAt") suspend fun containers(): List<ContainerEntity>
    @Upsert suspend fun upsertContainer(container: ContainerEntity)
    @Query("DELETE FROM containers WHERE id = :id") suspend fun deleteContainer(id: String)

    @Query("SELECT * FROM decks ORDER BY createdAt") suspend fun decks(): List<DeckEntity>
    @Upsert suspend fun upsertDeck(deck: DeckEntity)
    @Query("DELETE FROM decks WHERE id = :id") suspend fun deleteDeck(id: String)

    @Query("SELECT * FROM deck_cards ORDER BY position") suspend fun deckCards(): List<DeckCardEntity>
    @Upsert suspend fun upsertDeckCards(cards: List<DeckCardEntity>)
    @Query("DELETE FROM deck_cards WHERE deckId = :deckId AND cardId = :cardId") suspend fun deleteDeckCard(deckId: String, cardId: String)
    @Query("DELETE FROM deck_cards WHERE deckId = :deckId") suspend fun deleteDeckCards(deckId: String)

    @Query("SELECT * FROM value_history WHERE day >= :fromDay ORDER BY day") suspend fun valueHistory(fromDay: Long): List<ValueSnapshotEntity>
    @Upsert suspend fun upsertSnapshot(snapshot: ValueSnapshotEntity)
}

@Database(
    entities = [
        CardEntity::class, CopyEntity::class, ContainerEntity::class,
        DeckEntity::class, DeckCardEntity::class, ValueSnapshotEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class MtgDatabase : RoomDatabase() {
    abstract fun dao(): MtgDao

    companion object {
        fun create(context: Context): MtgDatabase =
            Room.databaseBuilder(context, MtgDatabase::class.java, "mtg.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build()
    }
}

fun Card.toEntity() = CardEntity(
    id = id,
    name = name,
    typeLine = typeLine,
    manaCost = manaCost,
    colorIdentity = colorIdentity.joinToString("") { it.symbol.toString() },
    rarity = rarity.name,
    setCode = setCode,
    setName = setName,
    collectorNumber = collectorNumber,
    artist = artist,
    imageNormal = imageNormal,
    imageArtCrop = imageArtCrop,
    imageBack = imageBack,
    priceEur = priceEur,
    priceEurFoil = priceEurFoil,
    legalities = legalities.entries.joinToString(";") { "${it.key.name}=${it.value.name}" },
    cardmarketUrl = cardmarketUrl,
    priceUsd = priceUsd,
    priceUsdFoil = priceUsdFoil,
    tcgplayerUrl = tcgplayerUrl,
    pricesUpdatedAt = pricesUpdatedAt,
    sideways = sideways,
)

fun CardEntity.toCard() = Card(
    id = id,
    name = name,
    typeLine = typeLine,
    manaCost = manaCost,
    colorIdentity = MtgColor.entries.filter { it.symbol in colorIdentity },
    rarity = runCatching { Rarity.valueOf(rarity) }.getOrDefault(Rarity.Special),
    setCode = setCode,
    setName = setName,
    collectorNumber = collectorNumber,
    artist = artist,
    imageNormal = imageNormal,
    imageArtCrop = imageArtCrop,
    priceEur = priceEur,
    priceEurFoil = priceEurFoil,
    legalities = legalities.split(';').mapNotNull { pair ->
        val (format, value) = pair.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
        runCatching { DeckFormat.valueOf(format) to Legality.valueOf(value) }.getOrNull()
    }.toMap(),
    imageBack = imageBack,
    cardmarketUrl = cardmarketUrl,
    priceUsd = priceUsd,
    priceUsdFoil = priceUsdFoil,
    tcgplayerUrl = tcgplayerUrl,
    pricesUpdatedAt = pricesUpdatedAt,
    sideways = sideways,
)

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cards ADD COLUMN priceUsd REAL")
        db.execSQL("ALTER TABLE cards ADD COLUMN priceUsdFoil REAL")
        db.execSQL("ALTER TABLE cards ADD COLUMN tcgplayerUrl TEXT")
        db.execSQL("UPDATE cards SET pricesUpdatedAt = 0")
        db.execSQL("ALTER TABLE value_history ADD COLUMN valueUsd REAL")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE decks ADD COLUMN commanderCardId TEXT")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cards ADD COLUMN sideways INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE cards SET pricesUpdatedAt = 0")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE decks ADD COLUMN fanLeftCardId TEXT")
        db.execSQL("ALTER TABLE decks ADD COLUMN fanRightCardId TEXT")
    }
}
