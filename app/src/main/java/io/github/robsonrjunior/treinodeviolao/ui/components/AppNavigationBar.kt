package io.github.robsonrjunior.treinodeviolao.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.robsonrjunior.treinodeviolao.R

enum class AppSection(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    CHORDS(R.string.chords_title, R.drawable.ic_chords),
    SONGS(R.string.songs_title, R.drawable.ic_songs)
}

@Composable
fun AppNavigationBar(selected: AppSection, onSelected: (AppSection) -> Unit) {
    NavigationBar {
        AppSection.entries.forEach { section ->
            NavigationBarItem(
                selected = section == selected,
                onClick = { onSelected(section) },
                icon = { Icon(painterResource(section.icon), contentDescription = null) },
                label = { Text(stringResource(section.label)) }
            )
        }
    }
}
