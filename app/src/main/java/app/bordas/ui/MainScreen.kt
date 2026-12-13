package app.bordas.ui

import android.content.SharedPreferences
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.bordas.core.Action
import app.bordas.core.ActionType
import app.bordas.core.Config
import app.bordas.core.CustomIntentSpec
import app.bordas.core.Gesture
import app.bordas.core.Prefs
import app.bordas.core.ServiceHelpers
import app.bordas.core.Side
import app.bordas.core.UrlNormalizer
import app.bordas.gestos.BuildConfig
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private sealed interface ModalState {
    data class PickAction(val side: Side, val gesture: Gesture) : ModalState
    data class PickAppForAction(val side: Side, val gesture: Gesture) : ModalState
    data class PickShortcut(val side: Side, val gesture: Gesture) : ModalState
    data class PickAppForActivity(val side: Side, val gesture: Gesture) : ModalState
    data class PickActivity(val side: Side, val gesture: Gesture, val app: AppEntry) : ModalState
    data class InputUrl(val side: Side, val gesture: Gesture, val initialUrl: String, val initialName: String) : ModalState
    data class EditCustomIntent(
        val side: Side,
        val gesture: Gesture,
        val initialSpec: CustomIntentSpec,
        val initialName: String
    ) : ModalState
    data object PickExcludedApp : ModalState
    data object ConfirmReset : ModalState
}

private data class PendingShortcutTarget(
    val side: Side,
    val gesture: Gesture,
    val fallbackLabel: String,
    val appLabel: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = remember(context) { Prefs(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var config by remember { mutableStateOf(prefs.getConfig()) }
    var actions by remember { mutableStateOf(prefs.getAllActions()) }
    var serviceOn by remember { mutableStateOf(ServiceHelpers.isAccessibilityEnabled(context)) }
    var batteryOk by remember { mutableStateOf(ServiceHelpers.isIgnoringBatteryOptimizations(context)) }
    var selectedSide by remember { mutableStateOf(Side.LEFT) }
    var modal by remember { mutableStateOf<ModalState?>(null) }
    var pendingShortcutTarget by remember { mutableStateOf<PendingShortcutTarget?>(null) }

    fun updateConfig(transform: (Config) -> Config) {
        val prevEnabled = config.enabled
        val updated = transform(config)
        config = updated
        prefs.saveConfig(updated)
        if (updated.enabled != prevEnabled) {
            ServiceHelpers.requestTileSync(context)
        }
    }

    fun updateAction(side: Side, gesture: Gesture, action: Action) {
        prefs.setAction(side, gesture, action)
        actions = prefs.getAllActions()
    }

    val shortcutCreatorLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val pending = pendingShortcutTarget
        pendingShortcutTarget = null
        if (pending == null || result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult

        val data = result.data ?: return@rememberLauncherForActivityResult
        @Suppress("DEPRECATION")
        val targetIntent = IntentCompat.getParcelableExtra(
            data,
            Intent.EXTRA_SHORTCUT_INTENT,
            Intent::class.java
        )
        if (targetIntent == null) {
            scope.launch {
                snackbarHostState.showSnackbar("O app não retornou um atalho válido.")
            }
            return@rememberLauncherForActivityResult
        }

        @Suppress("DEPRECATION")
        val returnedName = data.getStringExtra(Intent.EXTRA_SHORTCUT_NAME)?.trim().orEmpty()
        val finalName = when {
            returnedName.isNotEmpty() &&
                !returnedName.equals(pending.appLabel, ignoreCase = true) &&
                !returnedName.contains(pending.appLabel, ignoreCase = true) ->
                "${pending.appLabel} · $returnedName"
            returnedName.isNotEmpty() -> returnedName
            else -> pending.fallbackLabel
        }
        val uri = targetIntent.toUri(Intent.URI_INTENT_SCHEME)
        updateAction(
            pending.side,
            pending.gesture,
            Action(ActionType.OPEN_SHORTCUT, param = uri, name = finalName)
        )
        scope.launch {
            snackbarHostState.showSnackbar("Atalho salvo: $finalName")
        }
    }

    // Stay in sync when returning from Settings or when the Quick Settings Tile toggles state
    DisposableEffect(lifecycleOwner, prefs) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                serviceOn = ServiceHelpers.isAccessibilityEnabled(context)
                batteryOk = ServiceHelpers.isIgnoringBatteryOptimizations(context)
                config = prefs.getConfig()
                actions = prefs.getAllActions()
            }
        }
        val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            config = prefs.getConfig()
            actions = prefs.getAllActions()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        prefs.prefs.registerOnSharedPreferenceChangeListener(prefListener)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            prefs.prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(32.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Swipe,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Bordas",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    StatusChip(
                        serviceOn = serviceOn,
                        enabled = config.enabled,
                        dryRun = config.dryRun
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Setup / Permissions Checklist (only shown when action is needed)
            if (!serviceOn || !batteryOk) {
                item(key = "setup_card") {
                    SetupCard(
                        serviceOn = serviceOn,
                        batteryOk = batteryOk,
                        onOpenAccessibility = { ServiceHelpers.openAccessibilitySettings(context) },
                        onOpenBattery = { ServiceHelpers.openBatteryOptimizationSettings(context) },
                        onOpenAppInfo = { ServiceHelpers.openAppDetails(context) }
                    )
                }
            }

            // 2. Hero Status Toggle Card
            if (serviceOn) {
                item(key = "hero_status") {
                    HeroStatusCard(
                        config = config,
                        onToggleEnabled = { newEnabled ->
                            val updated = config.copy(enabled = newEnabled)
                            config = updated
                            prefs.saveConfig(updated)
                            ServiceHelpers.requestTileSync(context)
                        }
                    )
                }
            }

            // 3. Gestures Configuration Card
            item(key = "gestures_card") {
                SectionCard(
                    icon = Icons.Rounded.Gesture,
                    title = "Gestos",
                    subtitle = "Toque num gesto para escolher o que ele faz."
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        Side.entries.forEachIndexed { index, side ->
                            SegmentedButton(
                                selected = selectedSide == side,
                                onClick = { selectedSide = side },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = Side.entries.size
                                ),
                                icon = {
                                    SegmentedButtonDefaults.Icon(active = selectedSide == side)
                                }
                            ) {
                                Text(side.label)
                            }
                        }
                    }

                    val sideEnabled = config.isSideEnabled(selectedSide)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Usar a borda ${selectedSide.label.lowercase()}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (sideEnabled) "Alça ativa neste lado" else "Alça desativada neste lado",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BordasSwitch(
                            checked = sideEnabled,
                            onCheckedChange = { checked ->
                                updateConfig { cfg ->
                                    if (selectedSide == Side.LEFT) cfg.copy(leftOn = checked)
                                    else cfg.copy(rightOn = checked)
                                }
                            }
                        )
                    }

                    GestureFanDiagram(
                        side = selectedSide,
                        sideEnabled = sideEnabled,
                        actions = actions,
                        onGestureClick = { gesture ->
                            modal = ModalState.PickAction(selectedSide, gesture)
                        }
                    )

                    AnimatedVisibility(
                        visible = config.longGestures,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        LongGesturesSection(
                            side = selectedSide,
                            sideEnabled = sideEnabled,
                            actions = actions,
                            onGestureClick = { gesture ->
                                modal = ModalState.PickAction(selectedSide, gesture)
                            }
                        )
                    }

                    // Quick mirror utility button
                    val targetSide = selectedSide.opposite()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                prefs.mirrorSide(from = selectedSide, to = targetSide)
                                actions = prefs.getAllActions()
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Gestos copiados para a borda ${targetSide.label.lowercase()}."
                                    )
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar para ${targetSide.label.lowercase()}")
                        }
                    }
                }
            }

            // 4. Handle Position & Appearance Card
            item(key = "handle_card") {
                SectionCard(
                    icon = Icons.Rounded.Straighten,
                    title = "Alça",
                    subtitle = "Onde ela fica e como aparece. As mudanças valem na hora."
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PhoneHandlePreview(config = config)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SliderSetting(
                                title = "Posição",
                                value = config.position,
                                range = 5..95,
                                valueLabel = "${config.position}%",
                                onValueChange = { v -> updateConfig { it.copy(position = v) } }
                            )
                            SliderSetting(
                                title = "Altura",
                                value = config.heightDp,
                                range = 60..600,
                                valueLabel = "${config.heightDp} dp",
                                onValueChange = { v -> updateConfig { it.copy(heightDp = v) } }
                            )
                        }
                    }

                    AnimatedVisibility(visible = config.heightDp > 200) {
                        InlineBanner(
                            icon = Icons.Rounded.WarningAmber,
                            text = "Acima de 200 dp o \"voltar\" da navegação por gestos do Android pode disputar com a alça.",
                            isWarning = true
                        )
                    }

                    SliderSetting(
                        title = "Largura da área de toque",
                        value = config.widthDp,
                        range = 4..40,
                        valueLabel = "${config.widthDp} dp",
                        onValueChange = { v -> updateConfig { it.copy(widthDp = v) } }
                    )

                    SliderSetting(
                        title = "Visibilidade",
                        value = config.handleAlpha,
                        range = 0..100,
                        valueLabel = if (config.handleAlpha == 0) "invisível" else "${config.handleAlpha}%",
                        onValueChange = { v -> updateConfig { it.copy(handleAlpha = v) } }
                    )

                    InlineBanner(
                        icon = Icons.Rounded.Visibility,
                        text = "Em 0% a alça fica invisível, mas continua funcionando.",
                        isWarning = false
                    )
                }
            }

            // 5. Sensitivity & Feedback Card
            item(key = "sensitivity_card") {
                SectionCard(
                    icon = Icons.Rounded.Tune,
                    title = "Sensibilidade e retorno"
                ) {
                    SliderSetting(
                        title = "Distância mínima do gesto",
                        value = config.shortDp,
                        range = 16..120,
                        valueLabel = "${config.shortDp} dp",
                        onValueChange = { v -> updateConfig { it.copy(shortDp = v) } }
                    )

                    SubtleDivider()

                    ToggleSettingRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Mostrar a seta do gesto",
                        subtitle = "Ondulação com setinha saindo da borda, como o voltar do Android",
                        checked = config.showFeedback,
                        onCheckedChange = { v -> updateConfig { it.copy(showFeedback = v) } }
                    )

                    SubtleDivider()

                    ToggleSettingRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Vibrar",
                        subtitle = if (config.longGestures) {
                            "1 toque = gesto curto, 2º mais forte = longo"
                        } else {
                            "Vibra quando o gesto é reconhecido"
                        },
                        checked = config.haptic,
                        onCheckedChange = { v -> updateConfig { it.copy(haptic = v) } }
                    )

                    SubtleDivider()

                    ToggleSettingRow(
                        icon = Icons.Rounded.Swipe,
                        title = "Gestos longos",
                        subtitle = "Arrastar mais longe no reto e nas diagonais vira outro gesto",
                        checked = config.longGestures,
                        onCheckedChange = { v -> updateConfig { it.copy(longGestures = v) } }
                    )

                    AnimatedVisibility(visible = config.longGestures) {
                        Column {
                            Spacer(modifier = Modifier.height(6.dp))
                            SliderSetting(
                                title = "Gesto longo a partir de",
                                value = config.longPct,
                                range = 15..80,
                                valueLabel = "${config.longPct}% da tela",
                                onValueChange = { v -> updateConfig { it.copy(longPct = v) } }
                            )
                        }
                    }

                    SubtleDivider()

                    ToggleSettingRow(
                        icon = Icons.Rounded.KeyboardHide,
                        title = "Esconder com o teclado",
                        subtitle = "A alça some enquanto o teclado está por cima dela, para não atrapalhar a digitação",
                        checked = config.hideOnKeyboard,
                        onCheckedChange = { v -> updateConfig { it.copy(hideOnKeyboard = v) } }
                    )

                    SubtleDivider()

                    ToggleSettingRow(
                        icon = Icons.Rounded.ScreenRotation,
                        title = "Funcionar na horizontal",
                        subtitle = "Desligado = não atrapalha vídeos e jogos",
                        checked = config.landscape,
                        onCheckedChange = { v -> updateConfig { it.copy(landscape = v) } }
                    )

                    SubtleDivider()

                    ToggleSettingRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Avisar o nome da ação",
                        subtitle = "Mostra uma mensagem rápida a cada gesto",
                        checked = config.showToast,
                        onCheckedChange = { v -> updateConfig { it.copy(showToast = v) } }
                    )
                }
            }

            // 6. Excluded Apps Card
            item(key = "excluded_card") {
                SectionCard(
                    icon = Icons.Rounded.PauseCircleOutline,
                    title = "Pausar nestes apps",
                    subtitle = "As alças somem enquanto um destes apps está aberto. Bom para jogos."
                ) {
                    if (config.excluded.isEmpty()) {
                        Text(
                            text = "Nenhum app por enquanto.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            config.excluded.sorted().forEach { pkg ->
                                ExcludedAppRow(
                                    packageName = pkg,
                                    onRemove = {
                                        updateConfig { it.copy(excluded = it.excluded - pkg) }
                                    }
                                )
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { modal = ModalState.PickExcludedApp },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Adicionar app")
                    }
                }
            }

            // 7. Test Mode Card
            item(key = "test_mode_card") {
                TestModeCard(
                    serviceOn = serviceOn,
                    dryRun = config.dryRun,
                    onToggleDryRun = { v -> updateConfig { it.copy(dryRun = v) } }
                )
            }

            // 8. Tips, Obtainium & Reset Footer Card
            item(key = "tips_footer_card") {
                SectionCard(
                    icon = Icons.Rounded.Lightbulb,
                    title = "Dicas"
                ) {
                    TipItem("Comece o gesto em cima da alça e arraste: reto, nas diagonais, ou para cima e para baixo rente à borda.")
                    TipItem("Puxe as configurações rápidas e adicione o bloco \"Gestos de borda\" para pausar e ligar sem abrir o app.")
                    TipItem("Se o \"voltar\" do sistema aparecer no lugar do seu gesto, deixe a alça com até 200 dp ou reduza a sensibilidade do gesto de voltar nas configurações de navegação.")
                    TipItem("\"Ação / atalho de um app\" abre direto funções internas (como Pagar, Pix, Nova conversa) ou fluxos do Automate. Para automações avançadas, use \"Intent ou Broadcast\".")
                    TipItem("\"Abrir uma tela de um app\" abre telas internas, como o leitor de QR do sistema: busque por scan ou qr.")

                    Spacer(modifier = Modifier.height(4.dp))

                    FilledTonalButton(
                        onClick = { ServiceHelpers.openObtainium(context) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Receber atualizações pelo Obtainium")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            onClick = { modal = ModalState.ConfirmReset },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar padrão")
                        }

                        Text(
                            text = "Bordas ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Active Modal / BottomSheet / Dialog handling
    when (val current = modal) {
        null -> Unit

        is ModalState.PickAction -> {
            val existing = actions[current.side to current.gesture] ?: Action.NONE
            ActionPickerSheet(
                title = "${current.gesture.arrow(current.side)}  ${current.gesture.label}",
                subtitle = "Borda ${current.side.label.lowercase()}",
                currentType = existing.type,
                onDismiss = { modal = null },
                onSelect = { selectedType ->
                    when (selectedType) {
                        ActionType.OPEN_APP -> {
                            modal = ModalState.PickAppForAction(current.side, current.gesture)
                        }
                        ActionType.OPEN_SHORTCUT -> {
                            modal = ModalState.PickShortcut(current.side, current.gesture)
                        }
                        ActionType.OPEN_ACTIVITY -> {
                            modal = ModalState.PickAppForActivity(current.side, current.gesture)
                        }
                        ActionType.OPEN_URL -> {
                            val initUrl = if (existing.type == ActionType.OPEN_URL) existing.param else ""
                            val initName = if (existing.type == ActionType.OPEN_URL) existing.name else ""
                            modal = ModalState.InputUrl(current.side, current.gesture, initUrl, initName)
                        }
                        ActionType.CUSTOM_INTENT -> {
                            val initSpec = if (existing.type == ActionType.CUSTOM_INTENT) {
                                CustomIntentSpec.deserialize(existing.param) ?: CustomIntentSpec()
                            } else {
                                CustomIntentSpec()
                            }
                            val initName = if (existing.type == ActionType.CUSTOM_INTENT) existing.name else ""
                            modal = ModalState.EditCustomIntent(
                                current.side,
                                current.gesture,
                                initSpec,
                                initName
                            )
                        }
                        else -> {
                            updateAction(current.side, current.gesture, Action(selectedType))
                            modal = null
                        }
                    }
                }
            )
        }

        is ModalState.PickAppForAction -> {
            AppPickerSheet(
                title = "Escolha o app",
                includeAllPackages = false,
                onDismiss = { modal = null },
                onSelect = { app ->
                    updateAction(
                        current.side,
                        current.gesture,
                        Action(ActionType.OPEN_APP, param = app.packageName, name = app.label)
                    )
                    modal = null
                }
            )
        }

        is ModalState.PickShortcut -> {
            AppShortcutPickerSheet(
                onDismiss = { modal = null },
                onSelectShortcut = { shortcut ->
                    val label = if (shortcut.label.contains(shortcut.appLabel, ignoreCase = true)) {
                        shortcut.label
                    } else {
                        "${shortcut.appLabel} · ${shortcut.label}"
                    }
                    updateAction(
                        current.side,
                        current.gesture,
                        Action(ActionType.OPEN_SHORTCUT, param = shortcut.intentUri, name = label)
                    )
                    modal = null
                },
                onSelectCreator = { creator ->
                    modal = null
                    pendingShortcutTarget = PendingShortcutTarget(
                        side = current.side,
                        gesture = current.gesture,
                        fallbackLabel = creator.label,
                        appLabel = creator.appLabel
                    )
                    val createIntent = Intent(Intent.ACTION_CREATE_SHORTCUT)
                        .setComponent(ComponentName(creator.packageName, creator.className))
                    val launched = runCatching {
                        shortcutCreatorLauncher.launch(createIntent)
                        true
                    }.getOrDefault(false)
                    if (!launched) {
                        pendingShortcutTarget = null
                        scope.launch {
                            snackbarHostState.showSnackbar("Não foi possível abrir o seletor de ${creator.appLabel}.")
                        }
                    }
                }
            )
        }

        is ModalState.PickAppForActivity -> {
            AppPickerSheet(
                title = "De qual app é a tela?",
                includeAllPackages = true,
                onDismiss = { modal = null },
                onSelect = { app ->
                    modal = ModalState.PickActivity(current.side, current.gesture, app)
                }
            )
        }

        is ModalState.PickActivity -> {
            ActivityPickerSheet(
                app = current.app,
                onDismiss = { modal = null },
                onSelect = { act ->
                    val component = "${current.app.packageName}/${act.className}"
                    val shortName = act.className.substringAfterLast('.')
                    val label = if (act.label.isNotBlank() && act.label != current.app.label) {
                        "${current.app.label} (${act.label})"
                    } else {
                        "${current.app.label} ($shortName)"
                    }
                    updateAction(
                        current.side,
                        current.gesture,
                        Action(ActionType.OPEN_ACTIVITY, param = component, name = label)
                    )
                    modal = null
                }
            )
        }

        is ModalState.InputUrl -> {
            UrlInputDialog(
                initialUrl = current.initialUrl,
                initialName = current.initialName,
                onDismiss = { modal = null },
                onSave = { rawUrl, name ->
                    val trimmed = rawUrl.trim()
                    val finalParam = if (trimmed.startsWith("intent:", ignoreCase = true)) {
                        trimmed
                    } else {
                        UrlNormalizer.normalize(trimmed)
                    }
                    updateAction(
                        current.side,
                        current.gesture,
                        Action(ActionType.OPEN_URL, param = finalParam, name = name)
                    )
                    modal = null
                }
            )
        }

        is ModalState.EditCustomIntent -> {
            CustomIntentSheet(
                initialSpec = current.initialSpec,
                initialName = current.initialName,
                onDismiss = { modal = null },
                onSave = { spec, customName ->
                    updateAction(
                        current.side,
                        current.gesture,
                        Action(
                            type = ActionType.CUSTOM_INTENT,
                            param = spec.serialize(),
                            name = customName
                        )
                    )
                    modal = null
                }
            )
        }

        ModalState.PickExcludedApp -> {
            AppPickerSheet(
                title = "Escolha o app",
                includeAllPackages = false,
                excludePackages = config.excluded,
                onDismiss = { modal = null },
                onSelect = { app ->
                    updateConfig { it.copy(excluded = it.excluded + app.packageName) }
                    modal = null
                }
            )
        }

        ModalState.ConfirmReset -> {
            ConfirmResetDialog(
                onDismiss = { modal = null },
                onConfirm = {
                    prefs.resetAll()
                    config = prefs.getConfig()
                    actions = prefs.getAllActions()
                    ServiceHelpers.requestTileSync(context)
                    modal = null
                    scope.launch {
                        snackbarHostState.showSnackbar("Configurações restauradas ao padrão.")
                    }
                }
            )
        }
    }
}

@Composable
private fun StatusChip(serviceOn: Boolean, enabled: Boolean, dryRun: Boolean) {
    val label = when {
        !serviceOn -> "Desligado"
        dryRun -> "Modo teste"
        enabled -> "Ativo"
        else -> "Pausado"
    }
    val container = when {
        !serviceOn -> MaterialTheme.colorScheme.errorContainer
        dryRun -> MaterialTheme.colorScheme.tertiaryContainer
        enabled -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = when {
        !serviceOn -> MaterialTheme.colorScheme.onErrorContainer
        dryRun -> MaterialTheme.colorScheme.onTertiaryContainer
        enabled -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dot = when {
        !serviceOn -> MaterialTheme.colorScheme.error
        dryRun -> MaterialTheme.colorScheme.tertiary
        enabled -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        shape = CircleShape,
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun HeroStatusCard(
    config: Config,
    onToggleEnabled: (Boolean) -> Unit
) {
    val active = config.enabled
    val containerColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "hero_bg"
    )
    val badgeColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outline
        },
        label = "hero_badge"
    )

    val activeSides = buildList {
        if (config.leftOn) add("esquerda")
        if (config.rightOn) add("direita")
    }
    val subtitle = when {
        !active -> "Toque para ligar"
        activeSides.isEmpty() -> "Nenhuma borda ativa"
        else -> buildString {
            append("Borda ")
            append(activeSides.joinToString(" e "))
            if (config.excluded.isNotEmpty()) {
                append(" · pausa em ${config.excluded.size} app(s)")
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleEnabled(!active) }
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                color = badgeColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Swipe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (active) "Gestos ligados" else "Gestos pausados",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (active) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (active) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            BordasSwitch(
                checked = active,
                onCheckedChange = onToggleEnabled
            )
        }
    }
}

@Composable
private fun SetupCard(
    serviceOn: Boolean,
    batteryOk: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Falta pouco",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            SetupStepRow(
                done = serviceOn,
                icon = Icons.Rounded.AccessibilityNew,
                title = "Ligar o serviço de acessibilidade",
                description = "É ele que coloca a alça por cima dos apps e executa as ações. Só recebe os toques na alça e vê se o teclado está aberto; não lê o conteúdo da tela.",
                actionLabel = "Abrir Acessibilidade",
                onAction = onOpenAccessibility
            )

            SubtleDivider()

            SetupStepRow(
                done = batteryOk,
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Não deixar a bateria desligar os gestos",
                description = "No Honor, também coloque o Bordas em Bateria › Inicialização de apps › Gerenciar manualmente.",
                actionLabel = "Liberar bateria",
                onAction = onOpenBattery,
                secondaryAction = {
                    TextButton(onClick = onOpenAppInfo) {
                        Text("Informações do app")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun SetupStepRow(
    done: Boolean,
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    secondaryAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else icon,
            contentDescription = null,
            tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (done) {
                Text(
                    text = "Pronto",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(actionLabel)
                    }
                    secondaryAction?.invoke()
                }
            }
        }
    }
}

@Composable
private fun LongGesturesSection(
    side: Side,
    sideEnabled: Boolean,
    actions: Map<Pair<Side, Gesture>, Action>,
    onGestureClick: (Gesture) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "GESTOS LONGOS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "Arraste mais longe",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Gesture.longGestures.forEachIndexed { idx, gesture ->
                if (idx > 0) SubtleDivider()
                val action = actions[side to gesture] ?: Action.NONE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = sideEnabled) { onGestureClick(gesture) }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionIconBadge(
                        action = action,
                        enabled = sideEnabled,
                        size = 40.dp,
                        accentTertiary = true
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${gesture.arrow(side)}  ${gesture.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = action.displayLabel(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (action.type == ActionType.NONE) FontWeight.Normal else FontWeight.SemiBold,
                            color = if (sideEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TestModeCard(
    serviceOn: Boolean,
    dryRun: Boolean,
    onToggleDryRun: (Boolean) -> Unit
) {
    val active = serviceOn && dryRun
    val borderColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        label = "test_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        label = "test_bg"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(if (active) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = if (active) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Testar os gestos",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                BordasSwitch(
                    checked = active,
                    enabled = serviceOn,
                    onCheckedChange = onToggleDryRun
                )
            }

            Text(
                text = if (serviceOn) {
                    "Faça os gestos aqui: a seta e o nome da ação aparecem, mas nada é executado. Desliga sozinho ao sair do app."
                } else {
                    "Ligue o serviço de acessibilidade para testar."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = active) {
                InlineBanner(
                    icon = Icons.Rounded.Swipe,
                    text = "Modo de teste ativo — deslize a partir das bordas da tela agora para experimentar.",
                    isWarning = true
                )
            }
        }
    }
}

@Composable
private fun ExcludedAppRow(
    packageName: String,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    var appSummary by remember(packageName) { mutableStateOf<AppEntry?>(null) }
    LaunchedEffect(packageName) {
        appSummary = AppRepository.loadAppSummary(context, packageName)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val icon = appSummary?.icon
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(9.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = appSummary?.label ?: packageName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (appSummary != null && appSummary?.label != packageName) {
                    Text(
                        text = packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remover",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun SliderSetting(
    title: String,
    value: Int,
    range: IntRange,
    valueLabel: String,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { raw -> onValueChange(raw.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        )
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        BordasSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun BordasSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        }
    )
}

@Composable
private fun InlineBanner(
    icon: ImageVector,
    text: String,
    isWarning: Boolean
) {
    val container = if (isWarning) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val tint = if (isWarning) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isWarning) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun TipItem(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SubtleDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
}
