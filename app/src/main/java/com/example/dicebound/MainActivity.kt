package com.example.dicebound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DiceboundTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF17132A)
                ) {
                    val viewModel: DiceboundViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
                    DiceboundScreen(viewModel)
                }
            }
        }
    }
}

private val Ink = Color(0xFF17132A)
private val Cream = Color(0xFFFFF4D6)
private val Amber = Color(0xFFFFC857)
private val Coral = Color(0xFFFF6B6B)
private val Mint = Color(0xFF70D6A3)
private val Purple = Color(0xFF8F7AEA)

@Composable
fun DiceboundTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Amber,
            secondary = Mint,
            tertiary = Purple,
            background = Ink,
            surface = Ink,
            onPrimary = Ink,
            onBackground = Cream,
            onSurface = Cream
        ),
        content = content
    )
}

data class Die(val value: Int = 1, val selected: Boolean = false)

data class Relic(val name: String, val description: String, val effect: RelicEffect)

enum class RelicEffect { PLUS_ONE, DOUBLE_EVENS, DOUBLE_PAIRS, LOW_HAND_BONUS }

data class GameUiState(
    val dice: List<Die> = List(5) { Die() },
    val target: Int = 220,
    val score: Int = 0,
    val bestHand: String = "No hand",
    val handScore: Int = 0,
    val rollsLeft: Int = 3,
    val rerollsLeft: Int = 2,
    val round: Int = 1,
    val relics: List<Relic> = listOf(Relic("Lucky Eight", "Even dice earn 2 bonus", RelicEffect.DOUBLE_EVENS)),
    val shopChoices: List<Relic>? = null,
    val gameOver: Boolean = false
) {
    val progress = (score.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

class DiceboundViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun roll() {
        val state = _uiState.value
        if (state.rollsLeft <= 0 || state.gameOver) return

        val selectedIndices = state.dice.mapIndexedNotNull { index, die ->
            if (die.selected) index else null
        }
        val shouldKeepAll = selectedIndices.isEmpty()
        val rerollIndices = if (shouldKeepAll) state.dice.indices.toList() else selectedIndices

        viewModelScope.launch {
            val rolled = state.dice.mapIndexed { index, die ->
                if (index in rerollIndices) {
                    die.copy(value = (1..6).random(), selected = false)
                } else {
                    die
                }
            }
            val hand = scoreHand(rolled.map { it.value }, state.relics)
            val nextRolls = state.rollsLeft - 1
            val nextScore = state.score + hand.score

            if (nextScore >= state.target) {
                val choices = relicPool().shuffled().take(3)
                _uiState.update {
                    it.copy(
                        dice = rolled,
                        score = nextScore,
                        bestHand = hand.name,
                        handScore = hand.score,
                        rollsLeft = nextRolls,
                        shopChoices = choices
                    )
                }
            } else if (nextRolls == 0) {
                _uiState.update {
                    it.copy(
                        dice = rolled,
                        score = nextScore,
                        bestHand = hand.name,
                        handScore = hand.score,
                        rollsLeft = 0,
                        gameOver = true
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        dice = rolled,
                        score = nextScore,
                        bestHand = hand.name,
                        handScore = hand.score,
                        rollsLeft = nextRolls
                    )
                }
            }
        }
    }

    fun toggleDie(index: Int) {
        _uiState.update { state ->
            if (state.rollsLeft <= 0 || state.shopChoices != null) state
            else state.copy(dice = state.dice.mapIndexed { i, die ->
                if (i == index) die.copy(selected = !die.selected) else die
            })
        }
    }

    fun chooseRelic(relic: Relic) {
        _uiState.update { state ->
            if (state.shopChoices == null) state
            else {
                val nextRound = state.round + 1
                val nextTarget = (state.target * 1.28f).toInt()
                state.copy(
                    target = nextTarget,
                    score = 0,
                    rollsLeft = 3,
                    rerollsLeft = 2,
                    round = nextRound,
                    relics = (state.relics + relic).take(6),
                    shopChoices = null,
                    bestHand = "No hand",
                    handScore = 0,
                    dice = List(5) { Die() }
                )
            }
        }
    }

    fun reset() {
        _uiState.value = GameUiState()
    }

    private fun relicPool() = listOf(
        Relic("Golden Pip", "Every die scores +1", RelicEffect.PLUS_ONE),
        Relic("Pair Engine", "Pairs earn an extra 20", RelicEffect.DOUBLE_PAIRS),
        Relic("Small Numbers", "Hands with 1-3 earn +30", RelicEffect.LOW_HAND_BONUS),
        Relic("Lucky Eight", "Even dice earn 2 bonus", RelicEffect.DOUBLE_EVENS)
    )

    private data class Hand(val name: String, val score: Int)

    private fun scoreHand(values: List<Int>, relics: List<Relic>): Hand {
        val counts = values.groupingBy { it }.eachCount()
        val sortedCounts = counts.values.sortedDescending()
        val sum = values.sum()

        var name: String
        var baseScore: Int
        when {
            sortedCounts.size == 1 -> {
                name = "Five of a Kind"
                baseScore = 120
            }
            sortedCounts == listOf(4, 1) -> {
                name = "Four of a Kind"
                baseScore = 95
            }
            sortedCounts == listOf(3, 2) -> {
                name = "Full House"
                baseScore = 80
            }
            sortedCounts == listOf(3, 1, 1) -> {
                name = "Three of a Kind"
                baseScore = 65
            }
            sortedCounts.take(2).all { it == 2 } -> {
                name = "Two Pair"
                baseScore = 45
            }
            sortedCounts.contains(2) -> {
                name = "Pair"
                baseScore = 25
            }
            values.distinct().size == 5 && (values.maxOrNull()!! - values.minOrNull()!! == 4) -> {
                name = "Straight"
                baseScore = 55
            }
            else -> {
                name = "High Dice"
                baseScore = 10
            }
        }

        var score = baseScore + sum
        relics.forEach { relic ->
            when (relic.effect) {
                RelicEffect.PLUS_ONE -> score += values.size
                RelicEffect.DOUBLE_EVENS -> score += values.count { it % 2 == 0 } * 2
                RelicEffect.DOUBLE_PAIRS -> if (sortedCounts.contains(2)) score += 20
                RelicEffect.LOW_HAND_BONUS -> if (values.all { it <= 3 }) score += 30
            }
        }
        return Hand(name, score)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiceboundScreen(viewModel: DiceboundViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DICEBOUND",
                color = Amber,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp
            )
            Text(
                text = "ROUND ${state.round}",
                color = Cream,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF29233E)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("SCORE", color = Cream.copy(alpha = 0.72f), fontWeight = FontWeight.Bold)
                    Text("${state.score} / ${state.target}", color = Cream, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    shape = RoundedCornerShape(50),
                    color = Ink
                ) {
                    Row(Modifier.fillMaxWidth()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth(state.progress)
                                .height(10.dp),
                            shape = RoundedCornerShape(50),
                            color = Mint
                        ) {}
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${state.bestHand}", color = Amber, fontWeight = FontWeight.Bold)
                    Text("+${state.handScore}", color = Mint, fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        if (state.shopChoices != null) {
            Text(
                "CHOOSE A RELIC",
                color = Cream,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp
            )
            Spacer(Modifier.height(10.dp))
            state.shopChoices!!.forEach { relic ->
                RelicChoice(relic) { viewModel.chooseRelic(relic) }
                Spacer(Modifier.height(8.dp))
            }
        } else if (state.gameOver) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Coral.copy(alpha = 0.18f)),
                border = BorderStroke(1.dp, Coral),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("RUN ENDED", color = Coral, fontWeight = FontWeight.Black, fontSize = 24.sp)
                    Text("${state.round} rounds • ${state.score} final score", color = Cream)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = viewModel::reset) { Text("Try Again") }
                }
            }
        } else {
            Text(
                "Tap dice to hold",
                color = Cream.copy(alpha = 0.7f),
                fontSize = 14.sp
            )
            Spacer(Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                maxItemsInEachRow = 5
            ) {
                state.dice.forEachIndexed { index, die ->
                    DieView(die = die) { viewModel.toggleDie(index) }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::reset,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Cream.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream)
                ) {
                    Text("Reset")
                }
                Button(
                    onClick = viewModel::roll,
                    enabled = state.rollsLeft > 0,
                    modifier = Modifier.weight(2f),
                    colors = ButtonDefaults.buttonColors(containerColor = Amber)
                ) {
                    Text(
                        "Roll (${state.rollsLeft})",
                        color = Ink,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                "RELICS",
                color = Cream.copy(alpha = 0.72f),
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            state.relics.forEach { relic ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = Purple.copy(alpha = 0.16f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("◆", color = Purple, fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(relic.name, color = Cream, fontWeight = FontWeight.Bold)
                            Text(relic.description, color = Cream.copy(alpha = 0.66f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DieView(die: Die, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .padding(3.dp)
            .size(62.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (die.selected) Amber else Cream
        ),
        border = if (die.selected) BorderStroke(3.dp, Mint) else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = die.value.toString(),
                color = Ink,
                fontWeight = FontWeight.Black,
                fontSize = 28.sp
            )
            if (die.selected) {
                Text("HELD", color = Ink, fontSize = 8.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun RelicChoice(relic: Relic, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Purple),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Purple.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(relic.name, color = Cream, fontWeight = FontWeight.Black)
            Text(relic.description, color = Cream.copy(alpha = 0.72f), fontSize = 12.sp)
        }
    }
}
