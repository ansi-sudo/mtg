package com.example.mtg.data

import androidx.compose.runtime.mutableStateListOf
import com.example.mtg.data.db.ContainerEntity
import com.example.mtg.data.db.CopyEntity
import com.example.mtg.data.db.ValueSnapshotEntity
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Condition
import com.example.mtg.data.model.ContainerType
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.OwnedCopy
import com.example.mtg.data.settings.PriceMarket
import com.example.mtg.data.settings.PriceSettings
import java.time.LocalDate
import java.util.UUID

/**
 * Your collection: places (binders, boxes) and the copies in them.
 * Kept in memory as Compose state, every change also goes to the database through AppData.
 * Copies point at cards by id, the cards themselves live in CardCache.
 */
object CollectionStore {
    private val containerList = mutableStateListOf<CardContainer>()
    private val copyList = mutableStateListOf<CopyEntity>()
    private val history = mutableStateListOf<ValueSnapshotEntity>()
    private var nextCopyId = 1L

    val containers: List<CardContainer> get() = containerList

    val copies: List<OwnedCopy> get() = copyList.mapNotNull { it.toCopy() }

    fun container(id: String): CardContainer? = containerList.firstOrNull { it.id == id }
    fun copiesIn(containerId: String): List<OwnedCopy> = copies.filter { it.containerId == containerId }
    fun copiesOf(cardId: String): List<OwnedCopy> = copies.filter { it.card.id == cardId }

    val totalCards: Int get() = copyList.sumOf { it.quantity }
    val totalValue: Double get() = copies.sumOf { it.value }
    fun containerValue(containerId: String) = copiesIn(containerId).sumOf { it.value }
    fun containerCount(containerId: String) = copyList.filter { it.containerId == containerId }.sumOf { it.quantity }

    val recentlyAdded: List<OwnedCopy> get() = copies.sortedByDescending { it.addedAt }
    val mostValuable: List<OwnedCopy>
        get() = copies.sortedByDescending { it.card.price(it.finish) ?: 0.0 }

    /** Total value per day, oldest first, last 30 days. */
    val valueHistory: List<Double>
        get() = history.mapNotNull { if (PriceSettings.market == PriceMarket.Cardmarket) it.value else it.valueUsd }

    fun createContainer(name: String, type: ContainerType): CardContainer {
        val container = CardContainer("place-" + UUID.randomUUID(), name.trim(), type)
        containerList += container
        AppData.write { upsertContainer(ContainerEntity(container.id, container.name, type.name, System.currentTimeMillis())) }
        return container
    }

    fun renameContainer(id: String, name: String) {
        val i = containerList.indexOfFirst { it.id == id }
        val clean = name.trim()
        if (i < 0 || clean.isEmpty()) return
        val renamed = containerList[i].copy(name = clean)
        containerList[i] = renamed
        AppData.write { upsertContainer(ContainerEntity(renamed.id, renamed.name, renamed.type.name, System.currentTimeMillis())) }
    }

    // deleting a place deletes the cards in it too (no "move to" yet)
    fun deleteContainer(id: String) {
        containerList.removeAll { it.id == id }
        copyList.removeAll { it.containerId == id }
        AppData.write {
            deleteCopiesIn(id)
            deleteContainer(id)
            deleteUnusedCards()
        }
        recordValue()
    }

    fun add(
        card: Card,
        containerId: String,
        quantity: Int = 1,
        finish: Finish = Finish.NonFoil,
        condition: Condition = Condition.NearMint,
        language: String = "EN",
    ) {
        if (quantity <= 0) return
        CardCache.keep(card)
        val now = System.currentTimeMillis()
        val i = copyList.indexOfFirst {
            it.cardId == card.id && it.containerId == containerId && it.finish == finish.name &&
                it.condition == condition.name && it.language == language
        }
        val entity = if (i >= 0) {
            copyList[i].copy(quantity = copyList[i].quantity + quantity, addedAt = now).also { copyList[i] = it }
        } else {
            CopyEntity(nextCopyId++, card.id, quantity, finish.name, condition.name, language, containerId, now)
                .also { copyList += it }
        }
        AppData.write { upsertCopy(entity) }
        recordValue()
    }

    fun changeQuantity(copyId: Long, delta: Int) {
        val i = copyList.indexOfFirst { it.id == copyId }
        if (i < 0) return
        val quantity = copyList[i].quantity + delta
        if (quantity <= 0) {
            copyList.removeAt(i)
            AppData.write {
                deleteCopy(copyId)
                deleteUnusedCards()
            }
        } else {
            val entity = copyList[i].copy(quantity = quantity)
            copyList[i] = entity
            AppData.write { upsertCopy(entity) }
        }
        recordValue()
    }

    fun today(): Long = LocalDate.now().toEpochDay()

    // one snapshot per day, overwritten during the day. Only days the app was opened count.
    fun recordValue() {
        val day = today()
        fun total(market: PriceMarket) = copies.sumOf { (it.card.price(it.finish, market) ?: 0.0) * it.quantity }
        val snapshot = ValueSnapshotEntity(day, total(PriceMarket.Cardmarket), total(PriceMarket.TcgPlayer))
        history.removeAll { it.day == day || it.day < day - 29 }
        history += snapshot
        AppData.write { upsertSnapshot(snapshot) }
    }

    internal fun load(containers: List<ContainerEntity>, copies: List<CopyEntity>, snapshots: List<ValueSnapshotEntity>) {
        containerList.clear()
        containerList += containers.map {
            CardContainer(it.id, it.name, runCatching { ContainerType.valueOf(it.type) }.getOrDefault(ContainerType.Box))
        }
        copyList.clear()
        copyList += copies
        nextCopyId = (copies.maxOfOrNull { it.id } ?: 0) + 1
        history.clear()
        history += snapshots
    }

    private fun CopyEntity.toCopy(): OwnedCopy? {
        val card = CardCache.get(cardId) ?: return null
        return OwnedCopy(
            card = card,
            quantity = quantity,
            finish = runCatching { Finish.valueOf(finish) }.getOrDefault(Finish.NonFoil),
            condition = runCatching { Condition.valueOf(condition) }.getOrDefault(Condition.NearMint),
            language = language,
            containerId = containerId,
            addedAt = addedAt,
            id = id,
        )
    }
}
