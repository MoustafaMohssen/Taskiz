package com.moustafa.taskiz.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moustafa.taskiz.R
import com.moustafa.taskiz.domain.model.Task
import com.moustafa.taskiz.ui.AppViewModelProvider
import com.moustafa.taskiz.ui.colorFor
import com.moustafa.taskiz.ui.iconResFor

@Composable
fun StarterScreen(
    modifier: Modifier = Modifier,
    onDone: () -> Unit,
    viewModel: StarterViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StarterContent(
        state = state,
        onAccept = { tasks ->
            viewModel.accept(tasks)
            onDone()
        },
        onSkip = {
            viewModel.skip()
            onDone()
        },
        modifier = modifier,
    )
}

/**
 * First run only: the seven habits as a pick list, each editable, with "add all"
 * and "start empty". Skipping it is a real answer, not a dismissal, so the empty
 * state it leads to is the onboarding instead.
 */
@Composable
fun StarterContent(
    state: StarterUiState,
    onAccept: (List<Task>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val names = remember(state.suggestions) {
        mutableStateMapOf<Long, String>().apply {
            state.suggestions.forEachIndexed { index, task -> put(index.toLong(), task.name) }
        }
    }
    val removed = remember(state.suggestions) { mutableStateMapOf<Long, Boolean>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.starter_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.starter_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        state.suggestions.forEachIndexed { index, task ->
            val key = index.toLong()
            val isRemoved = removed[key] == true
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorFor(task.colorArgb).copy(alpha = if (isRemoved) 0.06f else 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconResFor(task.iconKey)),
                        contentDescription = null,
                        tint = colorFor(task.colorArgb).copy(alpha = if (isRemoved) 0.35f else 1f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                OutlinedTextField(
                    value = names[key].orEmpty(),
                    onValueChange = { names[key] = it.take(40) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !isRemoved,
                    shape = RoundedCornerShape(12.dp),
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                            RoundedCornerShape(50),
                        )
                        .clickable { removed[key] = !isRemoved },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isRemoved) "+" else "×",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val keptPairs = state.suggestions.withIndex()
                .filter { removed[it.index.toLong()] != true }
            val kept = keptPairs.map { it.value }
            Text(
                text = if (kept.size == state.suggestions.size) {
                    stringResource(R.string.starter_add_all)
                } else {
                    stringResource(R.string.starter_add_selected, kept.size)
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                    .clickable(enabled = kept.isNotEmpty()) {
                        onAccept(
                            keptPairs
                                .map { (index, task) ->
                                    val typed = names[index.toLong()]?.trim().orEmpty()
                                    task.copy(name = typed.ifBlank { task.name })
                                }
                                .mapIndexed { position, task -> task.copy(position = position) },
                        )
                    }
                    .padding(horizontal = 20.dp, vertical = 11.dp),
            )
            Text(
                text = stringResource(R.string.starter_start_empty),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        RoundedCornerShape(50),
                    )
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 20.dp, vertical = 11.dp),
            )
        }
    }
}
