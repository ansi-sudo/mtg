package com.example.mtg.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

data class SegmentedEntry(
    val title: String,
    val subtitle: String?,
    @param:DrawableRes val icon: Int,
    val onClick: (() -> Unit)? = null,
    @param:DrawableRes val trailingIcon: Int? = null,
    val dimmed: Boolean = false,
)

@Composable
fun SegmentedGroup(entries: List<SegmentedEntry>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        entries.forEachIndexed { index, entry ->
            val big = 24.dp
            val small = 6.dp
            val shape = RoundedCornerShape(
                topStart = if (index == 0) big else small, topEnd = if (index == 0) big else small,
                bottomStart = if (index == entries.lastIndex) big else small,
                bottomEnd = if (index == entries.lastIndex) big else small,
            )
            val content = @Composable {
                ListItem(
                    supportingContent = entry.subtitle?.let { text -> { Text(text) } },
                    leadingContent = { Icon(painterResource(entry.icon), contentDescription = null) },
                    trailingContent = entry.trailingIcon?.let { icon ->
                        { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp)) }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = if (entry.dimmed) Modifier.alpha(0.5f) else Modifier,
                ) {
                    Text(entry.title)
                }
            }
            val color = MaterialTheme.colorScheme.surfaceContainer
            val onClick = entry.onClick
            if (onClick != null) {
                Surface(onClick = onClick, shape = shape, color = color, modifier = Modifier.clip(shape), content = content)
            } else {
                Surface(shape = shape, color = color, content = content)
            }
        }
    }
}
