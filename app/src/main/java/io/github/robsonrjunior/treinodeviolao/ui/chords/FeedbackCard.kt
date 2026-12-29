package io.github.robsonrjunior.treinodeviolao.ui.chords

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.robsonrjunior.treinodeviolao.R
import io.github.robsonrjunior.treinodeviolao.music.Chord
import io.github.robsonrjunior.treinodeviolao.music.PitchClass
import io.github.robsonrjunior.treinodeviolao.music.StringPosition
import io.github.robsonrjunior.treinodeviolao.recognition.ChordResult
import io.github.robsonrjunior.treinodeviolao.recognition.StringCheck
import io.github.robsonrjunior.treinodeviolao.recognition.StringPractice
import io.github.robsonrjunior.treinodeviolao.ui.components.chordName
import io.github.robsonrjunior.treinodeviolao.ui.components.noteName
import io.github.robsonrjunior.treinodeviolao.ui.components.positionDescription

@Composable
fun FeedbackCard(state: ChordUiState, modifier: Modifier = Modifier) {
    val message = feedbackMessage(state)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(
            containerColor = message.containerColor,
            contentColor = message.contentColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = message.title, style = MaterialTheme.typography.titleMedium)
            Text(text = message.body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private class FeedbackMessage(
    val title: String,
    val body: String,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
private fun feedbackMessage(state: ChordUiState): FeedbackMessage =
    when (val feedback = state.feedback) {
        null -> idleMessage(state)
        ChordFeedback.TooQuiet ->
            neutralMessage(R.string.feedback_quiet_title, R.string.feedback_quiet_body)
        ChordFeedback.Unclear ->
            neutralMessage(R.string.feedback_unclear_title, R.string.feedback_unclear_body)
        is ChordFeedback.Evaluated -> evaluatedMessage(state.selectedChord, feedback.result)
        is ChordFeedback.StringChecked -> stringMessage(feedback.practice)
    }

@Composable
private fun idleMessage(state: ChordUiState): FeedbackMessage {
    val firstString = state.stringPractice.currentPosition
    return if (state.mode == PracticeMode.STRING_BY_STRING && firstString != null) {
        neutralMessage(
            title = stringResource(R.string.strings_idle_title),
            body = stringResource(R.string.strings_next, positionDescription(firstString))
        )
    } else {
        neutralMessage(R.string.feedback_idle_title, R.string.feedback_idle_body)
    }
}

@Composable
private fun stringMessage(practice: StringPractice): FeedbackMessage {
    val nextString = practice.currentPosition
        ?: return successMessage(
            title = stringResource(R.string.feedback_correct_title),
            body = stringResource(R.string.strings_finished, chordName(practice.chord))
        )
    val next = stringResource(R.string.strings_next, positionDescription(nextString))
    return when (val check = practice.lastCheck) {
        null -> neutralMessage(stringResource(R.string.strings_idle_title), next)
        StringCheck.Correct -> successMessage(stringResource(R.string.string_correct_title), next)
        is StringCheck.WrongFret -> warningMessage(
            title = stringResource(R.string.feedback_almost_title),
            body = if (check.heardFret == 0) {
                stringResource(R.string.string_left_open, positionDescription(nextString))
            } else {
                stringResource(
                    R.string.string_wrong_fret,
                    check.heardFret,
                    positionDescription(nextString)
                )
            }
        )
        is StringCheck.OtherString -> warningMessage(
            title = stringResource(R.string.feedback_wrong_title),
            body = stringResource(
                R.string.string_other,
                check.heardStringNumber,
                positionDescription(nextString)
            )
        )
        is StringCheck.UnexpectedNote -> warningMessage(
            title = stringResource(R.string.feedback_wrong_title),
            body = stringResource(
                R.string.string_unexpected_note,
                noteName(check.pitchClass),
                positionDescription(nextString)
            )
        )
    }
}

@Composable
private fun neutralMessage(@StringRes title: Int, @StringRes body: Int): FeedbackMessage =
    neutralMessage(stringResource(title), stringResource(body))

@Composable
private fun neutralMessage(title: String, body: String): FeedbackMessage = FeedbackMessage(
    title = title,
    body = body,
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun successMessage(title: String, body: String): FeedbackMessage = FeedbackMessage(
    title = title,
    body = body,
    containerColor = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
)

@Composable
private fun warningMessage(title: String, body: String): FeedbackMessage = FeedbackMessage(
    title = title,
    body = body,
    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
)

@Composable
private fun evaluatedMessage(chord: Chord, result: ChordResult): FeedbackMessage = when (result) {
    ChordResult.Correct -> successMessage(
        title = stringResource(R.string.feedback_correct_title),
        body = stringResource(R.string.feedback_correct_body, chordName(chord))
    )
    is ChordResult.MissingNote ->
        almostMessage(R.string.feedback_missing_note, result.pitchClass, result.positionsToCheck)
    is ChordResult.ExtraNote ->
        almostMessage(R.string.feedback_extra_note, result.pitchClass, result.positionsToCheck)
    is ChordResult.Wrong -> FeedbackMessage(
        title = stringResource(R.string.feedback_wrong_title),
        body = result.heardChord
            ?.let { stringResource(R.string.feedback_heard_chord, chordName(it)) }
            ?: stringResource(R.string.feedback_unknown_chord, chordName(chord)),
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    )
}

@Composable
private fun almostMessage(
    @StringRes noteText: Int,
    pitchClass: PitchClass,
    positions: List<StringPosition>
): FeedbackMessage {
    val note = stringResource(noteText, noteName(pitchClass))
    val body = if (positions.isEmpty()) {
        note
    } else {
        val places = positions.map { positionDescription(it) }.joinToString()
        stringResource(R.string.feedback_check_positions, note, places)
    }
    return warningMessage(stringResource(R.string.feedback_almost_title), body)
}
