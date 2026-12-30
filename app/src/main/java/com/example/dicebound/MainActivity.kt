package com.example.dicebound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DiceboundTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Ink
                ) {
                    val viewModel: DiceboundViewModel =
                        androidx.lifecycle.viewmodel.compose.viewModel()
                    DiceboundScreen(viewModel)
                }
            }
        }
    }
}

private val Ink = Color(0xFF17132A)
private val Panel = Color(0xFF29233E)
private val Cream = Color(0xFFFFF4D6)
private val Amber = Color(0xFFFFC857)
private val Coral = Color(0xFFFF6B6B)
private val Mint = Color(0xFF70D6A3)
private val Purple = Color(0xFF8F7AEA)
private val Blue = Color(0xFF76BDEB)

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

enum class Building(val title: String, val hint: String, val color: Color) {
    FARM("Farm", "Grow food • any die", Mint),
    SAWMILL("Sawmill", "Cut timber • high dice", Amber),
    MARKET("Market", "Earn coins • odd dice", Blue),
    TOWN_HALL("Town Hall", "Gain renown • 5s and 6s", Purple)
}

data class Die(val value: Int, val assigned: Boolean = false)

data class Relic(val name: String, val description: String, val effect: RelicEffect)

enum class RelicEffect { SEED_SATCHEL, IRON_TOOTH, TAX_LEDGER, BELL_CHOIR, COMMON_GROUND }

data class KingdomResources(
    val food: Int = 5,
    val timber: Int = 3,
    val coins: Int = 3
)

data class GameUiState(
    val dice: List<Die> = rollDice(),
    val resources: KingdomResources = KingdomResources(),
    val selectedDie: Int? = null,
    val rerollsLeft: Int = 2,
    val purchasedRerolls: Int = 0,
    val season: Int = 1,
    val granaries: Int = 0,
    val health: Int = 3,
    val renown: Int = 0,
    val lastAction: String = "A new season begins. Place each villager where they can help most.",
    val relics: List<Relic> = emptyList(),
    val relicChoices: List<Relic>? = null,
    val runEnded: Boolean = false,
    val victory: Boolean = false
) {
    val assignedCount: Int get() = dice.count { it.assigned }
    val goal: Int = 12
    val winterFoodCost: Int get() = (4 - granaries).coerceAtLeast(2)

    companion object {
        fun rollDice() = List(5) { Die((1..6).random()) }
    }
}

class DiceboundViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun selectDie(index: Int) {
        _uiState.update { state ->
            if (state.runEnded || state.relicChoices != null || state.dice[index].assigned) {
                state
            } else {
                state.copy(selectedDie = if (state.selectedDie == index) null else index)
            }
        }
    }

    fun rerollSelected() {
        _uiState.update { state ->
            val index = state.selectedDie
            if (state.runEnded || state.relicChoices != null || index == null ||
                state.rerollsLeft == 0 || state.dice[index].assigned
            ) {
                state
            } else {
                val nextDice = state.dice.toMutableList()
                nextDice[index] = Die((1..6).random())
                state.copy(
                    dice = nextDice,
                    rerollsLeft = state.rerollsLeft - 1,
                    lastAction = "A villager reconsidered their plans."
                )
            }
        }
    }

    fun buyReroll() {
        _uiState.update { state ->
            if (state.runEnded || state.relicChoices != null || state.resources.coins < 2 ||
                state.purchasedRerolls >= 2 || state.assignedCount == state.dice.size
            ) {
                state
            } else {
                state.copy(
                    resources = state.resources.copy(coins = state.resources.coins - 2),
                    rerollsLeft = state.rerollsLeft + 1,
                    purchasedRerolls = state.purchasedRerolls + 1,
                    lastAction = "The market found another chance to change fate."
                )
            }
        }
    }

    fun buildGranary() {
        _uiState.update { state ->
            if (state.runEnded || state.relicChoices != null || state.granaries >= 2 ||
                state.resources.timber < 3 || state.resources.coins < 2
            ) {
                state
            } else {
                state.copy(
                    resources = state.resources.copy(
                        timber = state.resources.timber - 3,
                        coins = state.resources.coins - 2
                    ),
                    granaries = state.granaries + 1,
                    lastAction = "Granary built! Winter needs one less food."
                )
            }
        }
    }

    fun assignSelected(building: Building) {
        _uiState.update { state ->
            val index = state.selectedDie
            if (state.runEnded || state.relicChoices != null || index == null ||
                state.dice[index].assigned
            ) {
                state
            } else {
                resolveAssignment(state, index, building)
            }
        }
    }

    private fun resolveAssignment(state: GameUiState, index: Int, building: Building): GameUiState {
        val die = state.dice[index]
        var food = state.resources.food
        var timber = state.resources.timber
        var coins = state.resources.coins
        var renown = state.renown
        var action: String

        when (building) {
            Building.FARM -> {
                var gained = (die.value + 1) / 2
                if (RelicEffect.SEED_SATCHEL in state.relics.map { it.effect } && die.value % 2 == 1) {
                    gained += 1
                }
                food += gained
                action = "Farm: +$gained food"
            }
            Building.SAWMILL -> {
                var gained = (die.value + 1) / 2
                if (RelicEffect.IRON_TOOTH in state.relics.map { it.effect } && die.value >= 4) {
                    gained += 1
                }
                timber += gained
                action = "Sawmill: +$gained timber"
            }
            Building.MARKET -> {
                var gained = if (die.value % 2 == 1) (die.value + 1) / 2 else 1
                if (RelicEffect.TAX_LEDGER in state.relics.map { it.effect } && die.value == 6) {
                    gained += 2
                }
                coins += gained
                action = "Market: +$gained coins"
            }
            Building.TOWN_HALL -> {
                var gained = when (die.value) {
                    6 -> 3
                    5 -> 2
                    else -> 0
                }
                if (RelicEffect.BELL_CHOIR in state.relics.map { it.effect } && die.value % 2 == 0) {
                    gained += 1
                }
                renown += gained
                action = if (gained > 0) "Town Hall: +$gained renown" else "Town Hall: no renown this time"
            }
        }

        if (RelicEffect.COMMON_GROUND in state.relics.map { it.effect } &&
            state.dice.count { it.assigned } >= 2
        ) {
            food += 1
            action += " • Common Ground: +1 food"
        }

        val nextDice = state.dice.toMutableList()
        nextDice[index] = die.copy(assigned = true)
        return state.copy(
            dice = nextDice,
            resources = KingdomResources(food = food, timber = timber, coins = coins),
            renown = renown,
            selectedDie = null,
            lastAction = action
        )
    }

    fun resolveWinter() {
        _uiState.update { state ->
            if (state.runEnded || state.relicChoices != null || state.assignedCount < state.dice.size) {
                state
            } else {
                val fed = state.resources.food >= state.winterFoodCost
                val nextHealth = state.health - if (fed) 0 else 1
                val foodAfterUpkeep = (state.resources.food - state.winterFoodCost).coerceAtLeast(0)
                val winterNote = if (fed) "The kingdom made it through winter." else "Short on food! The kingdom lost a heart."

                if (nextHealth <= 0) {
                    state.copy(
                        resources = state.resources.copy(food = foodAfterUpkeep),
                        health = 0,
                        runEnded = true,
                        victory = false,
                        lastAction = "$winterNote Your kingdom fell."
                    )
                } else if (state.season >= 5) {
                    val won = state.renown >= state.goal
                    state.copy(
                        resources = state.resources.copy(food = foodAfterUpkeep),
                        health = nextHealth,
                        runEnded = true,
                        victory = won,
                        lastAction = if (won) "$winterNote Your kingdom is remembered for ages!" else "$winterNote The final season ends; your kingdom needs more renown."
                    )
                } else {
                    state.copy(
                        resources = state.resources.copy(food = foodAfterUpkeep),
                        health = nextHealth,
                        season = state.season + 1,
                        dice = GameUiState.rollDice(),
                        selectedDie = null,
                        rerollsLeft = 2,
                        purchasedRerolls = 0,
                        relicChoices = relicPool().shuffled().take(3),
                        lastAction = winterNote
                    )
                }
            }
        }
    }

    fun chooseRelic(relic: Relic) {
        _uiState.update { state ->
            if (state.relicChoices == null || relic !in state.relicChoices) state
            else state.copy(
                relics = state.relics + relic,
                relicChoices = null,
                lastAction = "${relic.name} joins your kingdom."
            )
        }
    }

    fun reset() {
        _uiState.value = GameUiState()
    }

    private fun relicPool() = listOf(
        Relic("Seed Satchel", "Odd dice at the Farm grow +1 food.", RelicEffect.SEED_SATCHEL),
        Relic("Iron Tooth", "Dice 4-6 at the Sawmill cut +1 timber.", RelicEffect.IRON_TOOTH),
        Relic("Tax Ledger", "A 6 at the Market earns +2 extra coins.", RelicEffect.TAX_LEDGER),
        Relic("Bell Choir", "Even dice at the Town Hall add +1 renown.", RelicEffect.BELL_CHOIR),
        Relic("Common Ground", "After your second placement, each worker adds +1 food.", RelicEffect.COMMON_GROUND)
    )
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
            Text("LITTLE KINGDOM", color = Amber, fontWeight = FontWeight.Black, fontSize = 20.sp)
            Text("SEASON ${state.season} / 5", color = Cream, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ResourceLabel("🍎", "${state.resources.food}", "Food", Mint)
                    ResourceLabel("🪵", "${state.resources.timber}", "Timber", Amber)
                    ResourceLabel("✦", "${state.resources.coins}", "Coins", Blue)
                    ResourceLabel("♥", "${state.health}", "Hearts", Coral)
                    ResourceLabel("✧", "${state.renown}/${state.goal}", "Renown", Purple)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Winter needs ${state.winterFoodCost} food. Earn ${state.goal} renown by the end of Season 5.",
                    color = Cream.copy(alpha = 0.72f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "VILLAGERS  •  ${state.assignedCount}/${state.dice.size} PLACED",
            color = Cream,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(6.dp))
        Text("Choose a die, then send them to a building.", color = Cream.copy(alpha = 0.68f), fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            state.dice.forEachIndexed { index, die ->
                VillagerDie(
                    die = die,
                    selected = state.selectedDie == index,
                    onClick = { viewModel.selectDie(index) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${state.rerollsLeft} rerolls left", color = Cream.copy(alpha = 0.66f), fontSize = 12.sp)
            Spacer(Modifier.width(10.dp))
            OutlinedButton(
                onClick = viewModel::rerollSelected,
                enabled = state.selectedDie != null && state.rerollsLeft > 0 && !state.runEnded,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("Reroll selected")
            }
            Spacer(Modifier.width(6.dp))
            OutlinedButton(
                onClick = viewModel::buyReroll,
                enabled = state.resources.coins >= 2 && state.purchasedRerolls < 2 &&
                    state.assignedCount < state.dice.size && !state.runEnded && state.relicChoices == null,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text("Buy reroll · 2 coins")
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("YOUR BUILDINGS", color = Cream, fontWeight = FontWeight.Black, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Building.entries.forEach { building ->
            BuildingCard(
                building = building,
                enabled = state.selectedDie != null && !state.runEnded && state.relicChoices == null,
                onClick = { viewModel.assignSelected(building) }
            )
            Spacer(Modifier.height(7.dp))
        }

        OutlinedButton(
            onClick = viewModel::buildGranary,
            enabled = state.granaries < 2 && state.resources.timber >= 3 &&
                state.resources.coins >= 2 && !state.runEnded && state.relicChoices == null,
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Amber.copy(alpha = 0.8f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Build Granary (${state.granaries}/2)", fontWeight = FontWeight.Black)
                Text("3 timber + 2 coins • reduce winter food need by 1", fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(12.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                state.lastAction,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                color = Cream,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(12.dp))
        when {
            state.relicChoices != null -> {
                Text("A GIFT FOR THE KINGDOM", color = Amber, fontWeight = FontWeight.Black, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                state.relicChoices.forEach { relic ->
                    RelicChoice(relic) { viewModel.chooseRelic(relic) }
                    Spacer(Modifier.height(7.dp))
                }
            }
            state.runEnded -> {
                Text(
                    if (state.victory) "YOUR KINGDOM THRIVES" else "THE KINGDOM FELL",
                    color = if (state.victory) Mint else Coral,
                    fontWeight = FontWeight.Black,
                    fontSize = 21.sp
                )
                Spacer(Modifier.height(6.dp))
                Button(onClick = viewModel::reset) { Text("Begin a New Kingdom") }
            }
            state.assignedCount == state.dice.size -> {
                Button(
                    onClick = viewModel::resolveWinter,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Amber)
                ) {
                    Text("Face the Winter", color = Ink, fontWeight = FontWeight.Black)
                }
            }
        }

        if (state.relics.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text("KINGDOM RELICS", color = Purple, fontWeight = FontWeight.Black, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            state.relics.forEach { relic ->
                Text(
                    "${relic.name} — ${relic.description}",
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    color = Cream.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ResourceLabel(icon: String, value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$icon $value", color = color, fontWeight = FontWeight.Black, fontSize = 15.sp)
        Text(label, color = Cream.copy(alpha = 0.66f), fontSize = 10.sp)
    }
}

@Composable
private fun VillagerDie(die: Die, selected: Boolean, onClick: () -> Unit) {
    val background = when {
        die.assigned -> Color(0xFF39334B)
        selected -> Amber
        else -> Cream
    }
    Card(
        onClick = onClick,
        modifier = Modifier.padding(4.dp).size(58.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = background),
        border = if (selected) BorderStroke(3.dp, Mint) else null
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (die.assigned) "✓" else die.value.toString(),
                color = if (die.assigned) Cream.copy(alpha = 0.45f) else Ink,
                fontWeight = FontWeight.Black,
                fontSize = 25.sp
            )
            if (die.assigned) {
                Text("PLACED", color = Cream.copy(alpha = 0.5f), fontSize = 7.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BuildingCard(building: Building, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(62.dp),
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, building.color.copy(alpha = 0.8f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = building.color.copy(alpha = 0.1f),
            contentColor = Cream,
            disabledContentColor = Cream.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(building.title, color = building.color, fontWeight = FontWeight.Black)
                Text(building.hint, color = Cream.copy(alpha = 0.68f), fontSize = 11.sp)
            }
            Text("ASSIGN →", color = Cream.copy(alpha = 0.8f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RelicChoice(relic: Relic, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(68.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Purple),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Purple.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(relic.name, color = Cream, fontWeight = FontWeight.Black)
            Text(relic.description, color = Cream.copy(alpha = 0.72f), fontSize = 11.sp)
        }
    }
}
