package com.okanm.folio.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.remember
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.ui.components.BottomNav
import com.okanm.folio.ui.components.Fab
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.ToastHost
import com.okanm.folio.ui.docs.ImportOverlays
import com.okanm.folio.ui.docs.ImportScreen
import com.okanm.folio.ui.screens.agenda.AgendaDetailSheet
import com.okanm.folio.ui.screens.agenda.AgendaScreen
import com.okanm.folio.ui.screens.focus.FocusScreen
import com.okanm.folio.ui.screens.focus.FocusTaskSheet
import com.okanm.folio.ui.screens.login.LoginScreen
import com.okanm.folio.ui.screens.notebooks.NotebooksScreen
import com.okanm.folio.ui.screens.placeholder.PlaceholderScreen
import com.okanm.folio.ui.screens.profile.ProfileSheet
import com.okanm.folio.ui.screens.quickadd.QuickAddSheet
import com.okanm.folio.ui.screens.studio.StudioSheet
import com.okanm.folio.ui.screens.showcase.ComponentsScreen
import com.okanm.folio.ui.screens.today.TodayScreen
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.util.firstName

/**
 * Uygulama kabuğu — prototipteki `App.tsx`/`Shell` karşılığı.
 * Profil yoksa giriş ekranı; varsa 5 sekme + alt gezinme + katmanlar (alt sayfalar, bildirim).
 */
@Composable
fun AppShell(profileVm: ProfileViewModel = hiltViewModel()) {
    val shell = rememberShellState()
    val session by profileVm.session.collectAsStateWithLifecycle()
    val c = Folio.colors

    // Soğuk açılışta logo sahnesi; içerik sahne solmaya başlayınca çizilir ki girişleri görünsün.
    // Açılış sahnesi: her açılışta bir kez (bildirimden gelindiyse ya da animasyonlar kapalıysa atlanır).
    // İçerik baştan sahnenin altında kurulur; girişleri ise perde açılınca başlar.
    val mainVm: com.okanm.folio.MainViewModel = hiltViewModel()
    val reduceMotion = com.okanm.folio.ui.components.rememberReduceMotion()
    var intro by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(!mainVm.introPlayed && !reduceMotion && mainVm.pendingTab.value == null)
    }
    val entrance = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(!intro) }
    mainVm.introPlayed = true

    CompositionLocalProvider(LocalShell provides shell, com.okanm.folio.ui.components.LocalEntrance provides entrance) {
        Box(Modifier.fillMaxSize().background(c.bg)) {
            // Tabletlerde içerik prototipteki gibi 560dp'lik sütunda ortalanır.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 560.dp)
                    .fillMaxSize(),
            ) {
                when (val s = session) {
                    Session.Loading -> Unit
                    is Session.SignedOut -> LoginScreen(
                        initial = null,
                        accounts = if (s.completing) emptyList() else s.accounts,
                        offerSamples = !s.completing,
                        onPick = { profileVm.open(it) },
                        onRemove = {
                            profileVm.removeAccount(it.id)
                            shell.notify("${firstName(it.profile?.name.orEmpty())} hesabı bu cihazdan kaldırıldı")
                        },
                        onSave = { p, samples ->
                            profileVm.save(p, samples)
                            shell.tab = Tab.Today
                            if (s.completing) shell.notify("Hoş geldin, ${firstName(p.name)}!")
                        },
                    )
                    is Session.SignedIn -> if (shell.editingProfile) {
                        BackHandler { shell.editingProfile = false }
                        LoginScreen(
                            initial = s.profile,
                            onSave = { it, _ ->
                                profileVm.save(it)
                                shell.editingProfile = false
                                shell.notify("Profil güncellendi")
                            },
                            onCancel = { shell.editingProfile = false },
                        )
                    } else {
                        SignedInShell(shell, profileVm, s)
                    }
                }
                ToastHost(shell.toast, shell::dismissToast)
                AccountSwitchOverlay(profileVm.switching.collectAsStateWithLifecycle().value)
            }
            if (intro) IntroScene(start = mainVm.splashGone, onReveal = { entrance.value = true }, onDone = { intro = false })
        }
    }
}

@Composable
private fun BoxScope.SignedInShell(shell: ShellState, profileVm: ProfileViewModel, session: Session.SignedIn) {
    val c = Folio.colors
    val tabs = rememberSaveableStateHolder()

    // Bildirimden gelinen sekmeye geç (ör. odak bildirimi → Odak).
    val mainVm: com.okanm.folio.MainViewModel = hiltViewModel()
    val pendingTab by mainVm.pendingTab.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(pendingTab) {
        if (pendingTab == "focus") shell.tab = Tab.Focus
        if (pendingTab == "agenda") shell.tab = Tab.Agenda
        mainVm.pendingTab.value = null
    }

    // Ajanda hatırlatıcıları için bildirim izni (Android 13+): oturum açıkken bir kez sorulur.
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val ask = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
        ) { }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Geri tuşu: önce Bugün sekmesine dön, oradan uygulamadan çık.
    BackHandler(enabled = shell.tab != Tab.Today && !shell.profileOpen) {
        if (shell.tab == Tab.Notebooks && shell.openNoteId != null) shell.openNote(null) else shell.tab = Tab.Today
    }

    if (shell.showcase) {
        BackHandler { shell.showcase = false }
        ComponentsScreen(onClose = { shell.showcase = false })
        return
    }

    // Sekmeler: yalnızca etkini çizilir ama kaydırma/taslak durumları SaveableStateHolder ile korunur.
    // Sekme geçişi: sağdaki sekmeye giderken içerik sağdan, soldakine giderken soldan hafifçe kayar.
    androidx.compose.animation.AnimatedContent(
        shell.tab,
        transitionSpec = {
            val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
            val ease = com.okanm.folio.ui.components.FolioEase.Out
            (
                fadeIn(tween(240, delayMillis = 60)) +
                    androidx.compose.animation.slideInHorizontally(tween(420, easing = ease)) { dir * it / 9 }
                ) togetherWith (
                fadeOut(tween(140)) +
                    androidx.compose.animation.slideOutHorizontally(tween(300, easing = ease)) { -dir * it / 14 }
                )
        },
        label = "tab",
    ) { tab ->
        tabs.SaveableStateProvider(tab.name) {
            when (tab) {
                Tab.Today -> TodayScreen(session.profile)
                Tab.Agenda -> AgendaScreen()
                Tab.Notebooks -> NotebooksScreen()
                Tab.Focus -> FocusScreen()
                Tab.Import -> ImportScreen()
            }
        }
    }

    // Üstte durum çubuğu bandı: kayan içerik saat/pil simgelerinin altına girmesin.
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(Brush.verticalGradient(listOf(c.bg, c.bg.copy(alpha = 0.92f)))),
    )

    val editingNote = shell.tab == Tab.Notebooks && shell.openNoteId != null

    // Altta gezinmenin üstünde yumuşak geçiş (Ajanda kendi çekmecesini kullanır).
    if (shell.tab != Tab.Agenda && !editingNote) {
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .background(Brush.verticalGradient(listOf(c.bg.copy(alpha = 0f), c.bg.copy(alpha = 0.7f), c.bg))),
            )
        }
    }

    val showFab = (shell.tab == Tab.Today || shell.tab == Tab.Notebooks) && !editingNote
    AnimatedVisibility(
        showFab,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(end = 16.dp, bottom = 72.dp),
        enter = scaleIn(tween(200)) + fadeIn(tween(200)),
        exit = scaleOut(tween(150)) + fadeOut(tween(150)),
    ) {
        Fab(onClick = {
            shell.openQuickAdd(QuickAddPreset(if (shell.tab == Tab.Notebooks) QuickAddMode.Note else QuickAddMode.Task))
        })
    }

    BottomNav(
        shell.tab,
        {
            // Defterler'deyken tekrar dokunmak açık notu kapatıp listeye döner.
            if (it == Tab.Notebooks && shell.tab == Tab.Notebooks) shell.openNote(null)
            shell.tab = it
        },
        Modifier.align(Alignment.BottomCenter),
    )

    AgendaDetailSheet(shell)
    FocusTaskSheet()
    QuickAddSheet(shell)
    StudioSheet(shell)
    ImportOverlays(shell)

    ProfileSheet(
        visible = shell.profileOpen,
        profile = session.profile,
        sampleCount = profileVm.sampleCount.collectAsStateWithLifecycle().value,
        onClose = { shell.profileOpen = false },
        onEdit = {
            shell.profileOpen = false
            shell.editingProfile = true
        },
        onSignOut = {
            shell.profileOpen = false
            shell.tab = Tab.Today
            profileVm.signOut()
        },
        onClearSamples = {
            profileVm.clearSamples()
            shell.notify("Örnek veriler silindi")
        },
        onRestoreSamples = {
            profileVm.restoreSamples()
            shell.notify("Örnek veriler yüklendi")
        },
        onShowcase = {
            shell.profileOpen = false
            shell.showcase = true
        },
    )
}

/** Hesap değiştirilirken uygulama yeniden başlamadan önce görünen geçiş perdesi. */
@Composable
private fun BoxScope.AccountSwitchOverlay(name: String?) {
    val c = Folio.colors
    androidx.compose.animation.AnimatedVisibility(
        name != null,
        Modifier.matchParentSize(),
        enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(250)),
        exit = androidx.compose.animation.fadeOut(),
    ) {
        Box(
            Modifier.fillMaxSize().background(c.bg)
                .clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) {},
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val pulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "sw").animateFloat(
                    0.92f, 1.04f,
                    androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(600), androidx.compose.animation.core.RepeatMode.Reverse),
                    label = "p",
                )
                com.okanm.folio.ui.components.LogoMark(Modifier.graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }, 64.dp)
                androidx.compose.material3.Text(
                    if (name.isNullOrBlank()) "Defterler hazırlanıyor…" else "${firstName(name)} için defterler açılıyor…",
                    Modifier.padding(top = 20.dp),
                    style = Folio.type.hand.copy(fontSize = 22.sp), color = c.muted,
                )
            }
        }
    }
}
