package com.kampuspazar.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.kampuspazar.app.KampusPazarApp
import com.kampuspazar.app.util.NotificationHelper
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kampuspazar.app.data.session.SessionManager
import com.kampuspazar.app.data.session.SessionState
import com.kampuspazar.app.ui.auth.LoginScreen
import com.kampuspazar.app.ui.auth.RegisterScreen
import com.kampuspazar.app.ui.auth.VerifyEmailScreen
import com.kampuspazar.app.ui.chat.ChatListScreen
import com.kampuspazar.app.ui.chat.ChatScreen
import com.kampuspazar.app.ui.components.LoadingBox
import com.kampuspazar.app.ui.favorites.FavoritesScreen
import com.kampuspazar.app.ui.home.HomeScreen
import com.kampuspazar.app.ui.listing.CreateListingScreen
import com.kampuspazar.app.ui.listing.ListingDetailScreen
import com.kampuspazar.app.ui.profile.SellerScreen
import com.kampuspazar.app.ui.profile.ProfileScreen

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val FAVORITES = "favorites"
    const val CHATS = "chats"
    const val PROFILE = "profile"
    const val CREATE = "create"
    const val LISTING = "listing/{listingId}"
    const val CHAT = "chat/{chatId}"
    const val SELLER = "seller/{sellerId}"
    fun listing(id: String) = "listing/$id"
    fun chat(id: String) = "chat/$id"
    fun seller(id: String) = "seller/$id"
}

/**
 * Oturum durumuna göre üç ayrı dünya gösterilir. Böylece doğrulanmamış bir kullanıcının
 * ilan ekranlarına gitmesi gezinme seviyesinde de imkânsızdır.
 */
@Composable
fun KampusPazarRoot(session: SessionManager) {
    val state by session.state.collectAsStateWithLifecycle()
    when (state) {
        SessionState.Loading -> LoadingBox()
        SessionState.SignedOut -> AuthNavHost()
        is SessionState.Unverified -> VerifyEmailScreen()
        is SessionState.SignedIn -> MainNavHost(state as SessionState.SignedIn)
    }
}

@Composable
private fun AuthNavHost() {
    val nav = rememberNavController()
    NavHost(
        nav,
        startDestination = Routes.LOGIN,
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 10 } },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 10 } },
        popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 10 } },
    ) {
        composable(Routes.LOGIN) { LoginScreen(onRegisterClick = { nav.navigate(Routes.REGISTER) }) }
        composable(Routes.REGISTER) { RegisterScreen(onLoginClick = { nav.popBackStack() }) }
    }
}

private data class TopLevel(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val leftTabs = listOf(
    TopLevel(Routes.HOME, "Ana Sayfa", Icons.Outlined.Home, Icons.Filled.Home),
    TopLevel(Routes.FAVORITES, "Favoriler", Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
)
private val rightTabs = listOf(
    TopLevel(Routes.CHATS, "Mesajlar", Icons.AutoMirrored.Outlined.Chat, Icons.AutoMirrored.Filled.Chat),
    TopLevel(Routes.PROFILE, "Profil", Icons.Outlined.Person, Icons.Filled.Person),
)
private val topLevelRoutes = (leftTabs + rightTabs).map { it.route }.toSet()

@Composable
private fun MainNavHost(signedIn: SessionState.SignedIn) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in topLevelRoutes
    val context = LocalContext.current
    val app = context.applicationContext as KampusPazarApp
    val chatsFlow = remember(signedIn.profile.uid) {
        app.container.chatRepository.observeMyChats(signedIn.profile.uid).catch { emit(emptyList()) }
    }
    val chats by chatsFlow.collectAsState(initial = emptyList())
    val pendingChats = chats.count {
        it.lastSenderId != null && it.lastSenderId != signedIn.profile.uid && it.lastMessage.isNotBlank()
    }

    // İlk yüklemeden sonra yeni gelen mesaj veya fiyat teklifi için yerel bildirim göster.
    var seenLastMessages by remember(signedIn.profile.uid) { mutableStateOf<Map<String, String>?>(null) }
    LaunchedEffect(chats) {
        val current = chats.associate { it.id to "${it.lastSenderId}|${it.lastMessage}" }
        val prev = seenLastMessages
        if (prev != null) {
            chats.forEach { chat ->
                val signature = "${chat.lastSenderId}|${chat.lastMessage}"
                val isNewIncoming = prev[chat.id] != signature &&
                    chat.lastSenderId != null &&
                    chat.lastSenderId != signedIn.profile.uid &&
                    chat.lastMessage.isNotBlank()
                if (isNewIncoming) {
                    NotificationHelper.showChatNotification(
                        context = context,
                        chatId = chat.id,
                        title = "${chat.otherName(signedIn.profile.uid)} · ${chat.listingTitle}",
                        body = chat.lastMessage,
                    )
                }
            }
        }
        if (chats.isNotEmpty() || prev != null) seenLastMessages = current
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                BottomBar(
                    currentRoute = currentRoute,
                    pendingChats = pendingChats,
                    onTab = { nav.navigateTopLevel(it) },
                    onSell = { nav.navigate(Routes.CREATE) },
                )
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            NavHost(
                nav,
                startDestination = Routes.HOME,
                enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 12 } },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 12 } },
                popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 12 } },
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        onListingClick = { nav.navigate(Routes.listing(it)) },
                        onCreateClick = { nav.navigate(Routes.CREATE) },
                    )
                }
                composable(Routes.FAVORITES) {
                    FavoritesScreen(
                        onListingClick = { nav.navigate(Routes.listing(it)) },
                        onExplore = { nav.navigateTopLevel(Routes.HOME) },
                    )
                }
                composable(Routes.CHATS) {
                    ChatListScreen(onChatClick = { nav.navigate(Routes.chat(it)) })
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onListingClick = { nav.navigate(Routes.listing(it)) },
                        onCreateClick = { nav.navigate(Routes.CREATE) },
                    )
                }
                composable(Routes.CREATE) {
                    CreateListingScreen(
                        onBack = { nav.popBackStack() },
                        onCreated = { id ->
                            nav.popBackStack()
                            nav.navigate(Routes.listing(id))
                        },
                    )
                }
                composable(Routes.LISTING, arguments = listOf(navArgument("listingId") { type = NavType.StringType })) {
                    ListingDetailScreen(
                        onBack = { nav.popBackStack() },
                        onOpenChat = { nav.navigate(Routes.chat(it)) },
                        onListingClick = { nav.navigate(Routes.listing(it)) },
                        onSellerClick = { nav.navigate(Routes.seller(it)) },
                    )
                }
                composable(Routes.SELLER, arguments = listOf(navArgument("sellerId") { type = NavType.StringType })) {
                    SellerScreen(
                        onBack = { nav.popBackStack() },
                        onListingClick = { nav.navigate(Routes.listing(it)) },
                    )
                }
                composable(Routes.CHAT, arguments = listOf(navArgument("chatId") { type = NavType.StringType })) {
                    ChatScreen(
                        onBack = { nav.popBackStack() },
                        onListingClick = { nav.navigate(Routes.listing(it)) },
                    )
                }
            }
        }
    }
}

/** Dört sekme ve ortada öne çıkan "Sat" butonu. */
@Composable
private fun BottomBar(
    currentRoute: String?,
    pendingChats: Int,
    onTab: (String) -> Unit,
    onSell: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 16.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .heightIn(min = 72.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leftTabs.forEach { TabItem(it, currentRoute == it.route, 0, { onTab(it.route) }, Modifier.weight(1f)) }
            // Ortadaki "Sat" butonu: diğer sekmelerle aynı hizada, dolu yeşil hap.
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSell)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(width = 52.dp, height = 30.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Add, null, Modifier.size(22.dp), tint = Color.White) }
                Spacer(Modifier.height(4.dp))
                Text("Sat", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
            }
            rightTabs.forEach {
                val badge = if (it.route == Routes.CHATS) pendingChats else 0
                TabItem(it, currentRoute == it.route, badge, { onTab(it.route) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: TopLevel,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val color by animateColorAsState(targetColor, tween(200), label = "tabColor")
    val pillBg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        tween(220),
        label = "tabPillBg",
    )
    val iconScale by animateFloatAsState(
        if (selected) 1.08f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tabIconScale",
    )
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width = 52.dp, height = 30.dp)
                .background(pillBg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (selected) tab.selectedIcon else tab.icon,
                null,
                Modifier.size(22.dp).scale(iconScale),
                tint = color,
            )
            if (badgeCount > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = (-2).dp)
                        .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                        .background(Color(0xFFDC2626), CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (badgeCount > 9) "9+" else badgeCount.toString(),
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 10.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Bold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun NavHostController.navigateTopLevel(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
