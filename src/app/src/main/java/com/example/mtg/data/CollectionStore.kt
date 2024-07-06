package com.example.mtg.data

import androidx.compose.runtime.mutableStateListOf
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Condition
import com.example.mtg.data.model.ContainerType
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.OwnedCopy
import java.util.UUID

/**
 * Your collection: places (binders, boxes) and the copies in them.
 *
 * Plain Compose state lists, so every screen reading these recomposes when something
 * changes. Not saved anywhere yet!! Restarting the app resets to the sample data.
 */
object CollectionStore {
    private val containerList = mutableStateListOf<CardContainer>().apply {
        add(SampleData.binder)
        add(SampleData.box)
    }
    private val copyList = mutableStateListOf<OwnedCopy>().apply { addAll(SampleData.copies) }

    val containers: List<CardContainer> get() = containerList
    val copies: List<OwnedCopy> get() = copyList

    fun container(id: String): CardContainer? = containerList.firstOrNull { it.id == id }
    fun copiesIn(containerId: String): List<OwnedCopy> = copyList.filter { it.containerId == containerId }
    fun copiesOf(cardId: String): List<OwnedCopy> = copyList.filter { it.card.id == cardId }

    val totalCards: Int get() = copyList.sumOf { it.quantity }
    val totalValue: Double get() = copyList.sumOf { it.value }
    fun containerValue(containerId: String) = copiesIn(containerId).sumOf { it.value }
    fun containerCount(containerId: String) = copiesIn(containerId).sumOf { it.quantity }

    fun createContainer(name: String, type: ContainerType): CardContainer {
        val container = CardContainer("place-" + UUID.randomUUID(), name.trim(), type)
        containerList += container
        return container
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
        if (i >= 0) {
            copyList[i] = copyList[i].copy(quantity = copyList[i].quantity + quantity)
        } else {
            copyList += OwnedCopy(card, quantity, finish, condition, language, containerId)
        }
    }
}
