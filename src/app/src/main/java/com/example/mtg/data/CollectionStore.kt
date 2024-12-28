package com.example.mtg.data

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Condition
import com.example.mtg.data.model.ContainerType
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.OwnedCopy
import java.time.LocalDate
import java.util.UUID

/**
 * Your collection: places (binders, boxes) and the copies in them.
 *
 * Plain Compose state lists, so every screen reading these recomposes when something
 * changes. Saved to LocalStore after every change; the sample data is only used on first start.
 */
object CollectionStore {
    private val containerList = mutableStateListOf<CardContainer>()
    private val copyList = mutableStateListOf<OwnedCopy>()
    private val history = mutableStateMapOf<Long, Double>()

    /** Total value per day, oldest first, last 30 days. */
    val valueHistory: List<Double> get() = history.toSortedMap().values.toList()

    fun load() {
        val (containers, copies) = LocalStore.loadCollection()
            ?: (listOf(SampleData.binder, SampleData.box) to SampleData.copies)
        containerList.clear()
        containerList += containers
        copyList.clear()
        copyList += copies
        copies.forEach { CardCache.remember(it.card) }
        history.clear()
        history += LocalStore.loadHistory()
        recordValue()
    }

    // one snapshot per day, overwritten during the day. Only days the app was opened count.
    fun recordValue() {
        val today = LocalDate.now().toEpochDay()
        history[today] = totalValue
        history.keys.filter { it < today - 29 }.forEach { history.remove(it) }
        LocalStore.saveHistory(history)
    }

    private fun save() {
        LocalStore.saveCollection(containerList, copyList)
        recordValue()
    }

    val containers: List<CardContainer> get() = containerList
    val copies: List<OwnedCopy> get() = copyList

    fun container(id: String): CardContainer? = containerList.firstOrNull { it.id == id }
    fun copiesIn(containerId: String): List<OwnedCopy> = copyList.filter { it.containerId == containerId }
    fun copiesOf(cardId: String): List<OwnedCopy> = copyList.filter { it.card.id == cardId }

    val totalCards: Int get() = copyList.sumOf { it.quantity }
    val totalValue: Double get() = copyList.sumOf { it.value }
    fun containerValue(containerId: String) = copiesIn(containerId).sumOf { it.value }
    fun containerCount(containerId: String) = copiesIn(containerId).sumOf { it.quantity }

    val recentlyAdded: List<OwnedCopy> get() = copyList.sortedByDescending { it.addedAt }
    val mostValuable: List<OwnedCopy>
        get() = copyList.sortedByDescending { if (it.finish == Finish.NonFoil) it.card.priceEur else it.card.priceEurFoil ?: it.card.priceEur }

    fun createContainer(name: String, type: ContainerType): CardContainer {
        val container = CardContainer("place-" + UUID.randomUUID(), name.trim(), type)
        containerList += container
        save()
        return container
    }

    fun renameContainer(id: String, name: String) {
        val i = containerList.indexOfFirst { it.id == id }
        val clean = name.trim()
        if (i < 0 || clean.isEmpty()) return
        containerList[i] = containerList[i].copy(name = clean)
        save()
    }

    // deleting a place deletes the cards in it too (no "move to" yet)
    fun deleteContainer(id: String) {
        containerList.removeAll { it.id == id }
        copyList.removeAll { it.containerId == id }
        save()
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
        CardCache.remember(card)
        // same printing + place + finish + condition = same stack, just bump the count
        val i = copyList.indexOfFirst {
            it.card.id == card.id && it.containerId == containerId && it.finish == finish &&
                it.condition == condition && it.language == language
        }
        val now = System.currentTimeMillis()
        if (i >= 0) {
            copyList[i] = copyList[i].copy(quantity = copyList[i].quantity + quantity, addedAt = now)
        } else {
            copyList += OwnedCopy(card, quantity, finish, condition, language, containerId, now)
        }
        save()
    }
}
