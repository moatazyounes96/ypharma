package com.younes.pharmadex

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.younes.pharmadex.reminders.alarm.DailyDoseWindowWorker
import com.younes.pharmadex.reminders.notification.NotificationHelper
import com.younes.pharmadex.reminders.ui.AddEditPlanScreen
import com.younes.pharmadex.reminders.ui.AdherenceHistoryScreen
import com.younes.pharmadex.reminders.ui.BatteryOptimizationGuideScreen
import com.younes.pharmadex.reminders.ui.PlansListScreen
import com.younes.pharmadex.reminders.ui.ReminderSettingsScreen
import com.younes.pharmadex.reminders.ui.TodayDosesScreen
import com.younes.pharmadex.ui.screens2.AlternativesScreen as AlternativesScreen2
import com.younes.pharmadex.ui.screens2.CommunityScreen as CommunityScreen2
import com.younes.pharmadex.ui.screens2.DetailScreen as DetailScreen2
import com.younes.pharmadex.ui.screens2.DoseScreen as DoseScreen2
import com.younes.pharmadex.ui.screens2.HomeScreen as HomeScreen2
import com.younes.pharmadex.ui.screens2.InteractionsScreen as InteractionsScreen2
import com.younes.pharmadex.ui.screens2.LoginScreen
import com.younes.pharmadex.ui.screens2.ProfileScreen as ProfileScreen2
import com.younes.pharmadex.ui.screens2.ResetPasswordScreen
import com.younes.pharmadex.ui.screens2.SearchScreen as SearchScreen2
import com.younes.pharmadex.ui.screens2.SettingsScreen as SettingsScreen2
import com.younes.pharmadex.ui.screens2.SplashScreen as SplashScreen2
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import androidx.compose.ui.graphics.Color
import com.younes.pharmadex.ui.components.PdBottomNavOverlay

/**
 * The route to one product. A recent or a saved row that carries a product_id opens by it, because
 * that is the identity now; a row saved before the cutover carries only the old numeric id and keeps
 * the old route, which the detail screen resolves through resolve_legacy.
 */
private fun detailRoute(hit: com.younes.pharmadex.SearchHit): String {
    // One line of evidence for a stored key. A recents or saved entry is written on the device, so a
    // compile cannot prove it reopens and neither can a fresh install; the emulator harness reopens one
    // and compares this line with the product_id in the saved preferences (suite v3keys).
    val cat = Uri.encode(hit.subtitle.ifBlank { "drugs" })
    val pid = hit.productId?.let { "&productId=" + Uri.encode(it) }.orEmpty()
    return "detail/$cat/${hit.entityId}?sourceDb=${Uri.encode("api")}$pid"
}

class MainActivity : ComponentActivity() {
    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null
    private var presenceJob: kotlinx.coroutines.Job? = null

    override fun onResume() {
        super.onResume()
        com.younes.pharmadex.data.AppVisibility.onResume()
        presenceJob?.cancel()
        // RESUMED only: no background heartbeat, service or worker.
        presenceJob = lifecycleScope.launch {
            while (kotlinx.coroutines.currentCoroutineContext().isActive) {
                // The Settings switch decides whether this device announces presence at all.
                if (com.younes.pharmadex.data.AuthStore.signedInId != null && com.younes.pharmadex.AppSettings.onlineStatus) {
                    try { com.younes.pharmadex.data.CommunityApi.dmHeartbeat() }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (_: Exception) { }
                }
                delay(30_000)
            }
        }
    }

    override fun onPause() {
        com.younes.pharmadex.data.AppVisibility.onPause()
        presenceJob?.cancel()
        presenceJob = null
        super.onPause()
    }

    /**
     * Every context this Activity hands out now carries the app's own language, so a path that never
     * touches the Compose tree - a notification built from an intent, a share chooser - resolves the
     * same strings the screens do. The stored setting is read directly because init() has not run yet.
     */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppSettings.localized(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The diagnostic trace: a short record of pack opens, encryption migrations and query tiers,
        // shared from the settings screen when a search misbehaves on a device it does not on the host.
        com.younes.pharmadex.data.PdTrace.init(this)
        com.younes.pharmadex.data.PdTrace.note(
            "app",
            "start ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) android=${android.os.Build.VERSION.SDK_INT} " +
                "device=${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
        )
        // The search index is a table inside the medicines pack; it is read into memory once, off the
        // frame thread, so the first keystroke does not pay for it. Until it is ready the search
        // answers from the bounded pack query instead of waiting.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            // The self-check runs first and does the load itself: it times the open, the search rows, the
            // index and three fixed queries, and writes the answer to the trace. If the data path is
            // broken on this phone, that is where it says so, without the screen being involved.
            runCatching { com.younes.pharmadex.data.SelfCheck.run(applicationContext) }
                .onFailure { e ->
                    com.younes.pharmadex.data.PdTrace.note(
                        "selfcheck",
                        "crashed ${e::class.java.simpleName}: ${e.message}",
                    )
                }
            // A newer data pack is looked for on every open (throttled inside to once per six hours).
            // It only asks the version files; the download stays the person's tap (24 Dec 2026).
            runCatching { com.younes.pharmadex.data.PackUpdateCheck.run(applicationContext) }
                .onFailure { e ->
                    com.younes.pharmadex.data.PdTrace.note(
                        "packupdate",
                        "check failed ${e::class.java.simpleName}: ${e.message}",
                    )
                }
        }
        HomeSlideDebug.apply(intent)
        AppSettings.init(this)
        com.younes.pharmadex.ui.theme.AppThemeState.init(applicationContext)
        com.younes.pharmadex.ui.screens2.SplashPlants.pick(this)
        com.younes.pharmadex.data.AuthStore.init(this)
        handleRecoveryIntent(intent)
        handlePushIntent(intent)
        setContent { AppRoot() }
        val appCtx = applicationContext
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            Recents.init(appCtx)
            com.younes.pharmadex.data.UserTierManager.init(appCtx)
            com.younes.pharmadex.data.DeviceCache.init(appCtx)
            com.younes.pharmadex.data.v3.PdLeaflet.init(appCtx)
            com.younes.pharmadex.data.LocalDetail.init(appCtx)
            NotificationHelper.createNotificationChannels(appCtx)
            DailyDoseWindowWorker.enqueuePeriodicWork(appCtx)
            ErrorReporter.installCrashCapture(appCtx)
            ErrorReporter.flushPending(appCtx)
            // A published release used to announce itself through a database trigger; nothing does
            // that now, so the app says it itself, off the main thread, once every few hours.
            com.younes.pharmadex.data.AppUpdateNotifier.maybeNotify(appCtx)
        }
        registerNetworkFlush()
    }

    override fun onDestroy() {
        networkCallback?.let { cb ->
            try {
                val cm = getSystemService(CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                cm.unregisterNetworkCallback(cb)
            } catch (_: Exception) { }
            networkCallback = null
        }
        super.onDestroy()
    }

    private fun registerNetworkFlush() {
        try {
            val cm = getSystemService(CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val cb = object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    ErrorReporter.flushPending(applicationContext)
                }
            }
            cm.registerDefaultNetworkCallback(cb)
            networkCallback = cb
        } catch (_: Exception) { }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleRecoveryIntent(intent)
        handlePushIntent(intent)
    }

    /**
     * Handles notification taps from both PushService PendingIntents and background FCM system-tray
     * payloads: persists into LocalPushInbox (deduplicated), marks the tapped item read, and routes
     * to the target screen.
     */
    private fun handlePushIntent(intent: Intent?) {
        if (intent == null) return
        val open = intent.getStringExtra("open")?.trim()
        val route = intent.getStringExtra("route")?.trim()
        val pushId = intent.getStringExtra("push_id")?.trim()
        val msgId = intent.getStringExtra("google.message_id")?.trim()
        val title = intent.getStringExtra("push_title")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("title")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("gcm.notification.title")?.takeIf { it.isNotBlank() }
        val body = intent.getStringExtra("push_body")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("body")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("gcm.notification.body")?.takeIf { it.isNotBlank() }
        val kind = intent.getStringExtra("push_kind")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("kind")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("type")?.takeIf { it.isNotBlank() }
            ?: if (open == "update") "update" else "push"
        val target = intent.getStringExtra("push_target")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("target")?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("post_id")?.takeIf { it.isNotBlank() }
            ?: open
        val versionCode = intent.getStringExtra("push_version_code")?.toIntOrNull()
            ?: intent.getStringExtra("version_code")?.toIntOrNull()

        // Record background-delivered FCM payloads off the main thread and recompute badge accurately.
        val appCtx = applicationContext
        if (!title.isNullOrBlank() || !body.isNullOrBlank()) {
            lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val beforeUnread = com.younes.pharmadex.data.LocalPushInbox.unreadCount(appCtx)
                com.younes.pharmadex.data.LocalPushInbox.record(
                    ctx = appCtx,
                    messageId = msgId,
                    title = title ?: "pharmadex",
                    body = body.orEmpty(),
                    kind = kind ?: "",
                    target = target ?: "",
                    versionCode = versionCode,
                )
                if (!pushId.isNullOrBlank()) {
                    com.younes.pharmadex.data.LocalPushInbox.markRead(appCtx, pushId)
                }
                val afterUnread = com.younes.pharmadex.data.LocalPushInbox.unreadCount(appCtx)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    val cur = com.younes.pharmadex.ui.components.NotifBadge.count ?: 0
                    val delta = (beforeUnread - afterUnread).coerceAtLeast(0)
                    com.younes.pharmadex.ui.components.NotifBadge.count = maxOf(cur - delta, afterUnread).coerceAtLeast(0)
                }
            }
        } else if (!pushId.isNullOrBlank()) {
            lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                com.younes.pharmadex.data.LocalPushInbox.markRead(appCtx, pushId)
                val afterUnread = com.younes.pharmadex.data.LocalPushInbox.unreadCount(appCtx)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    com.younes.pharmadex.ui.components.NotifBadge.count = afterUnread.coerceAtLeast(0)
                }
            }
        }

        when {
            // A pack notification: the page opens on that pack's own card, with the version on the
            // phone, the offered build, its size and what it changes (main, 19 Dec 2026).
            kind.trim().lowercase() in com.younes.pharmadex.ui.screens2.DATA_UPDATE_KINDS -> {
                UpdateFocus.partKey.value = target.takeIf { !it.isNullOrBlank() }
                UpdateFocus.version.value = versionCode?.toLong()?.takeIf { it > 0L }
                PushRoutePending.value = "updates"
            }
            open == "update" || kind == "update" -> UpdateIntent.pending.value = true
            route == "reminders" || open == "reminders" -> RemindersPending.value = true
            open == "dose_calc" || open == "interactions" || open == "alternatives" || open == "notifications" || open == "updates" ->
                PushRoutePending.value = open
            !msgId.isNullOrBlank() || !pushId.isNullOrBlank() ->
                PushRoutePending.value = "notifications"
        }
    }

    /**
     * The recovery email comes back as pharmadex://auth/reset#access_token=...&refresh_token=...&type=recovery.
     * Keep that session and let AppNav show the set-new-password screen.
     */
    private fun handleRecoveryIntent(intent: Intent?) {
        val data = intent?.data ?: return
        val isCustom = "pharmadex".equals(data.scheme, ignoreCase = true) && "auth".equals(data.host, ignoreCase = true)
        val isAppLink = "https".equals(data.scheme, ignoreCase = true) &&
            "pharmadex.kineticegypt.com".equals(data.host, ignoreCase = true) &&
            (data.path?.startsWith("/auth/reset") == true)
        if (!isCustom && !isAppLink) return
        // Where the token may come from depends on how the link reached us, and the two cases are
        // not equally risky:
        //  - pharmadex://auth/reset is a custom scheme. The link never travels through a web server, a
        //    proxy or a browser history, so a token in the query string leaks no more than one in the
        //    fragment. Both are accepted, because reset emails already in people's inboxes use
        //    whichever shape the sender built and a recovery link that refuses to open locks a user out.
        //  - An https App Link does travel through a browser and can land in server and proxy logs, so
        //    there the token is accepted from the fragment only: fragments are never sent to a server.
        val raw = if (isCustom) {
            data.fragment?.takeIf { it.isNotBlank() } ?: data.encodedQuery?.takeIf { it.isNotBlank() }
        } else {
            data.fragment?.takeIf { it.isNotBlank() }
        } ?: return
        val params = raw.split('&').mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else part.substring(0, i) to Uri.decode(part.substring(i + 1))
        }.toMap()
        val access = params["access_token"] ?: return
        if (params["type"] != null && params["type"] != "recovery") return
        com.younes.pharmadex.data.AuthStore.startRecovery(access, params["refresh_token"])
        RecoveryPending.value = true
    }
}

/** Set when a new-version push is tapped; UpdateSection consumes it and runs the update check. */
object UpdateIntent { val pending = mutableStateOf(false) }

/**
 * What a tapped notification pointed at, so the updates page opens on that exact part instead of the
 * top of the page. A pack notification names the pack and the build it announced; the page shows the
 * pack's own card with the version on the phone, the offered build and its size (main, 19 Dec 2026).
 */
object UpdateFocus {
    val partKey = mutableStateOf<String?>(null)
    val version = mutableStateOf<Long?>(null)
    fun take(): Pair<String?, Long?> {
        val p = partKey.value
        val v = version.value
        partKey.value = null
        version.value = null
        return p to v
    }
}

/**
 * Whether a pending update tap may move the app to the updates page from [route].
 *
 * The tap has to work from wherever the person happens to be. "More" used to be excluded, so a tap
 * while the More tab was open did nothing at all: no navigation, no message, and the pending flag sat
 * waiting until the page was opened by hand - which reads as a broken app, and is how the 1.0.1313
 * update notification was reported (owner, 18 Dec 2026). Splash and login are still excluded because
 * the app cannot navigate before it is up, and the updates page itself is excluded because it is
 * already where the tap is going; in both cases the flag stays set and the next route change picks it
 * up, so a tap is never lost, only deferred.
 */
internal fun updateNavAllowed(route: String?): Boolean =
    route != null && route != "splash" && route != "login" && !route.startsWith("updates")

/**
 * uiautomator can only see Compose test tags as resource-ids when this is switched on, and the device
 * sweep needs to name a card instead of guessing which node carries the product name. Debug builds
 * only: it changes nothing a user sees, and it does not belong in a release.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
private val semanticsForTests: Modifier =
    if (BuildConfig.DEBUG) Modifier.semantics { testTagsAsResourceId = true } else Modifier

/** True while a recovery link is open and the new password has not been set. */
private val RecoveryPending = mutableStateOf(false)
private val RemindersPending = mutableStateOf(false)
private val PushRoutePending = mutableStateOf<String?>(null)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun AppRoot() {
    val lang = AppSettings.language
    val dir = if (lang == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    // stringResource() reads the system locale; make it follow the in-app language instead.
    val baseCtx = androidx.compose.ui.platform.LocalContext.current
    // null means still loading; false means the attempt finished without usable rows.
    var startupBundleReady by remember { mutableStateOf<Boolean?>(null) }
    var startupCoreReady by remember { mutableStateOf<Boolean?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        Perf.mark("app-root-composed")
        // The legacy name index may try its own refresh. Do not put it in front of offline search.
        //
        // His report of 22 Dec 2026: after an update the search sat on the shimmer for ever. The name
        // index is read out of the pack on the first launch after a pack replacement, and that read
        // holds the same encrypted handle the search uses - so a search issued while it ran queued
        // behind tens of thousands of rows and never answered. It is not needed to search (the pack
        // answers the query directly), so it now waits until the app has settled instead of racing the
        // first search the person makes.
        // The name index is not built at all any more.
        //
        // Delaying it was not enough: forty-five seconds into a session it started the same full
        // read of the catalogue through SQLCipher and held the encrypted handle, so every search
        // after it began and never finished (his 1.0.87 trace, 23 Dec 2026 - "bundle.load start" at
        // 10:58:11, then nothing from any keystroke). The pack answers a query on its own; nothing on
        // the search path needs this copy.
        launch {
            startupCoreReady = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.younes.pharmadex.data.DeviceDb.isCoreDatabaseReady(baseCtx.applicationContext)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
        }
        // One line per pack on every launch: version, whether it opens, how it is stored, its tables
        // and the row counts it actually reads. A screenshot of the trace then answers what a
        // screenshot of a screen cannot (main, 23 Dec 2026).
        launch {
            try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.younes.pharmadex.data.PackStates.trace(baseCtx.applicationContext)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // the trace is best effort; a launch never fails because of it
            }
        }
        // No catalogue warm-up at launch any more.
        //
        // It read every row of the 286 MB pack through SQLCipher and kept the connection while it
        // ran, so the first keystroke waited behind a read nobody had asked for - his 1.0.86 trace
        // shows a search that opens in 0 ms and then logs nothing at all, because the in-memory read
        // had the database (23 Dec 2026). The search answers from the pack on its own; the in-memory
        // copy is the fallback and loads itself the first time something actually needs it.
        val bundleRows = com.younes.pharmadex.data.OfflineBundle.size
        Perf.note("bundle-rows", bundleRows)
        if (bundleRows > 0) Perf.mark("bundle-ready")
        startupBundleReady = bundleRows > 0
    }
    // The quiet data-update check runs independently; the offer still waits for a user tap.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(6_000)
        val app = baseCtx.applicationContext
        com.younes.pharmadex.data.CatalogueAutoUpdate.checkAtStart(
            app,
            skipWhile = { com.younes.pharmadex.ui.screens2.DbRun.running },
        )
    }
    val localeCtx = remember(lang, baseCtx) {
        val loc = when (lang) {
            AppLanguage.ARABIC -> java.util.Locale("ar")
            AppLanguage.ENGLISH -> java.util.Locale.ENGLISH
            else -> null
        }
        if (loc == null) baseCtx else {
            val cfg = android.content.res.Configuration(baseCtx.resources.configuration)
            cfg.setLocale(loc)
            object : android.content.ContextWrapper(baseCtx) {
                private val res = baseCtx.createConfigurationContext(cfg).resources
                override fun getResources(): android.content.res.Resources = res
            }
        }
    }
    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalContext provides localeCtx,
        androidx.compose.ui.platform.LocalConfiguration provides localeCtx.resources.configuration,
        LocalLayoutDirection provides dir,
        androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = com.younes.pharmadex.ui.theme.PdFont.defaultFor(lang))
    ) {
        com.younes.pharmadex.ui.theme.PharmadexTheme {
            // Pass readers, not the initial values: the splash's one-shot effect must see
            // the current AppRoot state while it waits, without restarting its timer.
            AppNav(
                lang = lang,
                bundleReady = { startupBundleReady },
                coreReady = { startupCoreReady },
            )
        }
    }
}

@Composable
fun AppNav(
    lang: AppLanguage,
    bundleReady: () -> Boolean?,
    coreReady: () -> Boolean?,
) {
    // A recovery deep link used to return before rememberNavController(), so the whole NavHost was
    // disposed and the app lost its back stack and every screen's transient state (review H-08).
    // The reset screen is drawn over the app instead: its root is an opaque fillMaxSize Box with a
    // solid navy background, so nothing shows through, and closing it returns the user exactly
    // where they were.
    Box(Modifier.fillMaxSize().then(semanticsForTests)) {
        AppNavHost(lang, bundleReady, coreReady)
        if (RecoveryPending.value) {
            ResetPasswordScreen(
                arabic = lang == AppLanguage.ARABIC,
                onDone = { RecoveryPending.value = false },
                onCancel = { RecoveryPending.value = false }
            )
        }
        // The one step that holds the app after a pack installs: the pack on disk is encrypted before
        // anything can read it. Drawn last, so it covers every screen and every dialog underneath.
        com.younes.pharmadex.ui.screens2.DataSecuringScreen(arabic = lang == AppLanguage.ARABIC)
    }
}

@Composable
private fun AppNavHost(
    lang: AppLanguage,
    bundleReady: () -> Boolean?,
    coreReady: () -> Boolean?,
) {
    val nav: NavHostController = rememberNavController()
    // One holder for the search destination, owned here because the screen itself leaves composition
    // while a drug page is open. Without it, coming back from a detail re-ran the query and repainted
    // from a spinner instead of showing the list the user was reading (main, S-04).
    val searchRetention = remember { com.younes.pharmadex.ui.screens2.SearchRetention() }
    DisposableEffect(nav) {
        val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, destination, _ ->
            ErrorReporter.currentScreen = destination.route?.substringBefore("/")?.substringBefore("?") ?: "app"
        }
        nav.addOnDestinationChangedListener(listener)
        onDispose { nav.removeOnDestinationChangedListener(listener) }
    }

    val updBack by nav.currentBackStackEntryAsState()
    val updPending = UpdateIntent.pending.value
    LaunchedEffect(updPending, updBack?.destination?.route) {
        if (updPending && updateNavAllowed(updBack?.destination?.route)) {
            UpdateIntent.pending.value = false
            nav.navigate("updates") { launchSingleTop = true }
        }
    }

    // A dose notification or the widget asked for the reminders screen: go there once the app is up.
    val remPending = RemindersPending.value
    LaunchedEffect(remPending, updBack?.destination?.route) {
        val r = updBack?.destination?.route
        if (remPending && r != null && r != "splash" && r != "login") {
            RemindersPending.value = false
            nav.navigate("reminders") { launchSingleTop = true }
        }
    }

    val pushRoute = PushRoutePending.value
    LaunchedEffect(pushRoute, updBack?.destination?.route) {
        val r = updBack?.destination?.route
        if (pushRoute != null && r != null && r != "splash" && r != "login") {
            PushRoutePending.value = null
            nav.navigate(pushRoute) { launchSingleTop = true }
        }
    }

    // Report this device, language, notifications and FCM token on start, sign-in, or language switch.
    //
    // signedInId is a plain getter on a store the app opens off the main thread, so reading it once
    // here left the block below with a null for the whole session: the device row, the unread count
    // and the FCM token were never sent, and nothing anywhere said so (19 Dec 2026 - the token
    // never reached the database on a phone that was signed in). It is Compose state now, filled as
    // soon as the session exists, so the block runs when it can.
    var signedInId by remember { mutableStateOf(com.younes.pharmadex.data.AuthStore.signedInId) }
    LaunchedEffect(Unit) {
        var waited = 0
        while (signedInId == null && waited < 40) {
            kotlinx.coroutines.delay(250)
            signedInId = com.younes.pharmadex.data.AuthStore.signedInId
            waited++
        }
    }
    val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(signedInId, lang) {
        if (signedInId != null) {
            try {
                com.younes.pharmadex.data.CommunityApi.reportDevice(
                    android.os.Build.MODEL ?: "",
                    "Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT})",
                    com.younes.pharmadex.BuildConfig.VERSION_NAME
                )
            } catch (_: Throwable) { }
            // Server notifications (e.g. new version) render in the app's current language.
            try { com.younes.pharmadex.data.CommunityApi.reportLanguage(lang == AppLanguage.ARABIC) } catch (_: Throwable) { }
            // Unread notifications drive the pink badge on the bottom bar (every tab reads NotifBadge).
            try {
                val nr = com.younes.pharmadex.data.CommunityApi.myNotifications()
                if (nr.ok) {
                    val body = nr.data
                    // The notification for the build that is now installed goes away by itself, once.
                    // It is read from the same body as the count, so start-up does not fetch twice,
                    // and only the row naming this exact version is removed (see NotifUpdateClear).
                    val cleared = com.younes.pharmadex.data.clearInstalledVersionUpdates(
                        body,
                        com.younes.pharmadex.BuildConfig.VERSION_NAME,
                        com.younes.pharmadex.BuildConfig.VERSION_CODE,
                    )
                    // A database notification for a build this phone already holds goes the same way,
                    // and by its own rule: a data row carries a build id, not a version name, so the
                    // APK comparison above can never answer for it (14 Dec, the local database).
                    val dataCleared = com.younes.pharmadex.data.clearInstalledDataUpdates(
                        body,
                        com.younes.pharmadex.data.DeviceDb.storedVersion(appCtx),
                    )
                    val serverUnread = if (body != null && body.has("unread")) {
                        (body.optInt("unread", 0) - cleared.deletedUnread - dataCleared.deletedUnread)
                            .coerceAtLeast(0)
                    } else null
                    // The rows this app wrote itself go by the same rule, at start-up too: their text
                    // names a size and no version, so the version is read from the row's own id.
                    com.younes.pharmadex.data.clearLocalDataUpdates(
                        appCtx,
                        com.younes.pharmadex.data.DeviceDb.storedVersion(appCtx),
                    )
                    val localUnread = com.younes.pharmadex.data.LocalPushInbox.unreadCount(appCtx)
                    // The server count and the local inbox describe the same unread set from two
                    // sources, so adding them made the badge climb by one on every update he
                    // installed (his design notes, 20 Dec 2026). The larger of the two is the
                    // honest number: neither source can under-report what the other knows.
                    com.younes.pharmadex.ui.components.NotifBadge.count = when {
                        serverUnread != null -> maxOf(serverUnread, localUnread)
                        localUnread > 0 -> localUnread
                        else -> null
                    }
                } else {
                    val localUnread = com.younes.pharmadex.data.LocalPushInbox.unreadCount(appCtx)
                    if (localUnread > 0) com.younes.pharmadex.ui.components.NotifBadge.count = localUnread
                }
            } catch (_: Throwable) {
                val localUnread = com.younes.pharmadex.data.LocalPushInbox.unreadCount(appCtx)
                if (localUnread > 0) com.younes.pharmadex.ui.components.NotifBadge.count = localUnread
            }
            // A database this phone could not encrypt when it arrived (no space at the time) is
            // encrypted here, on a launch where the space is there. Best-effort and off the main
            // thread; the note beside the file keeps saying so until it succeeds.
            // A whole-file install seeds the block cache so the next update can fetch only what
            // changed. That seed used to be one shot: cut short by the app closing, it stayed short
            // and every later update took the whole pack. This finishes it from the file already on
            // the phone, before the pack is encrypted and the blocks are gone (30 Dec 2026).
            // A pack whose file is not the size it was installed at cannot be read, and nothing in the
            // app could repair it. This deletes that part's own files and its block cache and downloads
            // it again whole - no button, no question, and nothing of his own in the path (main, 31 Dec).
            // A journal a killed process left beside a pack stops that pack opening at all, because
            // every open here is read-only and SQLite will not roll a hot journal back without a
            // writable connection. Rolled back first, before anything asks whether a pack is ready
            // (31 Dec 2026: a 5.2 MB journal beside the medicines pack hid the whole catalogue).
            try {
                val rolled = com.younes.pharmadex.data.DeviceDb.clearHotJournals(appCtx)
                if (rolled.isNotEmpty()) {
                    android.util.Log.i("PdDbCipher", "rolled back a journal on " + rolled.joinToString(",") { it.key })
                }
            } catch (_: Throwable) { }

            try {
                val healed = com.younes.pharmadex.data.DeviceDb.healUnreadablePacks(appCtx)
                if (healed.isNotEmpty()) {
                    android.util.Log.i("PdChunks", "self-heal: re-downloading " + healed.joinToString(",") { it.key })
                    com.younes.pharmadex.ui.screens2.DbRun.start(appCtx, healed)
                }
            } catch (_: Throwable) { }

            try {
                val repaired = com.younes.pharmadex.data.DeviceDb.repairBlockCaches(appCtx)
                if (repaired > 0) {
                    android.util.Log.i("PdChunks", "repaired $repaired block(s) from an installed pack")
                }
            } catch (_: Throwable) { }

            try {
                val converted = com.younes.pharmadex.data.DeviceDb.retryEncryption(appCtx)
                if (converted > 0) {
                    android.util.Log.i("PdDbCipher", "encrypted $converted deferred database(s) at launch")
                }
            } catch (_: Throwable) { }

            // The same job again, in a worker: a copy the launch could not finish - because the app was
            // killed or the phone was put down mid-copy - is finished in a process the system keeps
            // alive, with a notification, instead of dying with the app and starting from zero on the
            // next launch. That restart is why the search pack on his phone never became encrypted
            // (31 Dec 2026). It does nothing when there is nothing pending.
            try { com.younes.pharmadex.data.PackMaintenanceWorker.enqueue(appCtx) } catch (_: Throwable) { }

            // Save the current FCM token too; PushService.onNewToken covers rotations.
            //
            // Every way this can fail is reported (main, 19 Dec 2026). The call itself returns an
            // ApiResult instead of throwing, so an unchecked result and a saved token looked the
            // same; and a token request that never completes had no failure listener at all, which
            // is why a phone that reached the server for everything else never registered one.
            try {
                com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { t ->
                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                            try {
                                val saved = com.younes.pharmadex.data.CommunityApi.savePushToken(t)
                                if (!saved.ok) {
                                    com.younes.pharmadex.ErrorReporter.enqueue(
                                        appCtx, "startup", "",
                                        "save_push_token returned " + saved.status + " " + (saved.error ?: ""),
                                        "auto-error",
                                    )
                                }
                            } catch (e: Throwable) {
                                com.younes.pharmadex.ErrorReporter.enqueue(
                                    appCtx, "startup", "",
                                    "save_push_token: " + (e.message ?: e.javaClass.simpleName),
                                    "auto-error",
                                )
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        com.younes.pharmadex.ErrorReporter.enqueue(
                            appCtx, "startup", "",
                            "firebase token: " + (e.message ?: e.javaClass.simpleName),
                            "auto-error",
                        )
                    }
            } catch (e: Throwable) {
                com.younes.pharmadex.ErrorReporter.enqueue(
                    appCtx, "startup", "",
                    "firebase token threw: " + (e.message ?: e.javaClass.simpleName),
                    "auto-error",
                )
            }
        } else {
            val localUnread = com.younes.pharmadex.data.LocalPushInbox.unreadCount(appCtx)
            com.younes.pharmadex.ui.components.NotifBadge.count = if (localUnread > 0) localUnread else null
        }
    }


    Scaffold(containerColor = Color.Transparent) { padding ->
        // Every screen's Scaffold is transparent, and nothing painted the page behind them, so what
        // showed through was the window colour rather than the theme he picked in Settings. One
        // background here, from the active palette, puts every screen on its theme's page colour
        // (main, 21 Dec 2026). A screen that paints its own canvas still wins, and the two that do
        // are named in the report.
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .background(com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgPage)
        ) {
            NavHost(navController = nav, startDestination = "splash") {
                composable("splash") {
                    // Keep the four-second brand minimum. A slow catalogue load can extend it
                    // only to the startup deadline; the artwork and its animation do not change.
                    val splashDisplayMs = com.younes.pharmadex.ui.screens2.SplashExit.DISPLAY_MS
                    SplashScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        durationMs = splashDisplayMs.toInt(),
                        ready = bundleReady() == true,
                    )
                    LaunchedEffect(Unit) {
                        val startedAt = System.nanoTime()
                        val waited = com.younes.pharmadex.ui.screens2.SplashExit.waitForApp(
                            ready = { bundleReady() == true },
                            loadFinished = { bundleReady() != null },
                            elapsed = { (System.nanoTime() - startedAt) / 1_000_000 },
                            delayMs = { delay(it) },
                            onAppReady = { ms -> Perf.mark("splash-app-ready-${ms}ms") },
                            onMinimumShown = { Perf.mark("splash-brand-done") },
                        )
                        if (bundleReady() == null) Perf.mark("splash-bundle-timeout")
                        Perf.mark("splash-displayed-${waited}ms")
                        Perf.dump("launch")
                        // Guest mode is gone: the only way past the login screen is a signed-in session.
                        val signedIn = com.younes.pharmadex.data.AuthStore.signedInId != null
                        val nextRoute = if (!signedIn) {
                            "login"
                        } else {
                            // Do not block again on SQLite's open lock after the deadline. If validation
                            // has not returned, use the same on-disk presence check as Home. A search
                            // still checks readability and can show the existing missing-pack state.
                            val hasCoreDb = coreReady() ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.younes.pharmadex.data.DeviceDb.Part.values().all { part ->
                                    part.optional || com.younes.pharmadex.data.DeviceDb.hasDatabase(appCtx, part)
                                }
                            }
                            if (hasCoreDb) "home" else "updates?setup=true"
                        }
                        nav.navigate(nextRoute) { popUpTo("splash") { inclusive = true } }
                    }
                }

                composable("login") {
                    val ctxApp = androidx.compose.ui.platform.LocalContext.current
                    val loginScope = rememberCoroutineScope()
                    fun finishLogin() {
                        loginScope.launch {
                            val hasCoreDb = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                com.younes.pharmadex.data.DeviceDb.isCoreDatabaseReady(appCtx)
                            }
                            val nextRoute = if (hasCoreDb) "home" else "updates?setup=true"
                            nav.navigate(nextRoute) { popUpTo("login") { inclusive = true } }
                        }
                    }
                    LoginScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onLoginSuccess = { finishLogin() },
                        onToggleLanguage = {
                            AppSettings.updateLanguage(
                                if (lang == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
                            )
                        }
                    )
                }

                composable("home") {
                    HomeScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        recents = Recents.recents,
                        queries = Recents.queries,
                        onClearRecents = { Recents.clearRecents() },
                        onOpenDetail = { category, rowNo, sourceDb, productId ->
                            val pid = productId?.let { "&productId=${Uri.encode(it)}" }.orEmpty()
                            nav.navigate("detail/${Uri.encode(category)}/$rowNo?sourceDb=${Uri.encode(sourceDb)}$pid")
                        },
                        onTool = { tool ->
                            when (tool) {
                                "dose" -> nav.navigate("dose_calc") { launchSingleTop = true }
                                "interact" -> nav.navigate("interactions") { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true }
                                "alternatives" -> nav.navigate("alternatives")
                                "storage" -> nav.navigate("storage")
                                "lasa" -> nav.navigate("lasa")
                                "rx" -> nav.navigate("prescription") { launchSingleTop = true }
                                else -> nav.navigate("dose_calc")
                            }
                        },
                        onOpenTarget = { target ->
                            // The slider's contract, in one place: the routes live here, and anything
                            // outside the four features and a known category slug does nothing.
                            when {
                                target == "feature:dose_calculator" -> nav.navigate("dose_calc") { launchSingleTop = true }
                                target == "feature:reminders" -> nav.navigate("dose") { launchSingleTop = true }
                                target == "feature:interactions" -> nav.navigate("interactions") { launchSingleTop = true }
                                else -> Unit
                            }
                        },
                        // A recents row is a product that was opened, not a query: it reopens the product by
                        // the key it stored. Sending it to search?q=<name> lost the identity the row exists
                        // to carry and put the user on a result list instead of the drug he tapped.
                        onOpenHit = { hit -> nav.navigate(detailRoute(hit)) },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                            // Home restores no saved state: with saveState on the pop, home's saved
                            // stack could carry the tab the person had opened on top of it, which is
                            // how tapping الأدوية came back on the tools page (owner, 30 Dec 2026).
                            // The other four tabs keep restoring, exactly as before.
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                        onCycleLanguage = {
                            AppSettings.updateLanguage(
                                // Two states only: English mode is English only and Arabic mode is Arabic
                                // only, so there is no mixed-language state to cycle into (main, 9 Dec).
                                when (lang) {
                                    AppLanguage.ENGLISH -> AppLanguage.ARABIC
                                    else -> AppLanguage.ENGLISH
                                }
                            )
                        },
                        onOpenSaved = { nav.navigate("saved") },
                        // A therapeutic class opens its own page with the whole group on it.
                        onOpenClass = { seed, arName, enName ->
                            nav.navigate(
                                "class/${Uri.encode(seed)}?ar=${Uri.encode(arName)}&en=${Uri.encode(enName)}"
                            )
                        },
                        // A company opens every product it makes, with the company's own logo.
                        onOpenCompany = { key, name, logo ->
                            nav.navigate(
                                "company/${Uri.encode(key)}?name=${Uri.encode(name)}&logo=${Uri.encode(logo)}"
                            )
                        },
                        // The section's "View all" belongs to the companies list, not to the first
                        // company on the rail (owner, 29 Dec 2026).
                        onOpenCompanies = { nav.navigate("companies") { launchSingleTop = true } },
                        // The no-database prompt sends the user to the updates page, whose database
                        // card is the one place that starts a download and shows the three files with
                        // their versions and dates (owner, 14 Dec).
                        onOpenUpdates = { nav.navigate("updates?setup=true") { launchSingleTop = true } },
                    )
                }

                composable("saved") {
                    com.younes.pharmadex.ui.screens2.SavedScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        // Same defect as the home recents row: a saved drug opened a search for its name.
                        onOpen = { hit -> nav.navigate(detailRoute(hit)) },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable("dose_calc") {
                    // The owner's rewrite (26 Dec 2026): the simple single-screen calculator. The old
                    // DoseScreen stays in the tree because the new screen uses its normalizeDigits and
                    // the older tests still exercise it.
                    com.younes.pharmadex.ui.screens2.DoseSimpleScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        // Back from the calculator lands on the Tools tab it was opened from. It used to
                        // pop the stack, which took him to Saved instead (Moa on 1.0.21, 20 Dec 2026).
                        onBack = {
                            nav.navigate("tools") {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenUpdates = { nav.navigate("updates?setup=true") { launchSingleTop = true } },
                        onOpenReminders = { nav.navigate("add_reminder") { launchSingleTop = true } },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable("dose") {
                    TodayDosesScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onAddPlan = { nav.navigate("add_reminder") },
                        onOpenPlansList = { nav.navigate("plans_list") },
                        onOpenAdherence = { nav.navigate("adherence_history") },
                        onOpenSettings = { nav.navigate("reminder_settings") },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable("reminders") {
                    TodayDosesScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onAddPlan = { nav.navigate("add_reminder") },
                        onOpenPlansList = { nav.navigate("plans_list") },
                        onOpenAdherence = { nav.navigate("adherence_history") },
                        onOpenSettings = { nav.navigate("reminder_settings") },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                // F1: the reminder flow carries the package's real DDInter ingredient ids (comma
                // separated), never the cloud row_no that used to be passed here as "drugId".
                // planId != null enables edit mode for an existing medication plan.
                composable(
                    "add_reminder?planId={planId}&ingredientIds={ingredientIds}&drugName={drugName}",
                    arguments = listOf(
                        navArgument("planId") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("ingredientIds") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("drugName") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val planId = entry.arguments?.getString("planId")?.toLongOrNull()?.takeIf { it > 0L }
                    val ingredientIds = entry.arguments?.getString("ingredientIds")
                        ?.split(',')
                        ?.mapNotNull { it.trim().toLongOrNull() }
                        ?.takeIf { it.isNotEmpty() }
                    val drugName = entry.arguments?.getString("drugName")
                    AddEditPlanScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        editingPlanId = planId,
                        initialIngredientIds = ingredientIds,
                        initialDrugName = drugName,
                        onBack = { nav.popBackStack() },
                        onPlanSaved = { nav.popBackStack() }
                    )
                }

                composable("plans_list") {
                    PlansListScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onAddPlan = { nav.navigate("add_reminder") },
                        onEditPlan = { planId -> nav.navigate("add_reminder?planId=$planId") }
                    )
                }

                composable("adherence_history") {
                    AdherenceHistoryScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() }
                    )
                }

                composable("reminder_settings") {
                    ReminderSettingsScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onOpenBatteryGuide = { nav.navigate("battery_guide") }
                    )
                }

                composable("battery_guide") {
                    BatteryOptimizationGuideScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() }
                    )
                }

                composable(
                    "interactions?productId={productId}&productName={productName}",
                    arguments = listOf(
                        navArgument("productId") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("productName") { type = NavType.StringType; defaultValue = "" }
                    )
                ) { entry ->
                    val preId = entry.arguments?.getLong("productId") ?: -1L
                    val preName = entry.arguments?.getString("productName").orEmpty()
                    InteractionsScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        initialProductId = if (preId > 0) preId else null,
                        initialProductName = preName,
                        onBack = { nav.popBackStack() },
                        onOpenUpdates = { nav.navigate("updates?setup=true") { launchSingleTop = true } },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable("offers") {
                    // Offers UI is hidden (prices/offers work cancelled); keep route safe for old deep links.
                    LaunchedEffect(Unit) { nav.navigate("home") { popUpTo("home") { inclusive = false }; launchSingleTop = true } }
                }

                composable("community") {
                    CommunityScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onOpenProfile = { nav.navigate("profile") },
                        onOpenAuthor = { authorId -> if (authorId.isNotBlank()) nav.navigate("user_profile/${Uri.encode(authorId)}") },
                        onOpenDrugDetail = { drugCode ->
                            if (drugCode.isNotBlank()) nav.navigate("search/${Uri.encode(drugCode)}")
                        },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable("verification") {
                    com.younes.pharmadex.ui.screens2.VerificationScreen(arabic = lang == AppLanguage.ARABIC, onBack = { nav.popBackStack() })
                }

                composable(
                    "updates?setup={setup}",
                    arguments = listOf(
                        navArgument("setup") { type = NavType.BoolType; defaultValue = false }
                    )
                ) { entry ->
                    val isSetup = entry.arguments?.getBoolean("setup") ?: false
                    val updScope = rememberCoroutineScope()
                    fun goHomeFromUpdates() {
                        // Leaving the updates screen used to start the in-memory catalogue read in the
                        // background, right when the person lands on home and types: that read holds
                        // the database for minutes on the encrypted pack. It loads itself if and when
                        // a caller needs it.
                        nav.navigate("home") {
                            popUpTo("updates?setup={setup}") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    com.younes.pharmadex.ui.screens2.UpdatesScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        dbSetupMode = isSetup,
                        onBack = {
                            if (!nav.popBackStack()) goHomeFromUpdates()
                        },
                        onContinueToHome = { goHomeFromUpdates() },
                    )
                }

                composable("support") {
                    com.younes.pharmadex.ui.screens2.SupportScreen(arabic = lang == AppLanguage.ARABIC, onBack = { nav.popBackStack() })
                }

                composable("policy/{which}") { entry ->
                    com.younes.pharmadex.ui.screens2.PolicyScreen(
                        which = entry.arguments?.getString("which") ?: "disclaimer",
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() }
                    )
                }

                composable("blocked_users") {
                    com.younes.pharmadex.ui.screens2.BlockedUsersScreen(arabic = lang == AppLanguage.ARABIC, onBack = { nav.popBackStack() })
                }

                composable("tools") {
                    com.younes.pharmadex.ui.screens2.ToolsHubScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                        onOpen = { dest -> nav.navigate(dest) { launchSingleTop = true } }
                    )
                }

                composable("notifications") {
                    com.younes.pharmadex.ui.screens2.NotificationsScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                        onOpenTarget = { kind, target ->
                            // Moa: a notification opens the post or screen it belongs to.
                            when {
                                kind == "post" && target.isNotBlank() -> nav.navigate("post/${Uri.encode(target)}")
                                kind == "user" && target.isNotBlank() -> nav.navigate("user_profile/${Uri.encode(target)}")
                                kind == "profile" -> nav.navigate("profile")
                                kind == "settings" -> nav.navigate("more")
                                kind == "verification" -> nav.navigate("verification")
                                kind == "updates" || kind == "update" || kind == "data_update" || kind == "db_update" || kind == "database_update" || kind == "app_update" -> nav.navigate("updates")
                                kind == "reminder" || kind == "reminders" -> nav.navigate("reminders")
                                kind == "dose" || kind == "dose_calc" -> nav.navigate("dose_calc")
                                kind == "interactions" -> nav.navigate("interactions")
                                else -> nav.navigate("community")
                            }
                        }
                    )
                }

                composable("post/{postId}") { entry ->
                    CommunityScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onOpenProfile = { nav.navigate("profile") },
                        onOpenAuthor = { authorId -> if (authorId.isNotBlank()) nav.navigate("user_profile/${Uri.encode(authorId)}") },
                        onOpenDrugDetail = { drugCode -> if (drugCode.isNotBlank()) nav.navigate("search/${Uri.encode(drugCode)}") },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                        focusPost = entry.arguments?.getString("postId")
                    )
                }

                composable("edit_account") {
                    com.younes.pharmadex.ui.screens2.EditAccountScreen(arabic = lang == AppLanguage.ARABIC, onBack = { nav.popBackStack() }, onOpenVerification = { nav.navigate("verification") })
                }

                composable("profile") {
                    ProfileScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onOpenSettings = { nav.navigate("more") },
                        onOpenVerification = { nav.navigate("verification") },
                        onOpenDrugDetail = { drugCode ->
                            if (drugCode.isNotBlank()) nav.navigate("search/${Uri.encode(drugCode)}")
                        },
                        onSignOut = { nav.navigate("login") { popUpTo(0) { inclusive = true } } },
                        onEditAccount = { nav.navigate("edit_account") }
                    )
                }

                composable("dm") {
                    com.younes.pharmadex.ui.screens2.DmInboxScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onOpenThread = { otherId, name -> if (otherId.isNotBlank()) nav.navigate("dm_thread/${Uri.encode(otherId)}?name=${Uri.encode(name)}") }
                    )
                }

                composable(
                    "dm_thread/{otherId}?name={name}",
                    arguments = listOf(
                        navArgument("otherId") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = "" }
                    )
                ) { entry ->
                    com.younes.pharmadex.ui.screens2.DmThreadScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        otherId = entry.arguments?.getString("otherId") ?: "",
                        otherName = entry.arguments?.getString("name") ?: "",
                        onBack = { nav.popBackStack() }
                    )
                }

                composable("user_profile/{authorId}") { entry ->
                    com.younes.pharmadex.ui.screens2.UserProfileScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        authorId = entry.arguments?.getString("authorId") ?: "",
                        onBack = { nav.popBackStack() },
                        onOpenThread = { otherId, name -> if (otherId.isNotBlank()) nav.navigate("dm_thread/${Uri.encode(otherId)}?name=${Uri.encode(name)}") }
                    )
                }

                composable("more") {
                    SettingsScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onOpenProfile = { nav.navigate("profile") },
                        onOpenEditAccount = { nav.navigate("edit_account") },
                        onOpenCommunity = { nav.navigate("community") },
                        onOpenVerification = { nav.navigate("verification") },
                        onOpenBlocked = { nav.navigate("blocked_users") },
                        onOpenSupport = { nav.navigate("support") },
                        onOpenUpdates = { nav.navigate("updates") },
                        onOpenPolicy = { which -> if (which.isNotBlank()) nav.navigate("policy/${Uri.encode(which)}") },
                        onOpenNotifications = { nav.navigate("notifications") },
                        onSignOut = { nav.navigate("login") { popUpTo(0) { inclusive = true } } },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable(
                    "search?q={q}&category={category}",
                    arguments = listOf(
                        navArgument("q") { type = NavType.StringType; defaultValue = "" },
                        navArgument("category") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val q = entry.arguments?.getString("q") ?: ""
                    val cat = entry.arguments?.getString("category")
                    SearchScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        initialQuery = q,
                        initialCategory = cat,
                        retention = searchRetention,
                        onOpenUpdates = { nav.navigate("updates?setup=true") { launchSingleTop = true } },
                        onBack = { nav.popBackStack() },
                        recents = Recents.recents,
                        queries = Recents.queries,
                        onOpenHit = { hit -> nav.navigate(detailRoute(hit)) },
                        onClearRecents = { Recents.clearRecents() },
                        onOpenDetail = { category, rowNo, sourceDb, productId ->
                            val pid = productId?.let { "&productId=${Uri.encode(it)}" }.orEmpty()
                            nav.navigate("detail/${Uri.encode(category)}/$rowNo?sourceDb=${Uri.encode(sourceDb)}$pid")
                        },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                // Short route for search with query only
                composable("search/{q}") { entry ->
                    val q = entry.arguments?.getString("q") ?: ""
                    SearchScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        initialQuery = q,
                        initialCategory = null,
                        retention = searchRetention,
                        onOpenUpdates = { nav.navigate("updates?setup=true") { launchSingleTop = true } },
                        onBack = { nav.popBackStack() },
                        recents = Recents.recents,
                        queries = Recents.queries,
                        onOpenHit = { hit -> nav.navigate(detailRoute(hit)) },
                        onClearRecents = { Recents.clearRecents() },
                        onOpenDetail = { category, rowNo, sourceDb, productId ->
                            val pid = productId?.let { "&productId=${Uri.encode(it)}" }.orEmpty()
                            nav.navigate("detail/${Uri.encode(category)}/$rowNo?sourceDb=${Uri.encode(sourceDb)}$pid")
                        },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable("prescription") {
                    com.younes.pharmadex.ui.screens2.PrescriptionScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        onBack = { nav.popBackStack() },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable("lasa") {
                    com.younes.pharmadex.ui.screens2.LasaPageScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable("storage") {
                    com.younes.pharmadex.ui.screens2.StorageScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable(
                    "alternatives?rn={rn}&cat={cat}&pid={pid}&name={name}",
                    arguments = listOf(
                        navArgument("rn") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("cat") { type = NavType.StringType; defaultValue = "drugs" },
                        navArgument("pid") { type = NavType.StringType; defaultValue = "" },
                        navArgument("name") { type = NavType.StringType; defaultValue = "" },
                    ),
                ) { entry ->
                    val a = entry.arguments
                    AlternativesScreen2(
                        arabic = lang == AppLanguage.ARABIC,
                        initialRowNo = a?.getLong("rn") ?: 0L,
                        initialCategory = a?.getString("cat") ?: "drugs",
                        initialProductId = a?.getString("pid")?.takeIf { it.isNotBlank() },
                        initialName = a?.getString("name")?.takeIf { it.isNotBlank() },
                        onBack = { nav.popBackStack() },
                        onOpenDetail = { rn, cat -> nav.navigate("detail/${Uri.encode(cat.ifBlank { "drugs" })}/$rn") },
                        onOpenDetailWithId = { rn, cat, pid ->
                            val c = Uri.encode(cat.ifBlank { "drugs" })
                            val q = if (!pid.isNullOrBlank()) "?productId=${Uri.encode(pid)}" else ""
                            nav.navigate("detail/$c/$rn$q")
                        },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        }
                    )
                }

                composable(
                    "class/{seed}?ar={ar}&en={en}",
                    arguments = listOf(
                        navArgument("seed") { type = NavType.StringType },
                        navArgument("ar") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("en") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val seed = entry.arguments?.getString("seed").orEmpty()
                    com.younes.pharmadex.ui.screens2.TherapeuticClassScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        seed = seed,
                        titleAr = entry.arguments?.getString("ar").orEmpty(),
                        titleEn = entry.arguments?.getString("en").orEmpty(),
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onOpenRow = { row ->
                            com.younes.pharmadex.ui.screens2.openCatalogResult(row, seed) { c, rn, src, pid ->
                                val p = pid?.let { "&productId=" + Uri.encode(it) }.orEmpty()
                                nav.navigate("detail/${Uri.encode(c)}/$rn?sourceDb=${Uri.encode(src)}$p")
                            }
                        },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable("companies") {
                    com.younes.pharmadex.ui.screens2.CompanyListScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onOpenCompany = { key, name ->
                            nav.navigate("company/${Uri.encode(key)}?name=${Uri.encode(name)}")
                        },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable("forms") {
                    com.younes.pharmadex.ui.screens2.DosageFormListScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onOpenForm = { formEn, nameEn, _ ->
                            nav.navigate("form/${Uri.encode(formEn)}?name=${Uri.encode(nameEn)}")
                        },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable(
                    "form/{form}?name={name}",
                    arguments = listOf(
                        navArgument("form") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = null },
                    ),
                ) { entry ->
                    val form = entry.arguments?.getString("form").orEmpty()
                    val name = entry.arguments?.getString("name").orEmpty()
                    com.younes.pharmadex.ui.screens2.TherapeuticClassScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        seed = form,
                        titleAr = name,
                        titleEn = name,
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onOpenRow = { row ->
                            com.younes.pharmadex.ui.screens2.openCatalogResult(row, name) { c, rn, src, pid ->
                                val p = pid?.let { "&productId=" + Uri.encode(it) }.orEmpty()
                                nav.navigate("detail/${Uri.encode(c)}/$rn?sourceDb=${Uri.encode(src)}$p")
                            }
                        },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                        kind = com.younes.pharmadex.ui.screens2.GroupKind.FORM,
                    )
                }

                composable("recent") {
                    com.younes.pharmadex.ui.screens2.RecentlyViewedScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        // The same route a home recents row uses: the row carries the product's own
                        // key, so it reopens the medicine rather than a search for its name.
                        onOpenHit = { hit -> nav.navigate(detailRoute(hit)) },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable("market") {
                    com.younes.pharmadex.ui.screens2.MarketPulseScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable("safety") {
                    com.younes.pharmadex.ui.screens2.PatientSafetyScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onOpenUpdates = { nav.navigate("updates?setup=true") { launchSingleTop = true } },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable("therapeutic") {
                    com.younes.pharmadex.ui.screens2.TherapeuticDirectoryScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onSelectClass = { item ->
                            nav.navigate("class/${Uri.encode(item.searchQuery)}?ar=${Uri.encode(item.ar)}&en=${Uri.encode(item.en)}")
                        },
                        onSelectTab = { id ->
                            val r = when (id) { "interact" -> "interactions"; "search" -> "home"; else -> id }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                    )
                }

                composable(
                    "company/{key}?name={name}&logo={logo}",
                    arguments = listOf(
                        navArgument("key") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("logo") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val key = entry.arguments?.getString("key").orEmpty()
                    val name = entry.arguments?.getString("name").orEmpty()
                    com.younes.pharmadex.ui.screens2.TherapeuticClassScreen(
                        arabic = lang == AppLanguage.ARABIC,
                        tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                        seed = key,
                        titleAr = name,
                        titleEn = name,
                        onBack = { if (!nav.popBackStack()) nav.navigate("home") { launchSingleTop = true } },
                        onOpenRow = { row ->
                            com.younes.pharmadex.ui.screens2.openCatalogResult(row, name) { c, rn, src, pid ->
                                val p = pid?.let { "&productId=" + Uri.encode(it) }.orEmpty()
                                nav.navigate("detail/${Uri.encode(c)}/$rn?sourceDb=${Uri.encode(src)}$p")
                            }
                        },
                        onSelectTab = { id ->
                            val r = when (id) {
                                "interact" -> "interactions"
                                "search" -> "home"
                                else -> id
                            }
                            nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                        },
                        kind = com.younes.pharmadex.ui.screens2.GroupKind.COMPANY,
                        logoName = entry.arguments?.getString("logo"),
                    )
                }

                composable(
                    "detail/{category}/{rowNo}?sourceDb={sourceDb}&productId={productId}",
                    arguments = listOf(
                        navArgument("category") { type = NavType.StringType },
                        navArgument("rowNo") { type = NavType.LongType },
                        navArgument("sourceDb") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("productId") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val cat = entry.arguments?.getString("category") ?: "drugs"
                    val rowNo = entry.arguments?.getLong("rowNo") ?: 1L
                    val pid = entry.arguments?.getString("productId")?.takeIf { it.isNotBlank() }
                    // One line of evidence for a stored key, at the one place every entry path passes
                    // through: a search result, a recents row, a saved row, a deep link. A key stored on
                    // the device cannot be proved by a compile or a fresh install, only by reopening it,
                    // so the emulator harness compares this line with the product_id in the prefs.
                    if (BuildConfig.DEBUG) {
                        android.util.Log.i("PdIdentity", "open detail rowNo=$rowNo by product_id=${pid ?: "none"}")
                    }
                    // The bottom nav belongs to the page on every inner screen. On 1.0.119 the bar was
                    // drawn over the detail page and taps on it did nothing, so it is part of this
                    // route's own layout now and the page is inset above it (QA round, 24 Dec 2026).
                    androidx.compose.material3.Scaffold(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        bottomBar = {
                            com.younes.pharmadex.ui.components.PdBottomNavOverlay(
                                activeId = "search",
                                arabic = lang == AppLanguage.ARABIC,
                                onSelect = { id ->
                                    val r = when (id) {
                                        "interact" -> "interactions"
                                        "search" -> "home"
                                        else -> id
                                    }
                                    nav.navigate(r) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = r != "home" }
                                },
                            )
                        },
                    ) { navPad ->
                    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.padding(navPad)) {
                    DetailScreen2(
                        category = cat,
                        rowNo = rowNo,
                        productId = pid,
                        arabic = lang == AppLanguage.ARABIC,
                        onBack = { nav.popBackStack() },
                        onSignIn = { nav.navigate("login") },
                        onOpenSettings = { nav.navigate("more") { launchSingleTop = true } },
                        onOpenUpdates = { nav.navigate("updates") { launchSingleTop = true } },
                        onAlternatives = { rn, cat, pid, nm ->
                            val c = Uri.encode(cat.ifBlank { "drugs" })
                            val q = "rn=$rn&cat=$c&pid=${Uri.encode(pid ?: "")}&name=${Uri.encode(nm ?: "")}"
                            nav.navigate("alternatives?$q")
                        },
                        onInteractions = { id, name ->
                            nav.navigate("interactions?productId=$id&productName=${Uri.encode(name)}")
                        },
                        onDose = { nav.navigate("dose_calc") { launchSingleTop = true } },
                        // H-01: an alternative row opens in its own department. This was "detail/drugs/$rn",
                        // so an alternative from cosmetics, supplements or devices opened as a drug.
                        onOpenItem = { rn, cat ->
                            val c = if (cat.isBlank()) "drugs" else cat
                            nav.navigate("detail/${Uri.encode(c)}/$rn")
                        },
                        onOpenItemWithId = { rn, cat, pid ->
                            val c = if (cat.isBlank()) "drugs" else cat
                            val q = if (!pid.isNullOrBlank()) "?productId=${Uri.encode(pid)}" else ""
                            nav.navigate("detail/${Uri.encode(c)}/$rn$q")
                        },
                        onRemindMe = { ingredientIds, drugName ->
                            val ids = ingredientIds?.joinToString(",").orEmpty()
                            nav.navigate("add_reminder?ingredientIds=$ids&drugName=${Uri.encode(drugName)}")
                        }
                    )
                    }
                    }
                }
            }

            // The system back button, in one place, for every screen (his defect, 24 Dec 2026: it
            // left the app instead of going back a page). A destination's own handler - the login
            // form, the therapeutic directory, the post composer - registers when that screen
            // composes, so it takes the press first; this one runs when nothing nearer claims it.
            // With a page behind, it goes back. At the root it leaves only on a second press: the
            // first one says what the second will do.
            val exitCtx = androidx.compose.ui.platform.LocalContext.current
            // His report, 25 Dec 2026: the second press showed the prompt again instead of leaving.
            // The state machine is a plain object now (DoubleBackExit) so it can be tested without an
            // Activity, and the exit goes through the real Activity found by unwrapping the context -
            // LocalContext is often a ContextThemeWrapper, and the old `as? Activity` cast then did
            // nothing at all, silently.
            val exitGate = remember { DoubleBackExit() }
            // Only a tab root claims the system back here. This callback is composed after the
            // NavHost, so while it stayed enabled everywhere it took the press before the page's own
            // handler and before the NavController: on the therapeutic class page the press went
            // nowhere at all (QA round on 1.0.124, 24 Dec 2026). Inner pages are the NavController's
            // to pop now, and a page that wants its own behaviour registers its own handler.
            val backEntry by nav.currentBackStackEntryAsState()
            val currentRoute = backEntry?.destination?.route
            val rootRoutes = remember {
                setOf("home", "search", "notifications", "community", "tools", "more", "settings")
            }
            androidx.activity.compose.BackHandler(enabled = currentRoute == null || currentRoute in rootRoutes) {
                if (!nav.popBackStack()) {
                    // His correction, 25 Dec 2026: only Home leaves the app. On any other tab root
                    // back goes to Home, and the two-press prompt never appears there.
                    val onHome = currentRoute == null || currentRoute == "home"
                    if (!onHome) {
                        nav.navigate("home") {
                            popUpTo("home") { inclusive = false }
                            launchSingleTop = true
                        }
                        return@BackHandler
                    }
                    if (exitGate.onRootBack(android.os.SystemClock.uptimeMillis())) {
                        exitCtx.findActivity()?.finish()
                    } else {
                        android.widget.Toast.makeText(
                            exitCtx,
                            if (lang == AppLanguage.ARABIC) "اضغط رجوع مرة تانية للخروج"
                            else "Press back again to exit",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }
}
