package com.marley.kepler.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.marley.kepler.R
import com.marley.kepler.data.BrainProviderInfo
import com.marley.kepler.data.BrowserStepState
import com.marley.kepler.data.ChatItem
import com.marley.kepler.data.ConnectionState
import com.marley.kepler.data.ConversationSummary
import com.marley.kepler.data.DesktopState
import com.marley.kepler.data.PairingConfig
import com.marley.kepler.data.PairingQrData
import com.marley.kepler.data.PendingAsk
import com.marley.kepler.data.parsePairingQr
import com.marley.kepler.ui.components.MarkdownText
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeplerApp(vm: KeplerViewModel = viewModel()) {
    val conn by vm.connectionState.collectAsStateWithLifecycle()
    val connErr by vm.connectionError.collectAsStateWithLifecycle()
    val pairing by vm.pairing.collectAsStateWithLifecycle()
    val pairingStatus by vm.pairingStatus.collectAsStateWithLifecycle()
    val desktop by vm.desktop.collectAsStateWithLifecycle()
    val chat by vm.chat.collectAsStateWithLifecycle()
    val pendingAsk by vm.pendingAsk.collectAsStateWithLifecycle()
    val browserStep by vm.browserStep.collectAsStateWithLifecycle()
    val localModel by vm.localModel.collectAsStateWithLifecycle()
    val localModels by vm.localModels.collectAsStateWithLifecycle()
    val brains by vm.brains.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                vm.onAppResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showBrainsSheet by remember { mutableStateOf(false) }
    var showPairingSheet by remember { mutableStateOf(false) }
    var showActionsSheet by remember { mutableStateOf(false) }
    var convSearch by remember { mutableStateOf("") }
    var pendingDeleteConv by remember { mutableStateOf<ConversationSummary?>(null) }

    val statusDotColor = when (conn) {
        ConnectionState.CONNECTED -> Color(0xFF22C55E)
        ConnectionState.CONNECTING -> Color(0xFFF59E0B)
        ConnectionState.ERROR -> Color(0xFFEF4444)
        ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.outline
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.kepler_icon_new),
                            contentDescription = "Kepler",
                            modifier = Modifier.size(30.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kepler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusDotColor))
                                Text(
                                    when (conn) {
                                        ConnectionState.CONNECTED -> "Conectado ao PC"
                                        ConnectionState.CONNECTING -> "Conectando…"
                                        ConnectionState.ERROR -> "Falha de conexão"
                                        ConnectionState.DISCONNECTED -> "Desconectado"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            vm.newConversation()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Nova conversa")
                    }

                    OutlinedTextField(
                        value = convSearch,
                        onValueChange = {
                            convSearch = it
                            if (conn == ConnectionState.CONNECTED) vm.listConversations(it)
                        },
                        placeholder = { Text("Buscar conversas") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        trailingIcon = {
                            IconButton(onClick = { if (conn == ConnectionState.CONNECTED) vm.listConversations(convSearch) }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Atualizar", modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        "Recentes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (conversations.isEmpty()) {
                            item {
                                Text(
                                    if (conn == ConnectionState.CONNECTED) "Nenhuma conversa salva ainda."
                                    else "Conecte ao PC para ver seu histórico.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                                )
                            }
                        }
                        items(conversations, key = { it.id }) { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            c.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (c.current) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    selected = c.current,
                                    onClick = {
                                        vm.openConversation(c.id)
                                        scope.launch { drawerState.close() }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { pendingDeleteConv = c },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Excluir conversa",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                        label = { Text("Ações rápidas do PC") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showActionsSheet = true
                        },
                    )
                    NavigationDrawerItem(
                        icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                        label = { Text("Atualizar conexão e modelos") },
                        selected = false,
                        onClick = {
                            vm.refreshConnection()
                            scope.launch { drawerState.close() }
                        },
                    )
                }
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    navigationIcon = {
                        IconButton(onClick = {
                            if (conn == ConnectionState.CONNECTED) vm.refreshDetails()
                            scope.launch { drawerState.open() }
                        }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    },
                    title = {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            onClick = {
                                if (conn == ConnectionState.CONNECTED) {
                                    vm.refreshDetails()
                                    showBrainsSheet = true
                                } else {
                                    showPairingSheet = true
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(statusDotColor))
                                Text(
                                    text = if (conn == ConnectionState.CONNECTED) {
                                        desktop.brainLabel.ifBlank { "Kepler" }
                                    } else {
                                        "Desconectado"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 170.dp),
                                )
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            if (isSpeaking) vm.stopSpeaking() else vm.toggleTts()
                        }) {
                            Icon(
                                if (pairing.ttsEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Voz",
                                tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { vm.newConversation() }) {
                            Icon(Icons.Default.AddComment, contentDescription = "Nova conversa")
                        }
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            ) {
                ModernChatScreen(
                    conn = conn,
                    chat = chat,
                    desktop = desktop,
                    pendingAsk = pendingAsk,
                    browserStep = browserStep,
                    isSpeaking = isSpeaking,
                    onSend = { vm.sendPrompt(it) },
                    onCancel = { vm.cancelDesktop() },
                    onAnswer = { id, allow -> vm.answerConfirm(id, allow) },
                    onSpeak = { vm.speakMessage(it) },
                    onStopSpeak = { vm.stopSpeaking() },
                    onOpenPairing = { showPairingSheet = true },
                    onPauseBrowser = { vm.pauseBrowser() },
                    onResumeBrowser = { vm.resumeBrowser() },
                    onTakeoverBrowser = { vm.takeoverBrowser() },
                )
            }
        }
    }

    if (showBrainsSheet) {
        ModalBottomSheet(onDismissRequest = { showBrainsSheet = false }) {
            BrainPickerSheet(
                activeBrain = desktop.brainName,
                localModel = localModel,
                localModels = localModels,
                brains = brains,
                onRefresh = { vm.refreshConnection() },
                onSelect = { provider, model ->
                    vm.switchBrain(provider, model)
                    showBrainsSheet = false
                },
            )
        }
    }

    if (showActionsSheet) {
        ModalBottomSheet(onDismissRequest = { showActionsSheet = false }) {
            QuickActionsSheet(
                onCommand = {
                    vm.sendPrompt(it)
                    showActionsSheet = false
                },
            )
        }
    }

    if (showPairingSheet) {
        ModalBottomSheet(onDismissRequest = { showPairingSheet = false }) {
            PairingSheet(
                conn = conn,
                error = connErr,
                pairingStatus = pairingStatus,
                pairing = pairing,
                onPairQr = { vm.pairWithQr(it) },
                onPairPin = { url, pin -> vm.pairWithPin(url, pin) },
                onConnect = { url, token, auto -> vm.connect(url, token, auto) },
                onDisconnect = { vm.disconnect() },
                onConnectedClose = { showPairingSheet = false },
            )
        }
    }

    pendingDeleteConv?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteConv = null },
            title = { Text("Excluir conversa?") },
            text = { Text("Isso vai apagar \"${target.title}\" do histórico no PC. Essa ação não pode ser desfeita.") },
            dismissButton = {
                TextButton(onClick = { pendingDeleteConv = null }) {
                    Text("Cancelar")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteConversation(target.id)
                        pendingDeleteConv = null
                    },
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun ModernChatScreen(
    conn: ConnectionState,
    chat: List<ChatItem>,
    desktop: DesktopState,
    pendingAsk: PendingAsk?,
    browserStep: BrowserStepState?,
    isSpeaking: Boolean,
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
    onAnswer: (Int, Boolean) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onOpenPairing: () -> Unit,
    onPauseBrowser: () -> Unit,
    onResumeBrowser: () -> Unit,
    onTakeoverBrowser: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) onSend(spoken)
        }
    }

    LaunchedEffect(chat.size) {
        if (chat.isNotEmpty()) listState.animateScrollToItem(chat.lastIndex)
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        if (browserStep != null) {
            BrowserStepBanner(
                step = browserStep,
                onPause = onPauseBrowser,
                onResume = onResumeBrowser,
                onTakeover = onTakeoverBrowser,
                onCancel = onCancel,
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (chat.isEmpty()) {
                item {
                    EmptyChatHero(
                        conn = conn,
                        onOpenPairing = onOpenPairing,
                        onPickSuggestion = onSend,
                    )
                }
            }
            items(chat, key = { it.id }) { item ->
                when (item) {
                    is ChatItem.UserMessage -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                            modifier = Modifier.widthIn(max = 290.dp),
                        ) {
                            Text(
                                item.text,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }

                    is ChatItem.AssistantMessage -> Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.kepler_icon_new),
                                contentDescription = "Kepler",
                                modifier = Modifier.padding(top = 2.dp).size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (item.text.isBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        Text(
                                            desktop.statusLabel.ifBlank { "Pensando…" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    MarkdownText(markdown = item.text)
                                }
                                if (!item.streaming && item.text.isNotBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = { clipboard.setText(AnnotatedString(item.text)) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = "Copiar",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { if (isSpeaking) onStopSpeak() else onSpeak(item.text) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Ouvir",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is ChatItem.ToolStep -> Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Default.Build,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                buildString {
                                    append(item.name)
                                    if (item.detail.isNotBlank()) append(" · ").append(item.detail)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    is ChatItem.NoticeCard -> Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            item.text,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (pendingAsk != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(pendingAsk.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                    if (pendingAsk.detail.isNotBlank()) {
                        Text(pendingAsk.detail, style = MaterialTheme.typography.bodySmall)
                    }
                    if (pendingAsk.diffPreview.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                pendingAsk.diffPreview,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp),
                                maxLines = 12,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (pendingAsk.level >= 2) {
                        Text(
                            "Ação de nível 2: aprovação permitida apenas localmente no PC.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onAnswer(pendingAsk.id, false) }, modifier = Modifier.weight(1f)) {
                            Text("Negar")
                        }
                        Button(
                            onClick = { onAnswer(pendingAsk.id, true) },
                            enabled = pendingAsk.level < 2,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (pendingAsk.level >= 2) "Apenas no PC" else "Autorizar")
                        }
                    }
                }
            }
        }

        // Composer flutuante estilo pílula (Claude / ChatGPT / Gemini)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Pergunte ao Kepler…") },
                    maxLines = 5,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale seu comando para o Kepler")
                        }
                        runCatching { voiceLauncher.launch(intent) }
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Falar")
                }
                Spacer(Modifier.width(4.dp))
                val canSend = desktop.busy || input.isNotBlank()
                FilledIconButton(
                    onClick = {
                        if (desktop.busy) {
                            onCancel()
                        } else if (input.isNotBlank()) {
                            val txt = input
                            input = ""
                            onSend(txt)
                        }
                    },
                    enabled = canSend,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (desktop.busy) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        if (desktop.busy) Icons.Default.Stop else Icons.Default.ArrowUpward,
                        contentDescription = if (desktop.busy) "Parar" else "Enviar",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyChatHero(
    conn: ConnectionState,
    onOpenPairing: () -> Unit,
    onPickSuggestion: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.kepler_icon_new),
                    contentDescription = "Kepler",
                    modifier = Modifier.size(48.dp),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Como posso ajudar?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                if (conn == ConnectionState.CONNECTED) {
                    "Conectado ao seu desktop · texto, voz e Konstela"
                } else {
                    "Conecte ao Kepler no PC para conversar e controlar tudo"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (conn != ConnectionState.CONNECTED) {
            Button(
                onClick = onOpenPairing,
                shape = RoundedCornerShape(24.dp),
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Conectar ao PC")
            }
        }

        val allSuggestions = remember {
            listOf(
                "Resumir aba" to "Resuma a aba atual do Konstela",
                "Pesquisar preço" to "Compare preços e abra a melhor opção",
                "Status do PC" to "Como está o uso de CPU e RAM no PC?",
                "Controlar mídia" to "Pause a música que está tocando",
                "Próxima música" to "Passe para a próxima faixa no PC",
                "Listar abas" to "Quais abas estão abertas no Konstela?",
                "Área de transferência" to "O que está copiado no meu PC?",
                "Serviços ativos" to "Verifique se o Docker e Ollama estão ativos",
                "Buscar no YouTube" to "Toque uma playlist lo-fi no YouTube",
                "Notícias de hoje" to "Me dê as principais manchetes de hoje",
                "Clima agora" to "Como está a previsão do tempo hoje?",
                "Focar navegador" to "Traga o Konstela para frente na tela",
            )
        }
        var suggestionSeed by remember { mutableStateOf(0) }
        val visibleSuggestions = remember(suggestionSeed) {
            val start = (suggestionSeed * 4) % allSuggestions.size
            (0 until 4).map { allSuggestions[(start + it) % allSuggestions.size] }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            visibleSuggestions.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { (title, prompt) ->
                        Surface(
                            modifier = Modifier.weight(1f).height(94.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            onClick = { onPickSuggestion(prompt) },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            TextButton(
                onClick = { suggestionSeed = (suggestionSeed + 1) % 3 },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Outras sugestões")
            }
        }
    }
}

@Composable
private fun BrowserStepBanner(
    step: BrowserStepState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onTakeover: () -> Unit,
    onCancel: () -> Unit,
) {
    val paused = step.action == "paused" || step.action == "captcha_paused" || step.action == "takeover"
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (step.action == "captcha_paused") {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        },
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    "Konstela · ${step.step}/${step.maxSteps} · ${step.summary.ifBlank { step.title }}",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (paused) {
                    AssistChip(onClick = onResume, label = { Text("Retomar") }, leadingIcon = { Icon(Icons.Default.PlayArrow, null, Modifier.size(14.dp)) })
                } else {
                    AssistChip(onClick = onPause, label = { Text("Pausar") }, leadingIcon = { Icon(Icons.Default.Pause, null, Modifier.size(14.dp)) })
                }
                AssistChip(onClick = onTakeover, label = { Text("Assumir") })
                AssistChip(onClick = onCancel, label = { Text("Parar") }, leadingIcon = { Icon(Icons.Default.Stop, null, Modifier.size(14.dp)) })
            }
        }
    }
}

@Composable
private fun QuickActionsSheet(onCommand: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Ações rápidas no PC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        val items = listOf(
            "Focar Konstela" to "traga o Konstela para frente e me mostre a aba atual",
            "Resumir aba atual" to "resuma a aba atual do Konstela",
            "Listar abas abertas" to "quais abas estão abertas no Konstela?",
            "Pausar mídia" to "pause a música",
            "Próxima faixa" to "próxima música",
            "Uso de CPU e RAM" to "verifique o uso de memória e CPU",
            "Ler área de transferência" to "o que está na área de transferência do PC?",
        )
        items.forEach { (label, cmd) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
                onClick = { onCommand(cmd) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PairingSheet(
    conn: ConnectionState,
    error: String,
    pairingStatus: String,
    pairing: PairingConfig,
    onPairQr: (PairingQrData) -> Unit,
    onPairPin: (String, String) -> Unit,
    onConnect: (String, String, Boolean) -> Unit,
    onDisconnect: () -> Unit,
    onConnectedClose: () -> Unit,
) {
    val context = LocalContext.current
    var serverUrl by remember(pairing.serverUrl) { mutableStateOf(pairing.serverUrl) }
    var pinCode by remember { mutableStateOf("") }
    var token by remember(pairing.token) { mutableStateOf(pairing.token) }
    var autoConnect by remember(pairing.autoConnect) { mutableStateOf(pairing.autoConnect) }
    var scanError by remember { mutableStateOf("") }
    var showAdvanced by remember { mutableStateOf(false) }

    LaunchedEffect(conn) {
        if (conn == ConnectionState.CONNECTED) {
            onConnectedClose()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Conectar ao Kepler Desktop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("1. No PC, abra Configurações › Internet e integrações", style = MaterialTheme.typography.bodySmall)
                Text("2. Deixe \"Usar Tailscale\" desligado se estiver no mesmo Wi-Fi", style = MaterialTheme.typography.bodySmall)
                Text("3. Clique em \"Parear celular\" e aponte a câmera abaixo", style = MaterialTheme.typography.bodySmall)
            }
        }

        Button(
            onClick = {
                scanError = ""
                val options = GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .enableAutoZoom()
                    .build()
                GmsBarcodeScanning.getClient(context, options)
                    .startScan()
                    .addOnSuccessListener { barcode ->
                        val parsed = parsePairingQr(barcode.rawValue.orEmpty())
                        if (parsed != null) {
                            serverUrl = parsed.wsUrl
                            if (parsed.token.isNotBlank()) token = parsed.token
                            onPairQr(parsed)
                        } else {
                            scanError = "QR Code não reconhecido como pareamento do Kepler."
                        }
                    }
                    .addOnFailureListener { exc ->
                        scanError = exc.message ?: "Não foi possível abrir o leitor de QR Code."
                    }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Escanear QR Code do PC", fontWeight = FontWeight.SemiBold)
        }

        if (pairingStatus.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (conn == ConnectionState.CONNECTING) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    }
                    Text(pairingStatus, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        val shownErr = scanError.ifBlank { error }
        if (shownErr.isNotBlank()) {
            Text(
                if (shownErr.contains("failed to connect", ignoreCase = true) || shownErr.contains("timeout", ignoreCase = true)) {
                    "Não foi possível alcançar o PC. Verifique se celular e PC estão no mesmo Wi-Fi (ou Tailscale ligado nos dois)."
                } else {
                    shownErr
                },
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        HorizontalDivider()

        Text("Ou parear manualmente (IP + PIN)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = serverUrl,
            onValueChange = { serverUrl = it },
            label = { Text("IP do PC (ex: 192.168.1.113)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = pinCode,
                onValueChange = { pinCode = it },
                label = { Text("PIN de 6 dígitos") },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
            Button(onClick = { onPairPin(serverUrl, pinCode) }, shape = RoundedCornerShape(14.dp)) {
                Text("Parear")
            }
        }

        if (conn == ConnectionState.CONNECTED || conn == ConnectionState.CONNECTING) {
            OutlinedButton(
                onClick = onDisconnect,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Desconectar")
            }
        }

        TextButton(
            onClick = { showAdvanced = !showAdvanced },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(if (showAdvanced) "Ocultar opções avançadas" else "Opções avançadas")
        }

        if (showAdvanced) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Conectar automaticamente", modifier = Modifier.weight(1f))
                Switch(checked = autoConnect, onCheckedChange = { autoConnect = it })
            }
            if (token.isNotBlank()) {
                OutlinedButton(
                    onClick = { onConnect(serverUrl, token, autoConnect) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Reconectar com aparelho salvo")
                }
            }
            OutlinedTextField(
                value = token,
                onValueChange = { token = it },
                label = { Text("Token do aparelho (automático via QR/PIN)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BrainPickerSheet(
    activeBrain: String,
    localModel: String,
    localModels: List<String>,
    brains: List<BrainProviderInfo>,
    onRefresh: () -> Unit,
    onSelect: (provider: String, model: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Escolher modelo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Atualizar")
            }
        }
        Text("Ollama Local", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        val locals = if (localModels.isNotEmpty()) localModels else listOf(localModel.ifBlank { "local" })
        locals.forEach { m ->
            val isActive = activeBrain == "local" && (m == localModel || localModels.isEmpty())
            Surface(
                tonalElevation = if (isActive) 4.dp else 1.dp,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable { onSelect("local", m) },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(m, fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal)
                    if (isActive) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        val configuredBrains = brains.filter { it.configured }
        if (configuredBrains.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text("APIs na Nuvem", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            configuredBrains.forEach { b ->
                val isActive = activeBrain == b.name
                Surface(
                    tonalElevation = if (isActive) 4.dp else 1.dp,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onSelect(b.name, b.model) },
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("${b.label} (${b.model})", fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal)
                                if (b.paused) {
                                    Text("Em pausa por cota", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (isActive) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        if (b.models.size > 1) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                b.models.take(8).forEach { m ->
                                    AssistChip(
                                        onClick = { onSelect(b.name, m) },
                                        label = { Text(m, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
