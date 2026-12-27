package com.marley.kepler.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.marley.kepler.R
import com.marley.kepler.data.BrainProviderInfo
import com.marley.kepler.data.ChatItem
import com.marley.kepler.data.ConnectionState
import com.marley.kepler.data.ConversationSummary
import com.marley.kepler.data.DesktopState
import com.marley.kepler.data.PairingConfig
import com.marley.kepler.data.PairingQrData
import com.marley.kepler.data.PendingAsk
import com.marley.kepler.data.RemoteDeviceLog
import com.marley.kepler.data.parsePairingQr
import com.marley.kepler.ui.components.MarkdownText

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
    val remoteLog by vm.remoteLog.collectAsStateWithLifecycle()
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
    val localModel by vm.localModel.collectAsStateWithLifecycle()
    val localModels by vm.localModels.collectAsStateWithLifecycle()
    val brains by vm.brains.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showBrainsSheet by remember { mutableStateOf(false) }
    var showConversationsSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        IconButton(
                            onClick = {
                                if (conn == ConnectionState.CONNECTED) vm.refreshDetails()
                                showConversationsSheet = true
                            },
                        ) {
                            Icon(Icons.Default.History, contentDescription = "Conversas")
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable(enabled = conn == ConnectionState.CONNECTED) {
                            vm.refreshDetails()
                            showBrainsSheet = true
                        },
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_kepler_brand),
                            contentDescription = "Kepler",
                            modifier = Modifier.size(26.dp),
                        )
                        Column {
                            Text("Kepler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = when (conn) {
                                    ConnectionState.CONNECTED -> "${desktop.brainLabel} ▾"
                                    ConnectionState.CONNECTING -> "Conectando ao PC…"
                                    ConnectionState.ERROR -> "Erro de conexão"
                                    ConnectionState.DISCONNECTED -> "Desktop desconectado"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (conn == ConnectionState.CONNECTED) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (isSpeaking) vm.stopSpeaking() else vm.toggleTts()
                    }) {
                        Icon(
                            imageVector = if (pairing.ttsEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (pairing.ttsEnabled) "Voz no celular ativa" else "Voz no celular desativada",
                            tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val badgeColor = when (conn) {
                        ConnectionState.CONNECTED -> MaterialTheme.colorScheme.secondary
                        ConnectionState.CONNECTING -> MaterialTheme.colorScheme.tertiary
                        ConnectionState.ERROR -> MaterialTheme.colorScheme.error
                        ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.outline
                    }
                    Badge(containerColor = badgeColor, modifier = Modifier.padding(end = 12.dp))
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = null) },
                    label = { Text("Conversa") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.Devices, contentDescription = null) },
                    label = { Text("Controle") },
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Default.Link, contentDescription = null) },
                    label = { Text("Parear") },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            when (tab) {
                0 -> ChatTab(
                    chat = chat,
                    desktop = desktop,
                    pendingAsk = pendingAsk,
                    isSpeaking = isSpeaking,
                    onSend = { vm.sendPrompt(it) },
                    onCancel = { vm.cancelDesktop() },
                    onAnswer = { id, allow -> vm.answerConfirm(id, allow) },
                    onSpeak = { vm.speakMessage(it) },
                    onStopSpeak = { vm.stopSpeaking() },
                )
                1 -> RemoteControlTab(
                    conn = conn,
                    desktop = desktop,
                    remoteLog = remoteLog,
                    onCommand = { vm.sendPrompt(it) },
                    onOpenBrains = {
                        vm.refreshDetails()
                        showBrainsSheet = true
                    },
                    onOpenConversations = {
                        vm.refreshDetails()
                        showConversationsSheet = true
                    },
                    onOpenPair = { tab = 2 },
                )
                else -> PairingTab(
                    conn = conn,
                    error = connErr,
                    pairingStatus = pairingStatus,
                    pairing = pairing,
                    onPairQr = { vm.pairWithQr(it) },
                    onPairPin = { url, pin -> vm.pairWithPin(url, pin) },
                    onConnect = { url, token, auto -> vm.connect(url, token, auto) },
                    onDisconnect = { vm.disconnect() },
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
                onSelect = { provider, model ->
                    vm.switchBrain(provider, model)
                    showBrainsSheet = false
                },
            )
        }
    }

    if (showConversationsSheet) {
        ModalBottomSheet(onDismissRequest = { showConversationsSheet = false }) {
            ConversationsSheet(
                conversations = conversations,
                onRefresh = { vm.listConversations(it) },
                onOpen = { id ->
                    vm.openConversation(id)
                    showConversationsSheet = false
                    tab = 0
                },
                onNew = {
                    vm.newConversation()
                    showConversationsSheet = false
                    tab = 0
                },
                onClear = {
                    vm.clearConversation()
                    showConversationsSheet = false
                },
            )
        }
    }
}

@Composable
private fun ChatTab(
    chat: List<ChatItem>,
    desktop: DesktopState,
    pendingAsk: PendingAsk?,
    isSpeaking: Boolean,
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
    onAnswer: (Int, Boolean) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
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
        if (desktop.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "Resuma a aba do Konstela",
                "Abra visualmente no Konstela",
                "Como está o sistema no PC?",
                "Pause a música no PC",
            ).forEach { quick ->
                AssistChip(
                    onClick = { onSend(quick) },
                    label = { Text(quick, maxLines = 1) },
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (chat.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Kepler Remoto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Peça por texto ou voz aqui no celular: o Kepler decide quando responder rápido em headless ou ir visualmente ao Konstela e trazer os resultados.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            items(chat, key = { it.id }) { item ->
                when (item) {
                    is ChatItem.UserMessage -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(
                                item.text,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    is ChatItem.AssistantMessage -> Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (item.text.isBlank()) {
                                Text("…", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                MarkdownText(markdown = item.text)
                            }
                            if (!item.streaming && item.text.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    IconButton(
                                        onClick = { if (isSpeaking) onStopSpeak() else onSpeak(item.text) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            if (isSpeaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Ouvir resposta",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(item.text)) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copiar resposta",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is ChatItem.ToolStep -> Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                buildString {
                                    append(item.name)
                                    if (item.detail.isNotBlank()) append(" · ").append(item.detail)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    is ChatItem.NoticeCard -> Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            item.text,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        if (pendingAsk != null) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pendingAsk.label, fontWeight = FontWeight.SemiBold)
                    if (pendingAsk.detail.isNotBlank()) {
                        Text(pendingAsk.detail, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onAnswer(pendingAsk.id, false) }) { Text("Negar") }
                        Button(onClick = { onAnswer(pendingAsk.id, true) }) { Text("Autorizar") }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Peça ao Kepler no PC…") },
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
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
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Falar")
            }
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
            ) {
                Icon(
                    if (desktop.busy) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                    contentDescription = if (desktop.busy) "Cancelar" else "Enviar",
                )
            }
        }
    }
}

@Composable
private fun RemoteControlTab(
    conn: ConnectionState,
    desktop: DesktopState,
    remoteLog: List<RemoteDeviceLog>,
    onCommand: (String) -> Unit,
    onOpenBrains: () -> Unit,
    onOpenConversations: () -> Unit,
    onOpenPair: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Kepler no Desktop", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Estado: ${conn.name} · Cérebro: ${desktop.brainLabel}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (conn != ConnectionState.CONNECTED) {
                            Button(onClick = onOpenPair) { Text("Configurar pareamento") }
                        } else {
                            OutlinedButton(onClick = onOpenBrains) {
                                Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Trocar cérebro")
                            }
                            OutlinedButton(onClick = onOpenConversations) {
                                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Conversas")
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("Navegador Konstela (Visual)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onCommand("traga o Konstela para frente e me mostre a aba atual") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Focar Konstela")
                    }
                    OutlinedButton(onClick = { onCommand("resuma a aba atual do Konstela") }, modifier = Modifier.weight(1f)) {
                        Text("Resumir aba")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onCommand("quais abas estão abertas no Konstela?") }, modifier = Modifier.weight(1f)) {
                        Text("Listar abas")
                    }
                    OutlinedButton(onClick = { onCommand("feche as outras abas do Konstela mantendo só a atual") }, modifier = Modifier.weight(1f)) {
                        Text("Fechar extras")
                    }
                }
            }
        }
        item {
            Text("Mídia & Sistema no PC", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onCommand("pause a música") }, modifier = Modifier.weight(1f)) {
                        Text("Pausar mídia")
                    }
                    OutlinedButton(onClick = { onCommand("próxima música") }, modifier = Modifier.weight(1f)) {
                        Text("Próxima faixa")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onCommand("verifique o uso de memória e CPU") }, modifier = Modifier.weight(1f)) {
                        Text("CPU / RAM")
                    }
                    OutlinedButton(onClick = { onCommand("o que está na área de transferência do PC?") }, modifier = Modifier.weight(1f)) {
                        Text("Ler clipboard PC")
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Text("Registro bidirecional recente", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        items(remoteLog, key = { it.id }) { entry ->
            Surface(
                tonalElevation = 1.dp,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(entry.direction, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(entry.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PairingTab(
    conn: ConnectionState,
    error: String,
    pairingStatus: String,
    pairing: PairingConfig,
    onPairQr: (PairingQrData) -> Unit,
    onPairPin: (String, String) -> Unit,
    onConnect: (String, String, Boolean) -> Unit,
    onDisconnect: () -> Unit,
) {
    val context = LocalContext.current
    var serverUrl by remember(pairing.serverUrl) { mutableStateOf(pairing.serverUrl) }
    var pinCode by remember { mutableStateOf("") }
    var token by remember(pairing.token) { mutableStateOf(pairing.token) }
    var autoConnect by remember(pairing.autoConnect) { mutableStateOf(pairing.autoConnect) }
    var scanError by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Pareamento rápido", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "Rode /remote no Kepler (Desktop ou kp code no terminal) e escaneie o QR Code para conectar em 1 toque, ou digite o IP e o PIN criptografado de 6 dígitos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Ler QR Code único do PC")
        }

        OutlinedTextField(
            value = serverUrl,
            onValueChange = { serverUrl = it },
            label = { Text("Endereço do PC (ws://IP:8765/ws)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = pinCode,
                onValueChange = { pinCode = it },
                label = { Text("PIN do PC (ex: 482-910)") },
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            Button(onClick = { onPairPin(serverUrl, pinCode) }) {
                Text("Parear PIN")
            }
        }

        if (pairingStatus.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(pairingStatus, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
        }

        HorizontalDivider()

        OutlinedTextField(
            value = token,
            onValueChange = { token = it },
            label = { Text("Token salvo do aparelho") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Conectar automaticamente ao abrir", modifier = Modifier.weight(1f))
            Switch(checked = autoConnect, onCheckedChange = { autoConnect = it })
        }
        val shownErr = scanError.ifBlank { error }
        if (shownErr.isNotBlank()) {
            Text(shownErr, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onConnect(serverUrl, token, autoConnect) }) {
                Text(if (conn == ConnectionState.CONNECTED) "Reconectar" else "Conectar")
            }
            if (conn == ConnectionState.CONNECTED || conn == ConnectionState.CONNECTING) {
                OutlinedButton(onClick = onDisconnect) { Text("Desconectar") }
            }
        }
    }
}

@Composable
private fun BrainPickerSheet(
    activeBrain: String,
    localModel: String,
    localModels: List<String>,
    brains: List<BrainProviderInfo>,
    onSelect: (provider: String, model: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Trocar cérebro do Kepler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("Ollama Local", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        val locals = if (localModels.isNotEmpty()) localModels else listOf(localModel.ifBlank { "local" })
        locals.forEach { m ->
            val isActive = activeBrain == "local" && (m == localModel || localModels.isEmpty())
            Surface(
                tonalElevation = if (isActive) 4.dp else 1.dp,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().clickable { onSelect("local", m) },
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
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
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onSelect(b.name, b.model) },
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

@Composable
private fun ConversationsSheet(
    conversations: List<ConversationSummary>,
    onRefresh: (String) -> Unit,
    onOpen: (String) -> Unit,
    onNew: () -> Unit,
    onClear: () -> Unit,
) {
    var search by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Conversas no PC", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row {
                TextButton(onClick = onNew) {
                    Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nova")
                }
                TextButton(onClick = onClear) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Limpar")
                }
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = {
                search = it
                onRefresh(it)
            },
            label = { Text("Buscar conversa") },
            trailingIcon = {
                IconButton(onClick = { onRefresh(search) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Atualizar")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().height(320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(conversations, key = { it.id }) { c ->
                Surface(
                    tonalElevation = if (c.current) 4.dp else 1.dp,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onOpen(c.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (c.current) FontWeight.SemiBold else FontWeight.Normal)
                            Text(
                                "${c.updated.replace('T', ' ').take(16)} · ${c.questions} perg.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (c.current) {
                            Text("atual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
