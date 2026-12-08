package me.magnum.melonds.ui.emulator.cheats

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import me.magnum.melonds.R

@Composable
fun QuickCheatMenu(
    state: QuickCheatMenuState,
    onApply: (QuickCheatSelection, Boolean?, Int) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onBrowse: (String?) -> Unit,
) {
    var browser by remember { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(state.resultSequence) {
        if (state.resultSequence > 0) state.message?.let { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show() }
    }
    Dialog(
        onDismissRequest = { if (!state.busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, dismissOnBackPress = !state.busy),
    ) {
        Surface(Modifier.fillMaxWidth(.96f).fillMaxHeight(.94f).widthIn(max = 1200.dp), shape = MaterialTheme.shapes.large, elevation = 16.dp) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.button_cheat_pokeball), null, Modifier.size(42.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("몬스터볼 치트 메뉴", style = MaterialTheme.typography.h6, fontWeight = FontWeight.Bold)
                        Text("게임 일시정지 중 · ${state.catalog?.displayTitle ?: "포켓몬 DS 치트 모음"}", style = MaterialTheme.typography.caption, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(enabled = !state.busy && !state.loading && state.games.isNotEmpty(), onClick = { browser = true }) { Text("게임 목록") }
                    TextButton(enabled = !state.busy && !state.loading, onClick = { onBrowse(null) }) { Text("현재 게임") }
                    TextButton(enabled = !state.busy, onClick = onDismiss) { Text("닫고 게임 계속") }
                }
                Divider(Modifier.padding(vertical = 8.dp))
                when {
                    state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    state.error != null -> Text(state.error, color = MaterialTheme.colors.error, modifier = Modifier.padding(24.dp))
                    state.catalog != null -> key(state.catalog.gameCode, state.catalog.checksum) { CatalogContent(state, onApply, onClear) }
                }
            }
        }
    }
    if (browser) GameCatalogPicker(state, { key -> browser = false; onBrowse(key) }, { browser = false })
}

@Composable
private fun GameCatalogPicker(state: QuickCheatMenuState, onChoose: (String) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var koreanOnly by remember { mutableStateOf(false) }
    var family by remember { mutableStateOf("전체 시리즈") }
    var familyPicker by remember { mutableStateOf(false) }
    val families = remember(state.games) { listOf("전체 시리즈") + state.games.map { it.family }.distinct() }
    val visible = remember(state.games, query, koreanOnly, family) { state.games.filter {
        (!koreanOnly || it.region == "한글판") && (family == "전체 시리즈" || it.family == family) && it.matches(query)
    } }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(.9f).fillMaxHeight(.9f).widthIn(max = 1100.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("포켓몬 DS 게임 목록", Modifier.weight(1f), style = MaterialTheme.typography.h6)
                    TextButton(onClick = onDismiss) { Text("닫기") }
                }
                Text("${state.games.size}개 ROM 목록 · 다른 ROM은 열람만 가능", style = MaterialTheme.typography.caption)
                OutlinedTextField(query, { query = it }, label = { Text("게임·지역·개조판·게임 ID 검색") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { familyPicker = true }) { Text(family) }
                    Checkbox(koreanOnly, { koreanOnly = it })
                    Text("한글판만")
                    Spacer(Modifier.weight(1f))
                    Text("${visible.size}개", style = MaterialTheme.typography.caption)
                }
                LazyColumn(Modifier.weight(1f)) {
                    items(visible, key = { it.key }) { game ->
                        Column(Modifier.fillMaxWidth().clickable { onChoose(game.key) }.padding(vertical = 12.dp)) {
                            val current = state.romInfo?.let { game.supports(it) } == true
                            Text((if (current) "● 현재 ROM · " else "") + game.title, fontWeight = FontWeight.Medium)
                            Text("${game.key} · ${game.count}개 · ${game.groupCount}개 분류" + if (game.blocked > 0) " · 열람 전용 ${game.blocked}개" else "", style = MaterialTheme.typography.caption, color = MaterialTheme.colors.secondary)
                            Text((listOf(game.originalTitle) + game.aliases).joinToString("\n"), style = MaterialTheme.typography.caption)
                        }
                        Divider()
                    }
                    if (visible.isEmpty()) item { Text("일치하는 게임이 없습니다.", Modifier.padding(20.dp)) }
                }
            }
        }
    }
    if (familyPicker) ChoicePicker("시리즈", families.mapIndexed { i, name -> QuickCheatChoice(i, name) }, families.indexOf(family),
        { family = families[it]; familyPicker = false }, { familyPicker = false })
}

@Composable
private fun CatalogContent(state: QuickCheatMenuState, onApply: (QuickCheatSelection, Boolean?, Int) -> Unit, onClear: () -> Unit) {
    val catalog = state.catalog ?: return
    val recipes = remember(catalog) { QuickCheatRecipes(catalog) }
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("전체 분류") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var groupPicker by remember { mutableStateOf(false) }
    val raw = remember(catalog) { catalog.entries.map { recipes.recipe(it.id) } }
    val all = recipes.configured + raw
    val enabledIds = state.enabled.map { it.id }.toSet()
    val visible = when (tab) {
        0 -> recipes.configured.ifEmpty { raw }
        1 -> raw
        else -> all.filter { it.id in enabledIds }
    }.filter { (group == "전체 분류" || it.group == group) && (query.isBlank() || (it.name + " " + it.group + " " + it.description).contains(query, true)) }
    val selected = selectedId?.let { id -> all.firstOrNull { it.id == id } }

    Column(Modifier.fillMaxSize()) {
        TabRow(tab) {
            listOf(if (recipes.configured.isEmpty()) "치트 목록" else "값 선택", "전체 ${catalog.entries.size}", "켜짐 ${enabledIds.size}").forEachIndexed { i, label ->
                Tab(tab == i, onClick = { tab = i; group = "전체 분류" }, text = { Text(label) })
            }
        }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.message?.let { Text(it, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = MaterialTheme.colors.secondary, style = MaterialTheme.typography.body2) }
        BoxWithConstraints(Modifier.weight(1f)) {
            val wide = maxWidth >= 700.dp
            Row(Modifier.fillMaxSize()) {
                if (wide || selected == null) {
                    Column(if (wide) Modifier.weight(.45f).fillMaxHeight() else Modifier.fillMaxSize()) {
                        OutlinedTextField(query, { query = it }, label = { Text("치트 이름·기능 검색") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { groupPicker = true }) { Text(group, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            Text("${visible.size}개", style = MaterialTheme.typography.caption)
                            if (tab == 2) TextButton(enabled = !state.busy && state.canApply && state.enabled.isNotEmpty(), onClick = onClear) { Text("모두 끄기") }
                        }
                        LazyColumn(Modifier.weight(1f)) {
                            items(visible, key = { it.id }) { recipe ->
                                Surface(color = if (selectedId == recipe.id) MaterialTheme.colors.primary.copy(alpha = .15f) else MaterialTheme.colors.surface) {
                                    Column(Modifier.fillMaxWidth().clickable(enabled = !state.busy) { selectedId = recipe.id }.padding(12.dp)) {
                                        Text((if (recipe.id in enabledIds) "● " else "") + recipe.name, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(recipe.group, style = MaterialTheme.typography.caption, color = MaterialTheme.colors.secondary)
                                    }
                                }
                                Divider()
                            }
                            if (visible.isEmpty()) item { Text("일치하는 치트가 없습니다.", Modifier.padding(20.dp)) }
                        }
                    }
                }
                if (wide) { Spacer(Modifier.width(16.dp)); Divider(Modifier.fillMaxHeight().width(1.dp)); Spacer(Modifier.width(16.dp)) }
                if (wide || selected != null) {
                    Column(if (wide) Modifier.weight(.55f).fillMaxHeight() else Modifier.fillMaxSize()) {
                        if (!wide && selected != null) TextButton(enabled = !state.busy, onClick = { selectedId = null }) { Text("‹ 치트 목록") }
                        if (selected == null) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("치트를 선택하면 설명과 입력 항목이 표시됩니다.") }
                        } else {
                            key(selected.id) { CheatDetails(selected, recipes, state, onApply) }
                        }
                    }
                }
            }
        }
        Text("해제는 반복 적용을 중지합니다. 이미 바뀐 도구·포켓몬·이벤트는 남고, 메모리 패치는 게임 재시작이 필요할 수 있습니다.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.caption)
    }
    if (groupPicker) {
        val groups = listOf("전체 분류") + (if (tab == 0) recipes.configured.ifEmpty { raw } else raw).map { it.group }.distinct()
        ChoicePicker("분류", groups.mapIndexed { i, s -> QuickCheatChoice(i, s) }, groups.indexOf(group), { group = groups[it]; groupPicker = false }, { groupPicker = false })
    }
}

@Composable
private fun CheatDetails(recipe: QuickCheatRecipe, recipes: QuickCheatRecipes, state: QuickCheatMenuState, onApply: (QuickCheatSelection, Boolean?, Int) -> Unit) {
    val saved = state.enabled.firstOrNull { it.id == recipe.id }
    val values = remember(recipe.id) { mutableStateMapOf<String, String>().apply { putAll((recipes.defaults(recipe.id) + (saved?.values ?: emptyMap())).mapValues { it.value.toString() }) } }
    var picker by remember { mutableStateOf<QuickCheatField?>(null) }
    var showCode by remember { mutableStateOf(false) }
    val selectionResult = runCatching {
        val selection = QuickCheatSelection(recipe.id, values.mapValues { (_, value) -> value.toIntOrNull() ?: error("숫자를 입력하세요.") })
        selection to recipes.code(selection)
    }
    val selection = selectionResult.getOrNull()?.first
    val code = selectionResult.getOrNull()?.second
    val sourceEntry = runCatching { recipes.selectedEntry(QuickCheatSelection(recipe.id, values.mapValues { it.value.toIntOrNull() ?: 0 })) }.getOrNull()
    val triggers = remember(code) { code?.let { QuickCheatProgram.triggers(it) } ?: emptyList() }
    var trigger by remember(code) { mutableIntStateOf(triggers.firstOrNull { it.value != 0 }?.value ?: 0) }
    var triggerPicker by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
      Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text(recipe.name, style = MaterialTheme.typography.h6, fontWeight = FontWeight.Bold)
        Text(recipe.group, color = MaterialTheme.colors.secondary, style = MaterialTheme.typography.caption)
        if (saved != null) Text("현재 켜짐 · 다음 실행에도 유지", color = MaterialTheme.colors.secondary, modifier = Modifier.padding(vertical = 6.dp))
        Text(recipe.description.ifBlank { "게임을 계속하면 적용됩니다. 상황별 효과를 확인하세요." }, Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.body2)
        recipe.fields.forEach { field ->
            if (field.choices.isNotEmpty()) {
                val current = values[field.id]?.toIntOrNull()
                OutlinedButton(enabled = !state.busy, onClick = { picker = field }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text("${field.label}: ${field.choices.firstOrNull { it.value == current }?.label ?: "선택"}  ▾")
                }
            } else {
                OutlinedTextField(values[field.id] ?: "", { if (it.length <= 7 && it.all(Char::isDigit)) values[field.id] = it },
                    label = { Text("${field.label} (${field.min}~${field.max})") }, enabled = !state.busy, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
            }
        }
        if (recipe.id.startsWith("choose:") && sourceEntry != null) {
            Text(sourceEntry.name, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
            Text(sourceEntry.description.ifBlank { "원본에 별도 사용 조건이 없습니다." }, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.body2)
        }
        if (triggers.any { it.value != 0 }) {
            OutlinedButton(enabled = !state.busy, onClick = { triggerPicker = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text("지금 실행할 조작: ${QuickCheatProgram.keyLabel(trigger)}  ▾")
            }
            Text("선택한 버튼 조건을 지금 실행할 때만 처리합니다. 게임 버튼은 실제로 눌리지 않습니다.", style = MaterialTheme.typography.caption)
        }
        TextButton(onClick = { showCode = !showCode }) { Text(if (showCode) "코드 접기" else "코드 보기") }
        if (showCode) {
            if (selection != null && recipes.encounterRequest(selection) != null) Text("원본 코드 템플릿입니다. 적용 시 현재 필드와 연결된 실제 출현표 주소로 조정하고 기록을 확인합니다.", style = MaterialTheme.typography.caption)
            Text(code ?: sourceEntry?.code.orEmpty(), style = MaterialTheme.typography.caption, modifier = Modifier.padding(bottom = 12.dp))
        }
        Text("목록 출처: DeadSkullzJr · ${recipes.catalog.sourceVersion}\n실행 환경에 따라 적용되지 않는 치트가 있을 수 있습니다. 중요한 변경 전에 세이브를 백업하세요.", style = MaterialTheme.typography.caption)
      }
      Divider(Modifier.padding(top = 8.dp))
      Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        when {
            state.busy -> Text("치트 실행 중…", color = MaterialTheme.colors.secondary)
            state.lastActionId == recipe.id && state.message != null -> Text(state.message, style = MaterialTheme.typography.body2)
            !state.canApply -> Text(state.message ?: "이 목록은 현재 게임에 적용할 수 없습니다. 아래 버튼에서 사유를 확인하세요.", color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption)
            selection != null && !recipe.persistent -> Text(if (selection == state.appliedSelection) "이 선택값을 실행했습니다. 값을 바꾸면 다시 적용하세요." else "선택값은 아직 적용되지 않았습니다. 아래 적용 버튼을 누르세요.", style = MaterialTheme.typography.caption)
        }
        if (!state.busy && state.canApply && !recipe.persistent && selection != null && state.lastActionId == recipe.id && selection != state.appliedSelection) {
            Text("현재 선택값은 미적용 상태입니다.", color = MaterialTheme.colors.secondary, style = MaterialTheme.typography.caption)
        }
        selectionResult.exceptionOrNull()?.let { Text(it.message ?: "입력값을 확인하세요.", color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption) }
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = selection != null && !state.busy, onClick = { selection?.let { onApply(it, if (recipe.persistent) true else null, trigger) } }) {
                Text(when {
                    !state.canApply -> "적용 불가 사유 확인"
                    recipe.persistent -> if (saved == null) "켜기" else "선택값 변경"
                    recipes.encounterRequest(selection ?: QuickCheatSelection(recipe.id)) != null -> "포켓몬·레벨 적용"
                    else -> "선택값 적용"
                })
            }
            if (recipe.persistent) OutlinedButton(enabled = selection != null && !state.busy && state.canApply, onClick = { selection?.let { onApply(it, null, trigger) } }) { Text("한 번 실행") }
            if (saved != null) TextButton(enabled = !state.busy && state.canApply, onClick = { onApply(saved, false, trigger) }) { Text("끄기") }
        }
      }
    }
    picker?.let { field ->
        ChoicePicker(field.label, field.choices, values[field.id]?.toIntOrNull(), { values[field.id] = it.toString(); picker = null }, { picker = null })
    }
    if (triggerPicker) ChoicePicker("지금 실행할 조작", triggers, trigger, { trigger = it; triggerPicker = false }, { triggerPicker = false })
}

@Composable
private fun ChoicePicker(title: String, choices: List<QuickCheatChoice>, selected: Int?, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(.75f).widthIn(max = 640.dp).fillMaxHeight(.8f), shape = MaterialTheme.shapes.large, elevation = 24.dp) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.h6)
                    TextButton(onClick = onDismiss) { Text("취소") }
                }
                OutlinedTextField(query, { query = it }, label = { Text("이름·번호 검색") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.weight(1f)) {
                    items(choices.filter { query.isBlank() || it.label.contains(query, true) }, key = { it.value }) { choice ->
                        Row(Modifier.fillMaxWidth().clickable { onSelect(choice.value) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected == choice.value, onClick = null)
                            Text(choice.label, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
    }
}
