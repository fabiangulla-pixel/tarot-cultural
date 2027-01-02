package com.tarotcultural.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.tarotcultural.domain.iconography.Iconography
import com.tarotcultural.domain.tiradas.TiradasLayer
import com.tarotcultural.ui.iconography.LocalIconography
import com.tarotcultural.domain.cabala.CabalaLayer
import com.tarotcultural.domain.egipto.EgiptoLayer
import com.tarotcultural.ui.cabala.CabalaScreen
import com.tarotcultural.ui.cabala.LocalCabala
import com.tarotcultural.ui.egipto.EgiptoScreen
import com.tarotcultural.ui.egipto.LocalEgipto
import com.tarotcultural.ui.jung.LocalJung
import com.tarotcultural.ui.taller.TallerScreen
import com.tarotcultural.ui.taller.TallerViewModel
import com.tarotcultural.ui.tiradas.LocalTiradas
import com.tarotcultural.ui.tiradas.TiradasScreen
import com.tarotcultural.domain.jung.JungLayer
import com.tarotcultural.domain.literatura.LiteraturaLayer
import com.tarotcultural.ui.literatura.LocalLiteratura
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarotcultural.ui.graph.ExplorerScreen
import com.tarotcultural.ui.graph.GraphViewModel
import com.tarotcultural.TarotApp
import com.tarotcultural.di.AppContainer
import com.tarotcultural.ui.carddetail.CardDetailScreen
import com.tarotcultural.ui.corpus.CorpusScreen
import com.tarotcultural.ui.narrative.NarrativeScreen
import com.tarotcultural.ui.scan.RecognitionResultScreen
import com.tarotcultural.ui.scan.ScanScreen
import com.tarotcultural.ui.home.AllCardsScreen
import com.tarotcultural.ui.home.DeckScreen
import com.tarotcultural.ui.home.DecksScreen
import com.tarotcultural.ui.home.HomeActions
import com.tarotcultural.ui.home.HomeScreen
import com.tarotcultural.ui.jung.JungScreen
import com.tarotcultural.domain.legal.LegalDoc
import com.tarotcultural.ui.legal.LegalScreen
import com.tarotcultural.domain.store.PremiumFeature
import com.tarotcultural.ui.store.LocalStoreState
import com.tarotcultural.ui.store.StoreScreen
import com.tarotcultural.ui.theme.ArcanMotion
import com.tarotcultural.ui.theme.ArcanTheme

object Routes {
    const val HOME = "home"
    const val CARDS = "cards"
    const val DECKS = "decks"
    const val DECK = "deck/{deckId}"
    const val JUNG = "jung"
    const val SPREADS = "tiradas"
    const val CABALA = "cabala?node={node}"
    const val EGYPT = "egipto?dios={dios}"
    const val WORKSHOP = "taller"
    const val LEGAL = "legal/{doc}"
    const val STORE = "completa?por={por}"
    const val SCAN = "scan"
    const val RESULTS = "results"
    const val CARD_DETAIL = "card/{cardId}"
    const val NARRATIVE = "narrative"
    const val CORPUS = "corpus"
    const val EXPLORE = "explore?node={node}"

    fun cardDetail(cardId: String) = "card/$cardId"
    fun cabala(nodeId: String? = null) =
        if (nodeId == null) "cabala" else "cabala?node=${android.net.Uri.encode(nodeId)}"
    fun egypt(god: String? = null) =
        if (god == null) "egipto" else "egipto?dios=${android.net.Uri.encode(god)}"
    fun deck(deckId: String) = "deck/$deckId"
    fun store(wanted: PremiumFeature? = null) = if (wanted == null) "completa" else "completa?por=${wanted.name}"
    fun legal(doc: LegalDoc) = "legal/${doc.id}"
    fun explore(nodeId: String? = null) =
        if (nodeId == null) "explore" else "explore?node=${android.net.Uri.encode(nodeId)}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Desde Android 15 (targetSdk 35) la app dibuja bajo las barras del sistema:
        // cada pantalla se retira de ellas (la cámara ocupa también la franja superior).
        enableEdgeToEdge(
            // Papel claro: íconos oscuros. El escáner los vuelve claros mientras está abierto.
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        val container = (application as TarotApp).container
        setContent {
            ArcanTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TarotNavHost(container)
                }
            }
        }
    }

    /** Un pago puede confirmarse o devolverse con la app cerrada: se consulta al volver. */
    override fun onResume() {
        super.onResume()
        (application as TarotApp).container.store.refresh()
    }
}

@Composable
fun TarotNavHost(container: AppContainer) {
    val navController: NavHostController = rememberNavController()
    // ViewModel compartido: la lectura (cartas reconocidas + narrativa) viaja
    // entre pantallas sin re-reconocer.
    val readingViewModel: ReadingViewModel = viewModel(
        factory = ReadingViewModel.factory(container)
    )
    val store = container.store.state.collectAsStateWithLifecycle().value
    val graphViewModel: GraphViewModel = viewModel(factory = GraphViewModel.factory(container))
    val graph = graphViewModel.graph.collectAsStateWithLifecycle().value
    val iconography by produceState<Iconography?>(null) {
        value = withContext(Dispatchers.Default) { container.iconography }
    }
    val jung by produceState<JungLayer?>(null) {
        value = withContext(Dispatchers.Default) { container.jung }
    }
    val literatura by produceState<LiteraturaLayer?>(null) {
        value = withContext(Dispatchers.Default) { container.literatura }
    }

    val cabala by produceState<CabalaLayer?>(null) {
        value = withContext(Dispatchers.Default) { container.cabala }
    }

    val egipto by produceState<EgiptoLayer?>(null) {
        value = withContext(Dispatchers.Default) { container.egipto }
    }

    val tiradas by produceState<TiradasLayer?>(null) {
        value = withContext(Dispatchers.Default) { container.tiradas }
    }

    CompositionLocalProvider(LocalStoreState provides store, LocalTiradas provides tiradas, LocalCabala provides cabala, LocalEgipto provides egipto, LocalIconography provides iconography, LocalJung provides jung, LocalLiteratura provides literatura) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = ArcanMotion.navEnter,
        exitTransition = ArcanMotion.navExit,
        popEnterTransition = ArcanMotion.navPopEnter,
        popExitTransition = ArcanMotion.navPopExit
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                HomeActions(
                    onScan = { navController.navigate(Routes.SCAN) },
                    onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                    onCards = { navController.navigate(Routes.CARDS) },
                    onDecks = { navController.navigate(Routes.DECKS) },
                    onGraph = { navController.navigate(Routes.explore()) },
                    onSpreads = { navController.navigate(Routes.SPREADS) },
                    onCabala = { navController.navigate(Routes.cabala()) },
                    onEgypt = { navController.navigate(Routes.egypt()) },
                    onJung = { navController.navigate(Routes.JUNG) },
                    onNotes = { navController.navigate(Routes.CORPUS) },
                    onWorkshop = { navController.navigate(Routes.WORKSHOP) },
                    onLegal = { navController.navigate(Routes.legal(it)) },
                    onStore = { navController.navigate(Routes.store()) }
                )
            )
        }
        composable(
            Routes.STORE,
            arguments = listOf(navArgument("por") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            val wanted = PremiumFeature.entries.firstOrNull { it.name == entry.arguments?.getString("por") }
            StoreScreen(container.store, store, onBack = { navController.popBackStack() }, wanted = wanted)
        }
        composable(Routes.LEGAL) { entry ->
            val doc = LegalDoc.byId(entry.arguments?.getString("doc")) ?: return@composable
            LegalScreen(doc = doc, onBack = { navController.popBackStack() })
        }
        composable(Routes.WORKSHOP) {
            // Su ViewModel vive con esta pantalla: al salir se liberan las imágenes.
            val app = LocalContext.current.applicationContext as android.app.Application
            val workshop: TallerViewModel = viewModel(factory = TallerViewModel.factory(app, container))
            TallerScreen(
                viewModel = workshop,
                state = workshop.state.collectAsStateWithLifecycle().value,
                graph = graph,
                onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SCAN) {
            ScanScreen(
                viewModel = readingViewModel,
                onRecognized = { navController.navigate(Routes.RESULTS) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CARDS) {
            AllCardsScreen(
                onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.DECKS) {
            DecksScreen(
                onOpenDeck = { navController.navigate(Routes.deck(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.DECK) { entry ->
            val deckId = entry.arguments?.getString("deckId") ?: return@composable
            DeckScreen(
                deckId = deckId,
                onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SPREADS) {
            TiradasScreen(
                layer = tiradas,
                onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.JUNG) {
            JungScreen(
                layer = jung,
                onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.CABALA,
            arguments = listOf(navArgument("node") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            CabalaScreen(
                layer = cabala,
                startNode = entry.arguments?.getString("node"),
                onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                onExplore = { navController.navigate(Routes.explore(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.EGYPT,
            arguments = listOf(navArgument("dios") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            EgiptoScreen(
                layer = egipto,
                startGod = entry.arguments?.getString("dios"),
                onOpenCard = { navController.navigate(Routes.cardDetail(it)) },
                onExplore = { navController.navigate(Routes.explore(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.RESULTS) {
            RecognitionResultScreen(
                viewModel = readingViewModel,
                onConfirmSingle = { cardId ->
                    navController.navigate(Routes.cardDetail(cardId))
                },
                onConfirmMultiple = { navController.navigate(Routes.NARRATIVE) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CARD_DETAIL) { backStackEntry ->
            val cardId = backStackEntry.arguments?.getString("cardId") ?: return@composable
            CardDetailScreen(
                cardId = cardId,
                viewModel = readingViewModel,
                graph = graph,
                iconography = iconography,
                onExplore = { nodeId -> navController.navigate(Routes.explore(nodeId)) },
                onUnlock = { navController.navigate(Routes.store(it)) },
                onOpenJung = { navController.navigate(Routes.JUNG) },
                onOpenTree = { navController.navigate(Routes.cabala(it)) },
                onOpenGod = { navController.navigate(Routes.egypt(it)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.NARRATIVE) {
            if (!store.unlocked) {
                StoreScreen(container.store, store, onBack = { navController.popBackStack() }, wanted = PremiumFeature.READING,
                    freeCards = (readingViewModel.recognition.collectAsStateWithLifecycle().value as? ReadingViewModel.RecognitionState.Done)
                        ?.cards.orEmpty().map { it.cardId },
                    onOpenCard = { navController.navigate(Routes.cardDetail(it)) })
                return@composable
            }
            NarrativeScreen(
                viewModel = readingViewModel,
                onOpenCard = { cardId -> navController.navigate(Routes.cardDetail(cardId)) },
                graph = graph,
                onExplore = { nodeId -> navController.navigate(Routes.explore(nodeId)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            Routes.EXPLORE,
            arguments = listOf(navArgument("node") { type = NavType.StringType; nullable = true; defaultValue = null })
        ) { entry ->
            if (!store.unlocked) {
                StoreScreen(container.store, store, onBack = { navController.popBackStack() }, wanted = PremiumFeature.NETWORK)
                return@composable
            }
            ExplorerScreen(
                graph = graph,
                startNode = entry.arguments?.getString("node"),
                onOpenTree = { navController.navigate(Routes.cabala(it)) },
                onOpenGod = { navController.navigate(Routes.egypt(it)) },
                onOpenCard = { cardId -> navController.navigate(Routes.cardDetail(cardId)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.CORPUS) {
            CorpusScreen(
                container = container,
                onBack = { navController.popBackStack() }
            )
        }
    }
    }
}
