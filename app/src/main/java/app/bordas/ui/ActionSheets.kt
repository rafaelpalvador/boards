package app.bordas.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.bordas.core.CustomIntentSpec
import app.bordas.core.IntentExecutor
import app.bordas.core.IntentLaunchMode
import java.util.Locale

private enum class ShortcutFilter(val label: String) {
    ALL("Todos"),
    SHORTCUTS("Atalhos rápidos"),
    CREATORS("Criar pelo app")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShortcutPickerSheet(
    onDismiss: () -> Unit,
    onSelectShortcut: (AppShortcutEntry) -> Unit,
    onSelectCreator: (ShortcutCreatorEntry) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ShortcutFilter.ALL) }
    var catalog by remember { mutableStateOf<AppActionsCatalog?>(null) }

    LaunchedEffect(Unit) {
        catalog = AppRepository.loadAppActionsCatalog(context)
    }

    val normalizedQuery = query.trim().lowercase(Locale.getDefault())
    val filteredShortcuts = remember(catalog, normalizedQuery, filter) {
        if (filter == ShortcutFilter.CREATORS) {
            emptyList()
        } else {
            catalog?.shortcuts?.filter { entry ->
                normalizedQuery.isEmpty() ||
                    entry.label.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    entry.appLabel.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    entry.packageName.lowercase(Locale.getDefault()).contains(normalizedQuery)
            } ?: emptyList()
        }
    }

    val filteredCreators = remember(catalog, normalizedQuery, filter) {
        if (filter == ShortcutFilter.SHORTCUTS) {
            emptyList()
        } else {
            catalog?.creators?.filter { entry ->
                normalizedQuery.isEmpty() ||
                    entry.label.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    entry.appLabel.lowercase(Locale.getDefault()).contains(normalizedQuery) ||
                    entry.packageName.lowercase(Locale.getDefault()).contains(normalizedQuery)
            } ?: emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Ação / atalho de um app",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Abra direto uma função (como Pagar, Pix, Nova conversa) ou crie um atalho pelo próprio app (como fluxos do Automate).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar (ex.: pagar, pix, qr, automate…)") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpar",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShortcutFilter.entries.forEach { item ->
                    val count = when (item) {
                        ShortcutFilter.ALL -> (catalog?.shortcuts?.size ?: 0) + (catalog?.creators?.size ?: 0)
                        ShortcutFilter.SHORTCUTS -> catalog?.shortcuts?.size ?: 0
                        ShortcutFilter.CREATORS -> catalog?.creators?.size ?: 0
                    }
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = {
                            Text(
                                if (catalog != null) "${item.label} ($count)" else item.label
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            when {
                catalog == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                filteredShortcuts.isEmpty() && filteredCreators.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (query.isBlank()) {
                                "Nenhum atalho disponível nos apps instalados. Use \"Intent ou Broadcast…\" para ações avançadas."
                            } else {
                                "Nenhum atalho encontrado para \"$query\"."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 460.dp),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (filteredShortcuts.isNotEmpty()) {
                            item(key = "hdr_shortcuts") {
                                Text(
                                    text = "Atalhos rápidos dos apps",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp)
                                )
                            }

                            items(
                                items = filteredShortcuts,
                                key = { "sc_${it.packageName}_${it.id}_${it.label}" }
                            ) { entry ->
                                ShortcutRow(
                                    icon = entry.icon,
                                    title = entry.label,
                                    subtitle = entry.appLabel,
                                    onClick = { onSelectShortcut(entry) },
                                    trailing = {
                                        IconButton(
                                            onClick = {
                                                val ok = IntentExecutor.executeShortcutUri(
                                                    context,
                                                    entry.intentUri
                                                )
                                                if (!ok) {
                                                    Toast.makeText(
                                                        context,
                                                        "Este atalho não pôde ser aberto diretamente.",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Testar atalho",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        if (filteredCreators.isNotEmpty()) {
                            item(key = "hdr_creators") {
                                Text(
                                    text = "Criar atalho pelo app (Automate, Contatos, Configurações…)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp)
                                )
                            }

                            items(
                                items = filteredCreators,
                                key = { "cr_${it.packageName}_${it.className}" }
                            ) { creator ->
                                val subtitle = if (creator.label != creator.appLabel) {
                                    "${creator.appLabel} · abre seletor do app"
                                } else {
                                    "Abre seletor do app"
                                }
                                ShortcutRow(
                                    icon = creator.icon,
                                    title = creator.label,
                                    subtitle = subtitle,
                                    onClick = { onSelectCreator(creator) },
                                    trailing = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutRow(
    icon: androidx.compose.ui.graphics.ImageBitmap?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            trailing()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomIntentSheet(
    initialSpec: CustomIntentSpec,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (spec: CustomIntentSpec, name: String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mode by remember { mutableStateOf(initialSpec.mode) }
    var name by remember { mutableStateOf(initialName) }
    var action by remember { mutableStateOf(initialSpec.action) }
    var dataUri by remember { mutableStateOf(initialSpec.dataUri) }
    var packageName by remember { mutableStateOf(initialSpec.packageName) }
    var className by remember { mutableStateOf(initialSpec.className) }
    var mimeType by remember { mutableStateOf(initialSpec.mimeType) }
    var extrasRaw by remember { mutableStateOf(initialSpec.extrasRaw) }

    var showAppPicker by remember { mutableStateOf(false) }
    var showActivityPicker by remember { mutableStateOf(false) }

    val currentSpec = CustomIntentSpec(
        mode = mode,
        action = action.trim(),
        dataUri = dataUri.trim(),
        packageName = packageName.trim(),
        className = className.trim(),
        mimeType = mimeType.trim(),
        extrasRaw = extrasRaw
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Intent ou Broadcast",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Abra uma tela com parâmetros ou envie um Broadcast para disparar fluxos no Automate, Tasker ou MacroDroid.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                IntentLaunchMode.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = mode == item,
                        onClick = { mode = item },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = IntentLaunchMode.entries.size
                        )
                    ) {
                        Text(item.label)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {
                        mode = IntentLaunchMode.ACTIVITY
                        action = "android.intent.action.VIEW"
                    },
                    label = { Text("Abrir URI (VIEW)") }
                )
                AssistChip(
                    onClick = {
                        mode = IntentLaunchMode.BROADCAST
                        if (action.isBlank() || action.startsWith("android.intent.action.")) {
                            action = "app.bordas.ACAO_CUSTOM"
                        }
                    },
                    label = { Text("Broadcast p/ Automate") }
                )
                AssistChip(
                    onClick = {
                        mode = IntentLaunchMode.ACTIVITY
                        action = "android.intent.action.MAIN"
                    },
                    label = { Text("Abrir tela (MAIN)") }
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nome (opcional)") },
                placeholder = { Text("Ex.: Pagar com Pix") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = action,
                onValueChange = { action = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Ação (Action)") },
                placeholder = { Text("Ex.: android.intent.action.VIEW") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = dataUri,
                onValueChange = { dataUri = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Dados / URI (opcional)") },
                placeholder = { Text("Ex.: nubank://... ou intent:#Intent;...;end") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = packageName,
                onValueChange = { packageName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Pacote do app (opcional)") },
                placeholder = { Text("Ex.: com.nu.production") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showAppPicker = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Escolher app"
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp)
            )

            if (mode == IntentLaunchMode.ACTIVITY) {
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Classe / Tela (opcional)") },
                    placeholder = { Text("Ex.: .PayActivity") },
                    singleLine = true,
                    trailingIcon = if (packageName.isNotBlank()) {
                        {
                            IconButton(onClick = { showActivityPicker = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.List,
                                    contentDescription = "Escolher tela do app"
                                )
                            }
                        }
                    } else {
                        null
                    },
                    shape = RoundedCornerShape(14.dp)
                )
            }

            OutlinedTextField(
                value = mimeType,
                onValueChange = { mimeType = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Tipo MIME (opcional)") },
                placeholder = { Text("Ex.: text/plain") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = extrasRaw,
                onValueChange = { extrasRaw = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Extras (opcional)") },
                placeholder = { Text("chave=valor (1 por linha)\nEx.: modo=pix") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp)
            )

            Text(
                text = "Dica: nos Extras você pode usar chave=valor (detecta texto, número e true/false) ou prefixos str:, int:, long:, float:, bool:.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    enabled = currentSpec.isValid(),
                    onClick = {
                        val ok = IntentExecutor.executeCustomIntent(context, currentSpec)
                        val msg = when {
                            !ok -> "Não foi possível executar esta Intent."
                            currentSpec.mode == IntentLaunchMode.BROADCAST -> "Broadcast enviado!"
                            else -> "Intent executada!"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Testar")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Button(
                        enabled = currentSpec.isValid(),
                        onClick = { onSave(currentSpec, name.trim()) },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Salvar")
                    }
                }
            }
        }
    }

    if (showAppPicker) {
        AppPickerSheet(
            title = "Escolha o app de destino",
            includeAllPackages = true,
            onDismiss = { showAppPicker = false },
            onSelect = { app ->
                packageName = app.packageName
                className = ""
                if (name.isBlank()) name = app.label
                showAppPicker = false
            }
        )
    }

    if (showActivityPicker && packageName.isNotBlank()) {
        ActivityPickerSheet(
            app = AppEntry(label = packageName, packageName = packageName, icon = null),
            onDismiss = { showActivityPicker = false },
            onSelect = { act ->
                className = act.className
                showActivityPicker = false
            }
        )
    }
}
