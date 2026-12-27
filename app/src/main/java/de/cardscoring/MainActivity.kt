package de.cardscoring

import android.os.Bundle
import android.content.ActivityNotFoundException
import android.content.SharedPreferences
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private data class Game(
    val name: String,
    @param:StringRes @get:StringRes val category: Int,
    @param:StringRes @get:StringRes val hint: Int,
    val accent: Color,
    @param:StringRes @get:StringRes val rules: Int = R.string.default_rules
) {
    val family: String get() = when {
        name.startsWith("UNO", ignoreCase = true) || name.startsWith("Liar's UNO") -> "UNO"
        name.startsWith("Phase 10") -> "Phase 10"
        name.startsWith("Level 8") -> "Level 8"
        name.startsWith("Elfer raus!") -> "Elfer raus!"
        name.startsWith("Mau-Mau") || name.contains("Mau Mau", ignoreCase = true) -> "Mau-Mau"
        name.startsWith("Supertrumpf") -> "Supertrumpf"
        name.contains("Quartett") -> "Quartett"
        name.startsWith("Schwarzer Peter") -> "Schwarzer Peter"
        name.startsWith("That's not a hat") -> "That's not a hat"
        name.startsWith("Romm") -> "Rommé"
        name == "Bridge" -> "Bridge"
        name == "Canasta" -> "Canasta"
        else -> name
    }
}
private data class Player(val name: String, val score: Int)
private const val TABLE_PREFERENCES = "table_preferences"
private const val TABLE_PLAYERS_KEY = "players"
private const val RECENT_PLAYERS_KEY = "recent_players"
private const val MAX_RECENT_PLAYERS = 10
private enum class UnoScoringRule { MATTEL, FEWEST_CARDS }
private enum class FreeScoringRule { TARGET, ROUNDS_HIGH, ROUNDS_LOW }
private enum class MauMauRule { SITE_PENALTIES, OFFICIAL_EXTREME, FEWEST_CARDS }
private data class UnoTeamRound(val number: Int, val team: String, val points: Int)

private val games = listOf(
    Game("Flip 7", R.string.category_luck, R.string.hint_flip7, Color(0xFFB7F36B)),
    Game("Wizard", R.string.category_bid, R.string.hint_wizard, Color(0xFFC9A7FF), R.string.game_rules_wizard),
    Game("Skat", R.string.category_tricks, R.string.hint_skat, Color(0xFFFFBE83), R.string.game_rules_skat),
    Game("Doppelkopf", R.string.category_special_points, R.string.hint_doppelkopf, Color(0xFF8FD9D2), R.string.game_rules_doppelkopf),
    Game("UNO Standard", R.string.category_discard, R.string.hint_uno, Color(0xFFFF8290), R.string.game_rules_uno),
    Game("Rommé", R.string.category_card_scoring, R.string.hint_romme, Color(0xFF8DBBFF), R.string.game_rules_romme),
    Game("Canasta", R.string.category_melds, R.string.hint_canasta, Color(0xFFFFD86F), R.string.game_rules_canasta),
    Game("Poker", R.string.category_chips, R.string.hint_poker, Color(0xFF84D99C), R.string.game_rules_poker),
    Game("Eigenes Spiel", R.string.category_free, R.string.hint_custom, Color(0xFFD4D2C9), R.string.game_rules_custom)
)

private val extraGames = listOf(
    Game("Skull King", R.string.category_bid, R.string.hint_skull_king, Color(0xFF20231F), R.string.game_rules_skull_king),
    Game("Bridge", R.string.category_tricks, R.string.hint_bridge, Color(0xFF84D99C), R.string.game_rules_bridge),
    Game("Elfer raus!", R.string.category_lay_cards, R.string.hint_remaining_penalty, Color(0xFFFFBE83), R.string.game_rules_elfer),
    Game("Schwarzer Peter", R.string.category_pairs, R.string.hint_loser, Color(0xFF20231F), R.string.game_rules_old_maid),
    Game("Mau-Mau", R.string.category_discard, R.string.hint_remaining_penalty, Color(0xFFFF8290), R.string.game_rules_mau),
    Game("Mau-Mau Extreme", R.string.category_discard, R.string.hint_win_three, Color(0xFFFF8290), R.string.game_rules_mau_extreme),
    Game("Level 8", R.string.category_levels, R.string.hint_level, Color(0xFFC9A7FF), R.string.game_rules_level8),
    Game("Level 8 Master", R.string.category_levels, R.string.hint_level, Color(0xFFC9A7FF), R.string.game_rules_level8_master),
    Game("Phase 10 · Mattel", R.string.category_phases, R.string.hint_phase, Color(0xFF8DBBFF), R.string.game_rules_phase10),
    Game("Skip-Bo", R.string.category_pile, R.string.hint_to_target, Color(0xFFFFBE83), R.string.game_rules_skipbo),
    Game("UNO Flip", R.string.category_discard, R.string.hint_flip, Color(0xFFFF8290), R.string.game_rules_flip),
    Game("UNO All Wild", R.string.category_discard, R.string.hint_winner_cards, Color(0xFFFF8290)),
    Game("UNO Flex", R.string.category_discard, R.string.hint_uno_points, Color(0xFFFF8290), R.string.game_rules_flex),
    Game("UNO No Mercy", R.string.category_discard, R.string.hint_mercy, Color(0xFFFF8290), R.string.game_rules_no_mercy),
    Game("UNO Party", R.string.category_discard, R.string.hint_group, Color(0xFFFF8290), R.string.game_rules_party),
    Game("UNO Teams", R.string.category_team, R.string.hint_team_points, Color(0xFFFF8290), R.string.game_rules_teams),
    Game("UNO Zero", R.string.category_card_points, R.string.hint_low_wins, Color(0xFFFF8290), R.string.game_rules_zero),
    Game("UNO Spin", R.string.category_discard, R.string.hint_spin, Color(0xFFFF8290), R.string.game_rules_spin),
    Game("UNO Duo", R.string.category_two, R.string.hint_two_players, Color(0xFFFF8290)),
    Game("Liar's UNO", R.string.category_bluff, R.string.hint_round_penalties, Color(0xFFFF8290), R.string.game_rules_liars),
    Game("O'NO 99", R.string.category_penalty, R.string.hint_lives, Color(0xFFC9A7FF)),
    Game("Kuhhandel", R.string.category_auction, R.string.hint_animals, Color(0xFF8FD9D2), R.string.game_rules_kuhhandel),
    Game("That's not a hat", R.string.category_memory, R.string.hint_mistakes, Color(0xFFFFBE83), R.string.game_rules_hat),
    Game("Werwölfe", R.string.category_party, R.string.hint_manual_win, Color(0xFFC9A7FF)),
    Game("Supertrumpf", R.string.category_trumps, R.string.hint_cards_won, Color(0xFF84D99C)),
    Game("Quartett", R.string.category_quartets, R.string.hint_complete_sets, Color(0xFF84D99C), R.string.game_rules_quartet),
    Game("Pokémon Quartett", R.string.category_quartets, R.string.hint_quartets, Color(0xFF84D99C)),
    Game("Paw Patrol Quartett", R.string.category_quartets, R.string.hint_quartets, Color(0xFF84D99C)),
    Game("Schwarzer Peter: Kaminkehrer", R.string.category_pairs, R.string.hint_old_maid, Color(0xFF20231F)),
    Game("Elfer raus! Junior", R.string.category_lay_cards, R.string.hint_remaining_penalty, Color(0xFFFFBE83), R.string.game_rules_elfer_junior),
    Game("Schoko Hexe", R.string.category_collect, R.string.hint_ingredients, Color(0xFFFF8290), R.string.game_rules_chocolate),
    Game("Minecraft: Explorers", R.string.category_collectible, R.string.hint_sets_points, Color(0xFF84D99C)),
    Game("Last One Laughing", R.string.category_party, R.string.hint_wins_penalties, Color(0xFFC9A7FF)),
    Game("Labyrinth Kartenspiel", R.string.category_paths, R.string.hint_tasks, Color(0xFFFFBE83)),
    Game("Dumm gelaufen!", R.string.category_card_scoring, R.string.hint_three_tasks, Color(0xFFFFD86F), R.string.game_rules_bad_luck),
    Game("Vision", R.string.category_patterns, R.string.hint_goals, Color(0xFFC9A7FF)),
    Game("UNO Junior", R.string.category_discard, R.string.hint_junior_round, Color(0xFFFF8290)),
    Game("UNO Junior · Bluey", R.string.category_discard, R.string.hint_uno_junior, Color(0xFFFF8290)),
    Game("UNO Junior · Spidey", R.string.category_discard, R.string.hint_uno_junior, Color(0xFFFF8290)),
    Game("UNO Junior · Gabby's Dollhouse", R.string.category_discard, R.string.hint_uno_junior, Color(0xFFFF8290)),
    Game("UNO · One Piece", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO · Der Herr der Ringe", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO · Wednesday", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO · K-Pop Demon Hunters", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO · Jurassic World", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO · Formula 1", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO · Super Mario", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO · Masters of the Universe", R.string.category_discard, R.string.hint_uno_basic, Color(0xFFFF8290)),
    Game("UNO Braille", R.string.category_discard, R.string.hint_braille, Color(0xFFFF8290)),
    Game("UNO Championship", R.string.category_tournament, R.string.hint_tournament, Color(0xFFFF8290)),
    Game("UNO Elite Formula 1", R.string.category_discard, R.string.hint_elite, Color(0xFFFF8290)),
    Game("UNO 80th / Gold / Deluxe", R.string.category_discard, R.string.hint_classic_uno, Color(0xFFFF8290)),
    Game("Skip-Bo Junior", R.string.category_pile, R.string.hint_junior_round, Color(0xFFFFBE83)),
    Game("UNO Motiv-Edition", R.string.category_uno_variants, R.string.hint_themed, Color(0xFFFF8290), R.string.game_rules_uno_themed)
)

private data class RuleSummary(val url: String, @param:StringRes @get:StringRes val text: Int)

private val ruleSummaries = mapOf(
    "UNO Standard" to RuleSummary("spiel/uno/", R.string.summary_uno),
    "UNO Flip" to RuleSummary("kartenspiel/uno-flip/", R.string.summary_flip),
    "UNO Spin" to RuleSummary("spiel/uno-spin/", R.string.summary_spin),
    "UNO No Mercy" to RuleSummary("spiel/uno-no-mercy/", R.string.summary_no_mercy),
    "Mau-Mau" to RuleSummary("kinderspiele/mau-mau/", R.string.summary_mau),
    "Mau-Mau Extreme" to RuleSummary("https://www.brettspielversand.de/mediafiles/spieleanleitungen/Ravensburger/05-0053_maumauextreme_anleitung.pdf", R.string.summary_mau_extreme),
    "Elfer raus!" to RuleSummary("spiel/elfer-raus/", R.string.summary_elfer),
    "Elfer raus! Junior" to RuleSummary("kinderspiele/elfer-junior-raus/", R.string.summary_elfer_junior),
    "Phase 10 · Mattel" to RuleSummary("spiel/phase-10/", R.string.summary_phase10),
    "Skip-Bo" to RuleSummary("spiel/skip-bo/", R.string.summary_skipbo),
    "Wizard" to RuleSummary("kartenspiel/wizard/", R.string.summary_wizard),
    "Skat" to RuleSummary("spiel/skat/", R.string.summary_skat),
    "Doppelkopf" to RuleSummary("kartenspiel/doppelkopf/", R.string.summary_doppelkopf),
    "Rommé" to RuleSummary("spiel/romme/", R.string.summary_romme),
    "Canasta" to RuleSummary("spiel/canasta/", R.string.summary_canasta),
    "Bridge" to RuleSummary("kartenspiel/bridge/", R.string.summary_bridge),
    "Poker" to RuleSummary("gluecksspiel/poker-spielregeln/", R.string.summary_poker),
    "Schwarzer Peter" to RuleSummary("kartenspiel/schwarzer-peter/", R.string.summary_old_maid),
    "Quartett" to RuleSummary("kartenspiel/quartett/", R.string.summary_quartet),
    "Supertrumpf" to RuleSummary("kartenspiel/quartett/", R.string.summary_trumps),
    "Dumm gelaufen!" to RuleSummary("spiel/dumm-gelaufen/", R.string.summary_bad_luck),
    "Schoko Hexe" to RuleSummary("spiel/schoko-hexe/", R.string.summary_chocolate),
    "Werwölfe" to RuleSummary("partyspiele/werwolf/", R.string.summary_werewolves)
)

private val ink = Color(0xFF20231F)
private val paper = Color(0xFFF4F2EA)
private val muted = Color(0xFF77796F)

private fun readPlayerNames(preferences: SharedPreferences, key: String, fallback: List<String>): List<String> {
    val storedNames = preferences.getString(key, null) ?: return fallback
    val names = org.json.JSONArray(storedNames)
    return List(names.length()) { names.getString(it) }.filter(String::isNotBlank)
}

private fun savePlayerNames(preferences: SharedPreferences, key: String, names: List<String>) {
    val storedNames = org.json.JSONArray()
    names.forEach(storedNames::put)
    preferences.edit().putString(key, storedNames.toString()).apply()
}

internal fun <T> moveItem(items: List<T>, fromIndex: Int, toIndex: Int): List<T> {
    require(fromIndex in items.indices && toIndex in items.indices)
    return items.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
}

internal fun rememberRecentPlayer(recentNames: List<String>, playerName: String): List<String> =
    (listOf(playerName) + recentNames.filterNot { it.equals(playerName, ignoreCase = true) }).take(MAX_RECENT_PLAYERS)

@StringRes
private fun gameNameResource(name: String): Int? = when (name) {
    "Eigenes Spiel" -> R.string.name_custom
    "Rommé" -> R.string.name_rummy
    "Quartett" -> R.string.name_quartet
    "Pokémon Quartett" -> R.string.name_pokemon_quartet
    "Paw Patrol Quartett" -> R.string.name_paw_patrol_quartet
    "Schwarzer Peter" -> R.string.name_old_maid
    "Schwarzer Peter: Kaminkehrer" -> R.string.name_old_maid_chimney
    "Werwölfe" -> R.string.name_werewolves
    "Supertrumpf" -> R.string.name_super_trumps
    "Labyrinth Kartenspiel" -> R.string.name_labyrinth
    "UNO · Der Herr der Ringe" -> R.string.name_lord_of_rings
    "UNO Motiv-Edition" -> R.string.name_uno_themed
    else -> null
}

@Composable
private fun displayGameName(name: String): String {
    val resource = gameNameResource(name)
    return if (resource == null) name else stringResource(resource)
}

@Composable
private fun scoreString(@PluralsRes resource: Int, score: Int): String {
    val quantity = kotlin.math.abs(score.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    return pluralStringResource(resource, quantity, score)
}

private fun CardRoundError.stringResourceId(): Int = when (this) {
    CardRoundError.INVALID_INPUT -> R.string.error_invalid_input
    CardRoundError.NO_ACTIVE_PLAYER -> R.string.error_no_active_player
    CardRoundError.KNOCKOUT_BELOW_THRESHOLD -> R.string.error_knockout_below_threshold
    CardRoundError.ACTIVE_ABOVE_THRESHOLD -> R.string.error_active_above_threshold
    CardRoundError.MISSING_COUNTS -> R.string.error_missing_counts
    CardRoundError.NO_MERCY_WINNER -> R.string.error_no_mercy_winner
    CardRoundError.UNIQUE_LOWEST_HAND -> R.string.error_unique_lowest_hand
    CardRoundError.MISSING_OPPONENT_POINTS -> R.string.error_missing_opponent_points
    CardRoundError.INVALID_MAU_COUNTS -> R.string.error_invalid_mau_counts
    CardRoundError.MAU_EMPTY_HAND -> R.string.error_mau_empty_hand
    CardRoundError.MAU_UNIQUE_LOWEST -> R.string.error_mau_unique_lowest
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ScoreApp() }
    }
}

@Composable
private fun ScoreApp() {
    val context = LocalContext.current
    val playerPreferences = remember { context.getSharedPreferences(TABLE_PREFERENCES, android.content.Context.MODE_PRIVATE) }
    val savedPlayerNames = remember { readPlayerNames(playerPreferences, TABLE_PLAYERS_KEY, listOf("Alex", "Sam", "Mika")) }
    val initialRecentPlayerNames = remember {
        val savedNames = if (playerPreferences.contains(RECENT_PLAYERS_KEY)) {
            readPlayerNames(playerPreferences, RECENT_PLAYERS_KEY, savedPlayerNames)
        } else {
            savedPlayerNames
        }
        savedNames.take(MAX_RECENT_PLAYERS).also {
            savePlayerNames(playerPreferences, RECENT_PLAYERS_KEY, it)
        }
    }
    var selected by remember { mutableStateOf<Game?>(null) }
    var pendingGame by remember { mutableStateOf<Game?>(null) }
    var selectedFamily by remember { mutableStateOf<String?>(null) }
    var unoScoringRule by remember { mutableStateOf(UnoScoringRule.MATTEL) }
    var mauMauRule by remember { mutableStateOf(MauMauRule.FEWEST_CARDS) }
    var freeScoringRule by remember { mutableStateOf(FreeScoringRule.TARGET) }
    var targetText by remember { mutableStateOf("500") }
    var target by remember { mutableIntStateOf(500) }
    var resetPrompt by remember { mutableStateOf(false) }
    var players by remember { mutableStateOf(savedPlayerNames.map { Player(it, 0) }) }
    var recentPlayerNames by remember { mutableStateOf(initialRecentPlayerNames) }
    var newName by remember { mutableStateOf("") }
    var scores by remember { mutableStateOf(List(savedPlayerNames.size) { "" }) }
    var remainingCards by remember { mutableStateOf(List(savedPlayerNames.size) { "" }) }
    var handCardPoints by remember { mutableStateOf(List(savedPlayerNames.size) { "" }) }
    var unoTeamsByPlayer by remember { mutableStateOf(List<Int?>(savedPlayerNames.size) { null }) }
    var unoTeamRoundHistory by remember { mutableStateOf(emptyList<UnoTeamRound>()) }
    var completedPhases by remember { mutableStateOf(List(savedPlayerNames.size) { 0 }) }
    var phaseAchieved by remember { mutableStateOf(List(savedPlayerNames.size) { false }) }
    var openTeamFor by remember { mutableIntStateOf(-1) }
    var cardRoundError by remember { mutableStateOf("") }
    var noMercyKnockouts by remember { mutableStateOf(emptySet<Int>()) }
    var round by remember { mutableIntStateOf(1) }
    var tab by remember { mutableStateOf("Spiele") }
    var showRules by remember { mutableStateOf(false) }
    var sourceError by remember { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current
    val catalog = games + extraGames
    val families = catalog.groupBy { it.family }.toList().sortedBy { (name) ->
        gameNameResource(name)?.let { context.getString(it) } ?: name
    }
    fun prepareGame(game: Game) {
        pendingGame = game
        if (game.family == "UNO") unoScoringRule = UnoScoringRule.MATTEL
        mauMauRule = when (game.name) {
            "Mau-Mau Extreme" -> MauMauRule.OFFICIAL_EXTREME
            "Mau-Mau" -> MauMauRule.SITE_PENALTIES
            else -> MauMauRule.FEWEST_CARDS
        }
        freeScoringRule = when (game.name) {
            "UNO Zero" -> FreeScoringRule.ROUNDS_LOW
            "Wizard" -> FreeScoringRule.ROUNDS_HIGH
            else -> FreeScoringRule.TARGET
        }
        targetText = when {
            game.name.contains("No Mercy") -> "1000"
            game.name == "UNO Zero" -> "1"
            game.family == "UNO" -> "500"
            game.family == "Mau-Mau" -> "3"
            game.name == "Elfer raus! Junior" -> "3"
            game.family == "Elfer raus!" -> "1"
            game.name == "Canasta" -> "5000"
            game.name == "Dumm gelaufen!" -> "3"
            game.name == "Wizard" -> (60 / players.size).toString()
            else -> "500"
        }
    }
    fun addPlayer(name: String) {
        val playerName = name.trim()
        if (playerName.isBlank()) return
        if (players.none { it.name.equals(playerName, ignoreCase = true) }) {
            players = players + Player(playerName, 0)
            savePlayerNames(playerPreferences, TABLE_PLAYERS_KEY, players.map { it.name })
            scores = scores + ""
            remainingCards = remainingCards + ""
            handCardPoints = handCardPoints + ""
            unoTeamsByPlayer = unoTeamsByPlayer + listOf(null)
            completedPhases = completedPhases + 0
            phaseAchieved = phaseAchieved + false
        }
        recentPlayerNames = rememberRecentPlayer(recentPlayerNames, playerName)
        savePlayerNames(playerPreferences, RECENT_PLAYERS_KEY, recentPlayerNames)
        newName = ""
    }
    fun removePlayer(index: Int) {
        if (index !in players.indices) return
        players = players.toMutableList().also { it.removeAt(index) }
        savePlayerNames(playerPreferences, TABLE_PLAYERS_KEY, players.map { it.name })
        scores = scores.toMutableList().also { if (index in it.indices) it.removeAt(index) }
        remainingCards = remainingCards.toMutableList().also { if (index in it.indices) it.removeAt(index) }
        handCardPoints = handCardPoints.toMutableList().also { if (index in it.indices) it.removeAt(index) }
        unoTeamsByPlayer = unoTeamsByPlayer.toMutableList().also { if (index in it.indices) it.removeAt(index) }
        completedPhases = completedPhases.toMutableList().also { if (index in it.indices) it.removeAt(index) }
        phaseAchieved = phaseAchieved.toMutableList().also { if (index in it.indices) it.removeAt(index) }
        noMercyKnockouts = noMercyKnockouts
            .filter { it != index }
            .map { if (it > index) it - 1 else it }
            .toSet()
    }
    fun movePlayer(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in players.indices || toIndex !in players.indices || fromIndex == toIndex) return
        players = moveItem(players, fromIndex, toIndex)
        scores = moveItem(scores, fromIndex, toIndex)
        remainingCards = moveItem(remainingCards, fromIndex, toIndex)
        handCardPoints = moveItem(handCardPoints, fromIndex, toIndex)
        unoTeamsByPlayer = moveItem(unoTeamsByPlayer, fromIndex, toIndex)
        completedPhases = moveItem(completedPhases, fromIndex, toIndex)
        phaseAchieved = moveItem(phaseAchieved, fromIndex, toIndex)
        noMercyKnockouts = noMercyKnockouts.map { index ->
            when {
                index == fromIndex -> toIndex
                fromIndex < toIndex && index in (fromIndex + 1)..toIndex -> index - 1
                fromIndex > toIndex && index in toIndex until fromIndex -> index + 1
                else -> index
            }
        }.toSet()
        if (openTeamFor == fromIndex) {
            openTeamFor = toIndex
        } else if (fromIndex < toIndex && openTeamFor in (fromIndex + 1)..toIndex) {
            openTeamFor--
        } else if (fromIndex > toIndex && openTeamFor in toIndex until fromIndex) {
            openTeamFor++
        }
        savePlayerNames(playerPreferences, TABLE_PLAYERS_KEY, players.map { it.name })
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = ink, background = paper, surface = Color.White)) {
        val rulesGame = pendingGame ?: selected
        if (showRules && rulesGame != null) {
            val summary = ruleSummaries[rulesGame.name]
            AlertDialog(
                onDismissRequest = { showRules = false; sourceError = "" },
                title = { Text(stringResource(R.string.rules_title, displayGameName(rulesGame.name))) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(summary?.text ?: rulesGame.rules))
                        Text(stringResource(if (summary != null) R.string.rules_summary_note else R.string.rules_no_source), style = MaterialTheme.typography.bodySmall, color = muted)
                        if (summary != null) {
                            TextButton(onClick = {
                                sourceError = ""
                                try {
                                    uriHandler.openUri(if (summary.url.startsWith("https://")) summary.url else "https://www.spielregeln-spielanleitungen.de/${summary.url}")
                                } catch (_: ActivityNotFoundException) {
                                    sourceError = context.getString(R.string.source_no_browser)
                                } catch (_: IllegalArgumentException) {
                                    sourceError = context.getString(R.string.source_error)
                                }
                            }) {
                                Text(stringResource(R.string.open_rules_source))
                            }
                        }
                        if (sourceError.isNotBlank()) Text(sourceError, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = { showRules = false; sourceError = "" }) { Text(stringResource(R.string.close)) } }
            )
        }
        Surface(Modifier.fillMaxSize(), color = paper) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("CARDSCORING", style = MaterialTheme.typography.labelLarge, color = muted, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = ink)
                    }
                    Box(Modifier.size(42.dp).background(Color(0xFFE6E9DA), CircleShape), contentAlignment = Alignment.Center) { Text("♠", color = ink, style = MaterialTheme.typography.titleLarge) }
                }
                if (selected == null && pendingGame == null) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Spiele", "Tisch").forEach { label ->
                            val active = tab == label
                            Surface(onClick = { tab = label }, shape = RoundedCornerShape(30.dp), color = if (active) ink else Color.Transparent) {
                                Text(stringResource(if (label == "Spiele") R.string.tab_games else R.string.tab_table), Modifier.padding(horizontal = 18.dp, vertical = 10.dp), color = if (active) Color.White else muted, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (pendingGame != null) {
                    val game = pendingGame!!
                    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        TextButton(onClick = { pendingGame = null }) { Text(stringResource(R.string.back_to_games), color = ink) }
                        Surface(shape = RoundedCornerShape(22.dp), color = game.accent) {
                            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                                Text(stringResource(R.string.new_game), style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = .65f), fontWeight = FontWeight.Bold)
                                Text(displayGameName(game.name), style = MaterialTheme.typography.headlineMedium, color = ink, fontWeight = FontWeight.Black)
                            }
                        }
                        Text(stringResource(game.rules), color = ink)
                        OutlinedButton(onClick = { showRules = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.show_rules)) }
                        if (game.name == "UNO Zero") {
                            Text(stringResource(R.string.zero_instructions), color = muted)
                            OutlinedTextField(value = targetText, onValueChange = { targetText = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.round_count)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        } else if (game.family == "UNO") {
                            Text(
                                when {
                                    game.name == "UNO Flip" -> stringResource(R.string.uno_flip_values)
                                    game.name == "UNO All Wild" -> stringResource(R.string.uno_all_wild_values)
                                    game.name == "UNO Flex" -> stringResource(R.string.uno_flex_values)
                                    game.name == "UNO Teams" -> stringResource(R.string.uno_teams_values)
                                    game.name.contains("No Mercy") -> stringResource(R.string.uno_mercy_values)
                                    else -> stringResource(R.string.uno_classic_values)
                                },
                                color = muted
                            )
                            Text(stringResource(R.string.round_scoring_rule), style = MaterialTheme.typography.titleMedium, color = ink, fontWeight = FontWeight.Bold)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    UnoScoringRule.MATTEL to when {
                                        game.name == "UNO Teams" -> stringResource(R.string.uno_teams_official_option)
                                        game.name.contains("No Mercy") -> stringResource(R.string.uno_mercy_official_option)
                                        else -> stringResource(R.string.uno_official_option)
                                    },
                                    UnoScoringRule.FEWEST_CARDS to if (game.name == "UNO Teams") {
                                        stringResource(R.string.uno_teams_house_option)
                                    } else {
                                        stringResource(R.string.uno_house_option)
                                    }
                                ).forEach { (rule, description) ->
                                    Surface(
                                        onClick = { unoScoringRule = rule },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (unoScoringRule == rule) Color(0xFFE6E9DA) else Color.White
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            RadioButton(selected = unoScoringRule == rule, onClick = { unoScoringRule = rule })
                                            Text(description, color = ink, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                            if (game.name == "UNO Teams") {
                                Text(stringResource(R.string.uno_teams_setup_note), color = muted)
                            } else {
                                Text(stringResource(R.string.overall_target), style = MaterialTheme.typography.titleMedium, color = ink, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = targetText, onValueChange = { targetText = it.filter(Char::isDigit).take(7) }, label = { Text(stringResource(R.string.target_points)) }, suffix = { Text(stringResource(R.string.points)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Text(if (game.name.contains("No Mercy")) stringResource(R.string.mercy_overall_note) else stringResource(R.string.uno_overall_note), color = muted)
                            }
                        } else if (game.family == "Mau-Mau") {
                            if (game.name == "Mau-Mau Extreme") {
                                Text(stringResource(R.string.scoring_rule), style = MaterialTheme.typography.titleMedium, color = ink, fontWeight = FontWeight.Bold)
                                listOf(
                                    MauMauRule.OFFICIAL_EXTREME to stringResource(R.string.mau_extreme_official_option),
                                    MauMauRule.FEWEST_CARDS to stringResource(R.string.mau_house_option)
                                ).forEach { (rule, label) ->
                                    Row(Modifier.fillMaxWidth().clickable { mauMauRule = rule }, verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected = mauMauRule == rule, onClick = { mauMauRule = rule })
                                        Text(label, color = ink)
                                    }
                                }
                                Text(stringResource(R.string.mau_extreme_setup_note), color = muted)
                            } else {
                                Text(stringResource(R.string.scoring_rule), style = MaterialTheme.typography.titleMedium, color = ink, fontWeight = FontWeight.Bold)
                                listOf(
                                    MauMauRule.SITE_PENALTIES to stringResource(R.string.mau_penalty_option),
                                    MauMauRule.FEWEST_CARDS to stringResource(R.string.mau_house_option)
                                ).forEach { (rule, label) ->
                                    Row(Modifier.fillMaxWidth().clickable { mauMauRule = rule }, verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected = mauMauRule == rule, onClick = { mauMauRule = rule })
                                        Text(label, color = ink)
                                    }
                                }
                            }
                            if (mauMauRule == MauMauRule.FEWEST_CARDS) {
                                Text(stringResource(R.string.mau_house_setup_note), color = muted)
                                Text(stringResource(R.string.mau_wins_target), style = MaterialTheme.typography.titleMedium, color = ink, fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = targetText, onValueChange = { targetText = it.filter(Char::isDigit).take(2) }, label = { Text(stringResource(R.string.mau_wins_count)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            } else if (mauMauRule == MauMauRule.SITE_PENALTIES) {
                                Text(stringResource(R.string.mau_penalty_values), color = muted)
                                OutlinedTextField(value = targetText, onValueChange = { targetText = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.round_count)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            } else {
                                Text(stringResource(R.string.mau_target_chips), color = ink, fontWeight = FontWeight.Bold)
                            }
                        } else if (game.name == "Phase 10 · Mattel") {
                            Text(stringResource(R.string.phase_setup_note), color = muted)
                        } else if (game.family == "Elfer raus!") {
                            Text(stringResource(R.string.number_of_games_prompt), style = MaterialTheme.typography.titleMedium, color = ink, fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = targetText, onValueChange = { targetText = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.game_count)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        } else {
                            Text(stringResource(R.string.agreed_scoring), style = MaterialTheme.typography.titleMedium, color = ink, fontWeight = FontWeight.Bold)
                            if (game.name == "Wizard") Text(stringResource(R.string.wizard_setup_note), color = muted)
                            if (game.name == "Canasta") Text(stringResource(R.string.canasta_setup_note), color = muted)
                            listOf(
                                FreeScoringRule.TARGET to stringResource(R.string.free_target_high),
                                FreeScoringRule.ROUNDS_HIGH to stringResource(R.string.free_rounds_high),
                                FreeScoringRule.ROUNDS_LOW to stringResource(R.string.free_rounds_low)
                            ).forEach { (rule, label) ->
                                Row(Modifier.fillMaxWidth().clickable {
                                    freeScoringRule = rule
                                    targetText = if (rule == FreeScoringRule.TARGET) "500" else "1"
                                }, verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = freeScoringRule == rule, onClick = {
                                        freeScoringRule = rule
                                        targetText = if (rule == FreeScoringRule.TARGET) "500" else "1"
                                    })
                                    Text(label, color = ink)
                                }
                            }
                            OutlinedTextField(value = targetText, onValueChange = { targetText = it.filter(Char::isDigit).take(7) }, label = { Text(stringResource(if (freeScoringRule == FreeScoringRule.TARGET) R.string.target_points else R.string.round_count)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                        }
                        Button(enabled = (game.name == "Mau-Mau Extreme" && mauMauRule == MauMauRule.OFFICIAL_EXTREME) || (targetText.toIntOrNull() ?: 0) > 0, onClick = {
                            target = if (game.name == "Mau-Mau Extreme" && mauMauRule == MauMauRule.OFFICIAL_EXTREME) 3 else targetText.toInt()
                            players = players.map { it.copy(score = 0) }
                            scores = List(players.size) { "" }
                            remainingCards = List(players.size) { "" }
                            handCardPoints = List(players.size) { "" }
                            unoTeamsByPlayer = List(players.size) { null }
                            unoTeamRoundHistory = emptyList()
                            completedPhases = List(players.size) { 0 }
                            phaseAchieved = List(players.size) { false }
                            noMercyKnockouts = emptySet()
                            cardRoundError = ""
                            round = 1
                            selected = game
                            pendingGame = null
                        }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(17.dp)) { Text(stringResource(R.string.start_game), fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(12.dp))
                    }
                } else if (tab == "Spiele" && selected == null) {
                    Column(Modifier.padding(horizontal = 22.dp)) {
                        Text(stringResource(if (selectedFamily == null) R.string.choose_series else R.string.choose_variant), style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold)
                        Text(selectedFamily?.let { displayGameName(it) } ?: stringResource(R.string.game_score), style = MaterialTheme.typography.headlineSmall, color = ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text(stringResource(if (selectedFamily == null) R.string.choose_series_hint else R.string.choose_variant_hint), color = muted)
                    }
                    Spacer(Modifier.height(16.dp))
                    LazyColumn(contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (selectedFamily == null) {
                            itemsIndexed(families) { _, entry ->
                                val family = entry.first
                                val variants = entry.second
                                Surface(onClick = {
                                    if (variants.size == 1) {
                                        prepareGame(variants.single())
                                    } else {
                                        selectedFamily = family
                                    }
                                }, shape = RoundedCornerShape(20.dp), color = Color.White) {
                                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Box(Modifier.size(48.dp).background(variants.first().accent, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                                            Text(displayGameName(family).take(1), color = ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(displayGameName(family), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
                                            Text(if (variants.size == 1) stringResource(R.string.one_game) else scoreString(R.plurals.variants_count, variants.size), style = MaterialTheme.typography.bodySmall, color = muted)
                                        }
                                        Text("›", style = MaterialTheme.typography.headlineMedium, color = muted)
                                    }
                                }
                            }
                        } else {
                            item { TextButton(onClick = { selectedFamily = null }) { Text(stringResource(R.string.all_series), color = ink) } }
                            itemsIndexed(catalog.filter { it.family == selectedFamily }) { index, game ->
                            Surface(onClick = { prepareGame(game) }, shape = RoundedCornerShape(20.dp), color = Color.White) {
                                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Box(Modifier.size(48.dp).background(game.accent, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                                        Text(listOf("7", "✦", "♣", "♠", "●", "▤", "♧", "♦", "+")[index % 9], color = ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(displayGameName(game.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
                                        Text(stringResource(game.hint), style = MaterialTheme.typography.bodySmall, color = muted)
                                    }
                                    Text("›", style = MaterialTheme.typography.headlineMedium, color = muted)
                                }
                            }
                        }
                        }
                    }
                } else if (tab == "Tisch") {
                    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.your_table), style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.players), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ink)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(newName, { newName = it }, label = { Text(stringResource(R.string.add_name)) }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(onClick = { addPlayer(newName) }, shape = RoundedCornerShape(14.dp)) {
                                Text("+", Modifier.semantics { contentDescription = context.getString(R.string.add_player) })
                            }
                        }
                        if (recentPlayerNames.isNotEmpty()) {
                            Text(stringResource(R.string.recent_players), style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(recentPlayerNames) { _, name ->
                                    if (players.none { it.name.equals(name, ignoreCase = true) }) {
                                        AssistChip(onClick = { addPlayer(name) }, label = { Text(name) })
                                    }
                                }
                            }
                        }
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(players) { index, player ->
                                Surface(shape = RoundedCornerShape(16.dp), color = Color.White) {
                                    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "${index + 1}.  ${player.name}",
                                            Modifier.weight(1f),
                                            fontWeight = FontWeight.SemiBold,
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(stringResource(R.string.points_short, player.score), color = muted)
                                        IconButton(enabled = index > 0, onClick = { movePlayer(index, index - 1) }) {
                                            Text("↑", Modifier.semantics {
                                                contentDescription = context.getString(R.string.move_player_up, player.name)
                                            }, color = muted)
                                        }
                                        IconButton(enabled = index < players.lastIndex, onClick = { movePlayer(index, index + 1) }) {
                                            Text("↓", Modifier.semantics {
                                                contentDescription = context.getString(R.string.move_player_down, player.name)
                                            }, color = muted)
                                        }
                                        IconButton(enabled = players.size > 1, onClick = { removePlayer(index) }) {
                                            Text("−", Modifier.semantics {
                                                contentDescription = context.getString(R.string.remove_player, player.name)
                                            }, color = muted, style = MaterialTheme.typography.titleLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selected != null) {
                    val game = selected!!
                    val isUno = game.family == "UNO" && game.name != "UNO Zero"
                    val isUnoTeams = game.name == "UNO Teams"
                    val isNoMercy = game.name.contains("No Mercy")
                    val isMauMau = game.family == "Mau-Mau"
                    val officialExtreme = game.name == "Mau-Mau Extreme" && mauMauRule == MauMauRule.OFFICIAL_EXTREME
                    val isElfer = game.family == "Elfer raus!"
                    val isPhaseTen = game.name == "Phase 10 · Mattel"
                    val isMauPenalties = isMauMau && mauMauRule == MauMauRule.SITE_PENALTIES
                    val lowerScoreWins = isElfer || isPhaseTen || isMauPenalties || (!isUno && !isMauMau && freeScoringRule == FreeScoringRule.ROUNDS_LOW)
                    val finished = when {
                        isUnoTeams -> false
                        isPhaseTen -> completedPhases.any { it == 10 }
                        isElfer || isMauPenalties || (!isUno && !isMauMau && freeScoringRule != FreeScoringRule.TARGET) -> round > target
                        else -> players.any { it.score >= target }
                    }
                    if (resetPrompt) {
                        AlertDialog(onDismissRequest = { resetPrompt = false }, title = { Text(stringResource(R.string.reset_title)) }, text = { Text(stringResource(R.string.reset_description)) }, confirmButton = {
                            TextButton(onClick = {
                                players = players.map { it.copy(score = 0) }
                                scores = List(players.size) { "" }
                                remainingCards = List(players.size) { "" }
                                handCardPoints = List(players.size) { "" }
                                unoTeamsByPlayer = List(players.size) { null }
                                unoTeamRoundHistory = emptyList()
                                completedPhases = List(players.size) { 0 }
                                phaseAchieved = List(players.size) { false }
                                noMercyKnockouts = emptySet()
                                cardRoundError = ""
                                round = 1
                                selected = null
                                pendingGame = null
                                tab = "Spiele"
                                resetPrompt = false
                            }) { Text(stringResource(R.string.reset)) }
                        }, dismissButton = { TextButton(onClick = { resetPrompt = false }) { Text(stringResource(R.string.cancel)) } })
                    }
                    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(displayGameName(game.name), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink, maxLines = 2)
                            TextButton(onClick = { showRules = true }) { Text(stringResource(R.string.rules), color = ink) }
                            Text(if (finished) stringResource(R.string.finished) else stringResource(R.string.round_number, round), style = MaterialTheme.typography.labelLarge, color = muted, fontWeight = FontWeight.Bold)
                        }
                        Surface(shape = RoundedCornerShape(22.dp), color = game.accent) {
                            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                Text(stringResource(game.category), style = MaterialTheme.typography.labelMedium, color = ink.copy(alpha = .65f), fontWeight = FontWeight.Bold)
                                Text(displayGameName(game.name), style = MaterialTheme.typography.headlineMedium, color = ink, fontWeight = FontWeight.Black)
                            }
                        }
                        if (finished) {
                            val ranking = when {
                                isPhaseTen -> players.indices.sortedWith(compareByDescending<Int> { completedPhases[it] }.thenBy { players[it].score })
                                lowerScoreWins -> players.indices.sortedBy { players[it].score }
                                else -> players.indices.sortedByDescending { players[it].score }
                            }
                            val winnerIndices = if (isPhaseTen) phaseTenWinners(completedPhases, players.map { it.score }) else {
                                val best = winningScore(players.map { it.score }, lowerScoreWins)
                                ranking.filter { players[it].score == best }
                            }
                            val winnerScore = players[winnerIndices.first()].score
                            val winners = winnerIndices.map { players[it] }
                            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFE6E9DA)) {
                                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                                    Text(stringResource(if (winners.size > 1) R.string.shared_victory else R.string.winner), style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold)
                                    Text(winners.joinToString(" & ") { it.name }, style = MaterialTheme.typography.headlineSmall, color = ink, fontWeight = FontWeight.Black)
                                    Text(scoreString(if (isElfer || isPhaseTen || isMauPenalties) R.plurals.score_penalties else if (officialExtreme) R.plurals.score_chips else R.plurals.score_points, winnerScore), color = muted)
                                }
                            }
                            Text(stringResource(R.string.rankings), style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold)
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(ranking) { _, rankedIndex ->
                                    val ranked = players[rankedIndex]
                                    Surface(shape = RoundedCornerShape(17.dp), color = Color.White) {
                                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            val place = ranking.indexOfFirst { players[it].score == ranked.score && (!isPhaseTen || completedPhases[it] == completedPhases[rankedIndex]) } + 1
                                            Text("$place.  ${ranked.name}", fontWeight = FontWeight.Bold, color = ink)
                                            Text(
                                                when {
                                                    isPhaseTen -> stringResource(R.string.phase_score, completedPhases[rankedIndex], ranked.score)
                                                    isElfer || isMauPenalties -> scoreString(R.plurals.score_penalties, ranked.score)
                                                    officialExtreme -> scoreString(R.plurals.score_chips, ranked.score)
                                                    else -> stringResource(R.string.points_short, ranked.score)
                                                },
                                                color = muted
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (isUno) {
                                val teamOptions = (1..players.size / 2).toList()
                                Text(
                                    if (isUnoTeams) stringResource(R.string.team_round_heading, round) else stringResource(R.string.card_round_target, target),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = muted,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    when {
                                        isUnoTeams && unoScoringRule == UnoScoringRule.MATTEL -> stringResource(R.string.uno_teams_round_official)
                                        isUnoTeams -> stringResource(R.string.uno_teams_round_house)
                                        isNoMercy && unoScoringRule == UnoScoringRule.MATTEL -> stringResource(R.string.uno_mercy_round_official)
                                        isNoMercy -> stringResource(R.string.uno_mercy_round_house)
                                        unoScoringRule == UnoScoringRule.MATTEL -> stringResource(R.string.uno_round_official)
                                        else -> stringResource(R.string.uno_round_house)
                                    },
                                    color = muted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (isUnoTeams) {
                                    Text(stringResource(R.string.uno_teams_round_note), color = muted, style = MaterialTheme.typography.bodySmall)
                                }
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (isUnoTeams && unoTeamRoundHistory.isNotEmpty()) {
                                        item {
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Text(stringResource(R.string.previous_rounds), style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold)
                                                unoTeamRoundHistory.forEach { result ->
                                                    Text(stringResource(R.string.round_history_entry, result.number, result.team, scoreString(R.plurals.score_points, result.points)), color = ink, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                    itemsIndexed(players) { i, player ->
                                        Surface(shape = RoundedCornerShape(17.dp), color = Color.White) {
                                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(if (isUnoTeams) player.name else stringResource(R.string.player_total, player.name, player.score), fontWeight = FontWeight.Bold, color = ink)
                                                    if (isUnoTeams) {
                                                        val teamLabel = unoTeamsByPlayer.getOrNull(i)?.let { stringResource(R.string.team_number, it) } ?: stringResource(R.string.choose_team)
                                                        val chooseTeamLabel = stringResource(R.string.choose_team)
                                                        Box {
                                                            OutlinedTextField(
                                                                value = teamLabel,
                                                                onValueChange = {},
                                                                readOnly = true,
                                                                label = { Text(stringResource(R.string.team)) },
                                                                modifier = Modifier.fillMaxWidth(),
                                                                singleLine = true
                                                            )
                                                            Box(Modifier.matchParentSize().clickable(onClickLabel = chooseTeamLabel) { openTeamFor = i }.semantics { contentDescription = teamLabel })
                                                            DropdownMenu(expanded = openTeamFor == i, onDismissRequest = { openTeamFor = -1 }) {
                                                                teamOptions.forEach { team ->
                                                                    DropdownMenuItem(
                                                                        text = { Text(stringResource(R.string.team_number, team)) },
                                                                        onClick = {
                                                                            unoTeamsByPlayer = unoTeamsByPlayer.toMutableList().also { it[i] = team }
                                                                            openTeamFor = -1
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (isNoMercy) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Checkbox(
                                                                checked = i in noMercyKnockouts,
                                                                onCheckedChange = { checked ->
                                                                    noMercyKnockouts = if (checked) noMercyKnockouts + i else noMercyKnockouts - i
                                                                    if (checked) handCardPoints = handCardPoints.toMutableList().also { it[i] = "" }
                                                                }
                                                            )
                                                            Text(stringResource(R.string.mercy_eliminated), color = muted, style = MaterialTheme.typography.bodySmall)
                                                        }
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        OutlinedTextField(value = remainingCards.getOrElse(i) { "" }, onValueChange = { value -> remainingCards = remainingCards.toMutableList().also { it[i] = value.filter(Char::isDigit).take(3) } }, label = { Text(stringResource(R.string.cards_remaining)) }, singleLine = true, modifier = Modifier.weight(1f))
                                                        if (!isNoMercy || i !in noMercyKnockouts) {
                                                            OutlinedTextField(value = handCardPoints.getOrElse(i) { "" }, onValueChange = { value -> handCardPoints = handCardPoints.toMutableList().also { it[i] = value.filter(Char::isDigit).take(4) } }, label = { Text(stringResource(R.string.hand_points)) }, singleLine = true, modifier = Modifier.weight(1f))
                                                        } else {
                                                            Text(stringResource(R.string.mercy_no_hand_points), color = muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).align(Alignment.CenterVertically))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (cardRoundError.isNotBlank()) Text(cardRoundError, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    if (isUnoTeams) {
                                        val counts = remainingCards.map { it.toIntOrNull() }
                                        val points = handCardPoints.map { it.toIntOrNull() }
                                        val assignments = players.indices.map { unoTeamsByPlayer.getOrNull(it) }
                                        val teamGroups = players.indices.groupBy { assignments[it] }
                                        val validTeamAssignment = players.size >= 4 &&
                                            players.size % 2 == 0 &&
                                            assignments.all { it != null && it in teamOptions } &&
                                            teamGroups.size == teamOptions.size &&
                                            teamGroups.values.all { it.size == 2 }
                                        val winnerTeams = if (!validTeamAssignment || counts.any { it == null }) {
                                            emptyList()
                                        } else if (unoScoringRule == UnoScoringRule.MATTEL) {
                                            teamGroups.filterValues { members -> members.all { counts[it] == 0 } }.keys.toList()
                                        } else {
                                            val totals = teamGroups.mapValues { (_, members) -> members.sumOf { counts[it] ?: 0 } }
                                            val minimumCards = totals.values.minOrNull()
                                            totals.filterValues { it == minimumCards }.keys.toList()
                                        }
                                        if (!validTeamAssignment || counts.any { it == null } || points.any { it == null } || winnerTeams.size != 1) {
                                            cardRoundError = when {
                                                players.size < 4 || players.size % 2 != 0 -> context.getString(R.string.team_error_player_count)
                                                !validTeamAssignment -> context.getString(R.string.team_error_assignments)
                                                counts.any { it == null } || points.any { it == null } -> context.getString(R.string.team_error_missing_cards)
                                                unoScoringRule == UnoScoringRule.MATTEL -> context.getString(R.string.team_error_official_winner)
                                                else -> context.getString(R.string.team_error_house_winner)
                                            }
                                        } else {
                                            val winningTeam = winnerTeams.single()
                                            val winningPlayers = teamGroups.getValue(winningTeam)
                                            val teamName = winningPlayers.joinToString(" & ") { players[it].name }
                                            val winnerPoints = players.indices
                                                .filter { it !in winningPlayers }
                                                .mapNotNull { points[it] }
                                                .sum()
                                            unoTeamRoundHistory = unoTeamRoundHistory + UnoTeamRound(round, teamName, winnerPoints)
                                            unoTeamsByPlayer = List(players.size) { null }
                                            remainingCards = List(players.size) { "" }
                                            handCardPoints = List(players.size) { "" }
                                            cardRoundError = ""
                                            round++
                                        }
                                    } else {
                                    when (val result = scoreCardRound(
                                        remainingCards.map { it.toIntOrNull() },
                                        handCardPoints.map { it.toIntOrNull() },
                                        if (isNoMercy) noMercyKnockouts else emptySet(),
                                        isNoMercy,
                                        unoScoringRule == UnoScoringRule.FEWEST_CARDS
                                    )) {
                                        is CardRoundResult.Error -> cardRoundError = context.getString(result.reason.stringResourceId())
                                        is CardRoundResult.Success -> {
                                        players = players.mapIndexed { i, player ->
                                            player.copy(score = if (i == result.winner) player.score + result.points else player.score)
                                        }
                                        remainingCards = List(players.size) { "" }
                                        handCardPoints = List(players.size) { "" }
                                        noMercyKnockouts = emptySet()
                                        cardRoundError = ""
                                        round++
                                        }
                                    }
                                    }
                                }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(17.dp)) {
                                    Text(stringResource(if (isUnoTeams) R.string.save_team_round else R.string.score_uno_round), fontWeight = FontWeight.Bold)
                                }
                            } else if (isMauMau && !isMauPenalties) {
                                Text(stringResource(if (officialExtreme) R.string.cards_target_chips else R.string.cards_target_wins, target), style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold)
                                Text(if (officialExtreme) stringResource(R.string.mau_round_official) else stringResource(R.string.mau_round_house), color = muted, style = MaterialTheme.typography.bodySmall)
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    itemsIndexed(players) { i, player ->
                                        Surface(shape = RoundedCornerShape(17.dp), color = Color.White) {
                                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(player.name, fontWeight = FontWeight.Bold, color = ink)
                                                    Text(scoreString(if (officialExtreme) R.plurals.score_chips else R.plurals.score_round_wins, player.score), style = MaterialTheme.typography.bodySmall, color = muted)
                                                }
                                                OutlinedTextField(value = remainingCards.getOrElse(i) { "" }, onValueChange = { value -> remainingCards = remainingCards.toMutableList().also { it[i] = value.filter(Char::isDigit).take(2) } }, label = { Text(stringResource(R.string.cards_remaining)) }, singleLine = true, modifier = Modifier.width(132.dp))
                                            }
                                        }
                                    }
                                }
                                if (cardRoundError.isNotBlank()) Text(cardRoundError, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                                Button(onClick = {
                                    when (val result = scoreMauMauRound(remainingCards.map { it.toIntOrNull() }, officialExtreme)) {
                                        is CardRoundResult.Error -> cardRoundError = context.getString(result.reason.stringResourceId())
                                        is CardRoundResult.Success -> {
                                            players = players.mapIndexed { i, player -> if (i == result.winner) player.copy(score = player.score + result.points) else player }
                                            remainingCards = List(players.size) { "" }
                                            cardRoundError = ""
                                            round++
                                        }
                                    }
                                }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(17.dp)) { Text(stringResource(R.string.score_mau_round), fontWeight = FontWeight.Bold) }
                            } else {
                            Text(
                                when {
                                    isElfer -> stringResource(R.string.penalty_game_progress, round, target)
                                    isPhaseTen -> stringResource(R.string.phase_penalty_round, round)
                                    isMauPenalties -> stringResource(R.string.penalty_round_progress, round, target)
                                    freeScoringRule == FreeScoringRule.TARGET -> stringResource(R.string.points_target, target)
                                    else -> stringResource(R.string.points_round_progress, round, target)
                                },
                                style = MaterialTheme.typography.labelMedium, color = muted, fontWeight = FontWeight.Bold
                            )
                            if (isElfer || isPhaseTen || isMauPenalties) Text(stringResource(R.string.penalty_round_note), color = muted, style = MaterialTheme.typography.bodySmall)
                            if (isPhaseTen) Text(stringResource(R.string.phase_round_note), color = muted, style = MaterialTheme.typography.bodySmall)
                            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                itemsIndexed(players) { i, player ->
                                    Surface(shape = RoundedCornerShape(17.dp), color = Color.White) {
                                        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(player.name, fontWeight = FontWeight.Bold, color = ink)
                                                    Text(stringResource(R.string.total_score, if (isElfer || isPhaseTen || isMauPenalties) scoreString(R.plurals.score_penalties, player.score) else stringResource(R.string.points_short, player.score)), style = MaterialTheme.typography.bodySmall, color = muted)
                                                }
                                                OutlinedTextField(value = scores.getOrElse(i) { "" }, onValueChange = { value -> scores = scores.toMutableList().also { it[i] = if (isElfer || isPhaseTen || isMauPenalties) value.filter(Char::isDigit).take(4) else value.filter { c -> c.isDigit() || c == '-' }.take(8) } }, label = { Text(stringResource(R.string.points)) }, singleLine = true, modifier = Modifier.width(112.dp))
                                            }
                                            if (isPhaseTen) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Checkbox(checked = phaseAchieved[i], onCheckedChange = { checked -> phaseAchieved = phaseAchieved.toMutableList().also { it[i] = checked } })
                                                    Text(stringResource(R.string.phase_laid, completedPhases[i] + 1), color = ink, style = MaterialTheme.typography.bodySmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (cardRoundError.isNotBlank()) Text(cardRoundError, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall)
                            Button(onClick = {
                                val points = scores.map { it.toIntOrNull() }
                                val penaltyRound = isElfer || isPhaseTen || isMauPenalties
                                if (points.size != players.size || points.any { it == null } || (penaltyRound && !validRoundPenaltyPoints(points)) || (isPhaseTen && !validPhaseTenRound(points, phaseAchieved))) {
                                    cardRoundError = when {
                                        isPhaseTen && validRoundPenaltyPoints(points) -> context.getString(R.string.phase_error_winner)
                                        penaltyRound -> context.getString(R.string.penalty_error_input)
                                        else -> context.getString(R.string.points_error_input)
                                    }
                                } else {
                                    players = players.mapIndexed { i, player -> player.copy(score = player.score + points[i]!!) }
                                    if (isPhaseTen) {
                                        completedPhases = completedPhases.mapIndexed { i, phase -> if (phaseAchieved[i]) phase + 1 else phase }
                                        phaseAchieved = List(players.size) { false }
                                    }
                                    scores = List(players.size) { "" }
                                    cardRoundError = ""
                                    round++
                                }
                            }, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(17.dp)) { Text(stringResource(R.string.save_round), fontWeight = FontWeight.Bold) }
                            if (!isElfer && !isPhaseTen && !isMauPenalties) Text(stringResource(R.string.signed_points_note), Modifier.align(Alignment.CenterHorizontally), color = muted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        OutlinedButton(onClick = { resetPrompt = true }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(17.dp)) { Text(stringResource(R.string.reset_counter), color = ink) }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}
