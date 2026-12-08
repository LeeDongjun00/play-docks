package me.magnum.melonds.playdock

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.animation.DecelerateInterpolator
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.view.ContextThemeWrapper
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.MenuCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.magnum.melonds.MelonDSApplication
import me.magnum.melonds.R
import me.magnum.melonds.ui.emulator.EmulatorActivity
import me.magnum.melonds.ui.romlist.RomListActivity
import me.magnum.melonds.ui.settings.SettingsActivity
import java.util.concurrent.Executors

class LibraryActivity : AppCompatActivity() {
    private val writeExecutor = Executors.newSingleThreadExecutor()
    private val preferences by lazy { getSharedPreferences("playdock", MODE_PRIVATE) }
    private val scanner by lazy { LibraryScanner(applicationContext, preferences) }
    private val gameOrder by lazy { GameOrder(preferences) }
    private var allGames = emptyList<LibraryGame>()
    private var selectedSystem: SystemType? = null
    private var needsPlatform = false
    private var listFilter = GameFilter.ALL
    private var query = ""
    private var scanJob: Job? = null
    private var resetGameScroll = false
    private var pendingSaveImport: LibraryGame? = null
    private var importingSave = false
    private var scanning = true
    private var scanWarning: String? = null
    private lateinit var root: FrameLayout
    private lateinit var consolesPage: FrameLayout
    private lateinit var gamesPage: LinearLayout
    private val gamesBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = selectConsole(null)
    }
    private lateinit var shelf: ConsoleShelf
    private lateinit var status: TextView
    private lateinit var gameTitle: TextView
    private lateinit var gameCount: TextView
    private lateinit var emptyMessage: TextView
    private lateinit var search: EditText
    private lateinit var filters: LibraryFilters
    private lateinit var gameGrid: RecyclerView
    private val gameAdapter by lazy {
        GameListAdapter(lifecycleScope, GameArtwork.Loader(this), ::launch, ::details)
    }
    private val homeBackdrop by lazy { HomeBackdrop(resources.displayMetrics.density) }
    private val gamesBackdrop by lazy {
        GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0xff192233.toInt(), 0xff101620.toInt(), 0xff0e131c.toInt()))
    }

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null && keepPermission(uri)) {
            val folders = preferences.getStringSet("folders", emptySet()).orEmpty() + uri.toString()
            preferences.edit().putStringSet("folders", folders).apply()
            scan()
        }
    }
    private val gamePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && keepPermission(uri)) {
            val documents = preferences.getStringSet("documents", emptySet()).orEmpty() + uri.toString()
            preferences.edit().putStringSet("documents", documents).apply()
            scan()
        }
    }
    private val gbaBiosPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            writeExecutor.execute {
                val result = runCatching {
                    val output = java.io.ByteArrayOutputStream()
                    GameFiles.open(this, uri).use { GameFiles.transfer(it, output, 16 * 1024) }
                    require(output.size() == 16 * 1024) { "GBA BIOS는 16 KiB 파일이어야 합니다." }
                    GameFiles.write(java.io.File(filesDir, "cores/mgba/bios/gba_bios.bin"), output.toByteArray())
                }
                runOnUiThread {
                    if (!isDestroyed) toast(result.exceptionOrNull()?.message ?: "다음 GBA 실행부터 BIOS를 사용합니다.")
                }
            }
        }
    }
    private val savePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { source ->
        val game = pendingSaveImport
        pendingSaveImport = null
        val type = game?.type
        if (source != null && game != null && type != null) {
            importingSave = true
            writeExecutor.execute {
                val result = runCatching {
                    val files = if (type.gameBoy) GameFiles.gameBoy(this, game.uri, game.entry, type) else null
                    try {
                        val target = files?.save() ?: java.io.File(
                            GameFiles.dsDirectory(this, game.uri, states = false),
                            "battery.sav"
                        )
                        if (target.exists()) error("이 게임에는 이미 저장 데이터가 있습니다.")
                        val content = java.io.ByteArrayOutputStream()
                        val limit = if (type == SystemType.DS) 16 * 1024 * 1024 else 512 * 1024
                        GameFiles.open(this, source).use { GameFiles.transfer(it, content, limit) }
                        require(content.size() > 0) { "저장 파일이 비어 있습니다." }
                        GameFiles.write(target, content.toByteArray())
                        if (type == SystemType.DS) GameFiles.markManagedDs(this, game.uri)
                    } finally {
                        files?.rom?.delete()
                    }
                }
                runOnUiThread {
                    importingSave = false
                    if (!isDestroyed) toast(result.exceptionOrNull()?.message ?: "게임 저장을 가져왔습니다.")
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        selectedSystem = SystemType.entries.firstOrNull { it.name == savedInstanceState?.getString("console") }
        needsPlatform = savedInstanceState?.getBoolean("needsPlatform") == true
        val savedFilter = savedInstanceState?.getString("listFilter")
        listFilter = GameFilter.entries.firstOrNull { it.name == savedFilter || it.title == savedFilter } ?: GameFilter.ALL
        query = savedInstanceState?.getString("query").orEmpty()

        root = FrameLayout(this)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val bottom = maxOf(safe.bottom, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
            val margin = dp(if (resources.configuration.screenWidthDp >= 600) 24 else 12)
            view.setPadding(safe.left + margin, safe.top + dp(12), safe.right + margin, bottom + dp(12))
            insets
        }
        consolesPage = buildConsolesPage()
        gamesPage = buildGamesPage()
        root.addView(consolesPage, FrameLayout.LayoutParams(-1, -1))
        root.addView(gamesPage, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, gamesBack)
        updatePage()
        val saveUri = savedInstanceState?.getString("saveUri")
        val saveType = SystemType.entries.firstOrNull { it.name == savedInstanceState?.getString("saveType") }
        if (saveUri != null && saveType != null) {
            pendingSaveImport = LibraryGame(Uri.parse(saveUri), "", saveType, savedInstanceState.getString("saveEntry"))
        }
        filters.show(listFilter)
        scan()
    }

    private fun buildConsolesPage() = FrameLayout(this).apply {
        isFocusableInTouchMode = true
        shelf = ConsoleShelf(context) { system -> selectConsole(system) }.apply { id = R.id.play_dock_console_shelf }
        addView(shelf, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))

        val settings = libraryIconButton(R.drawable.ic_play_dock_settings).apply {
            contentDescription = "설정 메뉴"
            setOnClickListener { showSettingsMenu(it) }
        }
        addView(settings, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP or Gravity.END))

        status = libraryLabel("", 13).apply {
            gravity = Gravity.CENTER
            setTextColor(0xffffc37b.toInt())
        }
        addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
    }

    private fun buildGamesPage() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        isFocusableInTouchMode = true
        val back = button("‹") { selectConsole(null) }.apply {
            contentDescription = "게임기 목록으로 돌아가기"
            textSize = 28f
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(14) }
        }
        gameTitle = libraryLabel("", 26, true).apply { ViewCompat.setAccessibilityHeading(this, true) }
        gameCount = libraryLabel("", 13).apply { setTextColor(0xffa6b4c9.toInt()) }
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(back)
            addView(gameTitle, LinearLayout.LayoutParams(0, -2, 1f))
            addView(gameCount)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        search = EditText(context).apply {
            hint = "게임 파일 검색"
            isSingleLine = true
            textSize = 15f
            setTextColor(0xfff4f7fc.toInt())
            setHintTextColor(0xffa1adbf.toInt())
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_library_search, 0, 0, 0)
            compoundDrawablePadding = dp(10)
            background = roundedBackground(0xff192536.toInt(), 22).apply {
                setStroke(dp(1), 0xff314358.toInt())
            }
            setPadding(dp(15), dp(8), dp(15), dp(8))
            setText(query)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    val newQuery = s.toString().trim()
                    if (query != newQuery) {
                        query = newQuery
                        resetGameScroll = true
                        renderGames()
                    }
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        filters = LibraryFilters(context) { filter ->
            if (listFilter != filter) {
                listFilter = filter
                resetGameScroll = true
                renderGames()
            }
        }
        val filterScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(filters)
        }
        val controls = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            val compact = resources.configuration.screenWidthDp < 480
            orientation = if (compact) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
            addView(search, LinearLayout.LayoutParams(if (compact) -1 else 0, dp(48), if (compact) 0f else 1f)
                .apply { if (!compact) marginEnd = dp(10) })
            addView(filterScroll, LinearLayout.LayoutParams(-2, -2).apply { if (compact) topMargin = dp(8) })
        }
        addView(controls)
        emptyMessage = libraryLabel("", 16).apply { gravity = Gravity.CENTER }
        val layout = GridLayoutManager(context, 1)
        gameGrid = RecyclerView(context).apply {
            id = R.id.play_dock_game_grid
            layoutManager = layout
            adapter = gameAdapter
            clipToPadding = false
            setPadding(0, dp(5), 0, dp(8))
            addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
                if (right - left != oldRight - oldLeft) {
                    layout.spanCount = ((right - left) / dp(340)).coerceIn(1, 3)
                }
            }
        }
        ItemTouchHelper(GameCardDrag(gameAdapter, ::canReorder, ::saveGameOrder)).attachToRecyclerView(gameGrid)
        addView(FrameLayout(context).apply {
            addView(gameGrid, FrameLayout.LayoutParams(-1, -1))
            addView(emptyMessage, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        }, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("console", selectedSystem?.name)
        outState.putBoolean("needsPlatform", needsPlatform)
        outState.putString("listFilter", listFilter.name)
        outState.putString("query", query)
        pendingSaveImport?.let {
            outState.putString("saveUri", it.uri.toString())
            outState.putString("saveType", it.type?.name)
            outState.putString("saveEntry", it.entry)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (::gameGrid.isInitialized) render()
    }

    override fun onDestroy() {
        scanJob?.cancel()
        writeExecutor.shutdown()
        super.onDestroy()
    }

    private fun scan() {
        scanJob?.cancel()
        scanning = true
        render()
        scanJob = lifecycleScope.launch {
            val result = scanner.scan()
            allGames = result.games
            scanWarning = result.warning
            scanning = false
            render()
        }
    }

    private fun selectConsole(system: SystemType?, pending: Boolean = false) {
        if (selectedSystem == system && needsPlatform == pending) return
        val previous = selectedSystem
        selectedSystem = system
        needsPlatform = pending
        listFilter = GameFilter.ALL
        query = ""
        search.setText("")
        WindowCompat.getInsetsController(window, root).hide(WindowInsetsCompat.Type.ime())
        gameAdapter.submitList(emptyList())
        resetGameScroll = true
        filters.show(listFilter)
        render()
        updatePage(animate = true)
        if (!gamesBack.isEnabled) shelf.focusConsole(previous)
    }

    private fun updatePage(animate: Boolean = false) {
        val showingGames = selectedSystem != null || needsPlatform
        root.background = if (showingGames) gamesBackdrop else homeBackdrop
        val incoming = if (showingGames) gamesPage else consolesPage
        val outgoing = if (showingGames) consolesPage else gamesPage
        outgoing.animate().cancel()
        outgoing.visibility = View.GONE
        incoming.animate().cancel()
        incoming.visibility = View.VISIBLE
        incoming.requestFocus()
        gamesBack.isEnabled = showingGames
        if (animate) {
            val direction = if (showingGames == (incoming.layoutDirection != View.LAYOUT_DIRECTION_RTL)) 1 else -1
            incoming.translationX = (direction * dp(32)).toFloat()
            incoming.alpha = 0.75f
            incoming.animate().translationX(0f).alpha(1f).setDuration(190L)
                .setInterpolator(DecelerateInterpolator()).start()
        }
    }

    private fun canReorder() = selectedSystem != null && !scanning && listFilter != GameFilter.RECENT

    private fun saveGameOrder(reordered: List<LibraryGame>) {
        val system = selectedSystem
        if (system != null && canReorder() && reordered.all { it.type == system }) {
            gameOrder.save(system, allGames.filter { it.type == system }, reordered.map { it.id })
        }
        if (system != null || needsPlatform) renderGames() else gameAdapter.submitList(emptyList())
    }

    private fun render() {
        shelf.update(allGames.groupingBy { it.type }.eachCount(), scanning)
        status.text = if (scanning) "등록된 폴더 확인 중…" else scanWarning.orEmpty()
        status.visibility = if (status.text.isBlank()) View.GONE else View.VISIBLE
        if (selectedSystem != null || needsPlatform) renderGames()
    }

    private fun renderGames() {
        val system = selectedSystem
        gameTitle.text = system?.title ?: "기종 확인"
        var games = allGames.filter {
            it.type == system && it.name.contains(query, ignoreCase = true)
        }
        if (system != null && listFilter != GameFilter.RECENT) games = gameOrder.sort(system, games)
        games = when (listFilter) {
            GameFilter.FAVORITES -> games.filter { preferences.getBoolean("favorite:" + it.id, false) }
            GameFilter.RECENT -> games.filter { preferences.contains("recent:" + it.id) }
                .sortedByDescending { preferences.getLong("recent:" + it.id, 0L) }
            GameFilter.ALL -> games
        }
        val items = games.map { game ->
            GameListItem(game, preferences.getBoolean("favorite:" + game.id, false), game.launchBlockedReason(this))
        }
        gameAdapter.submitList(items) {
            if (resetGameScroll && items.isNotEmpty()) {
                gameGrid.scrollToPosition(0)
                resetGameScroll = false
            }
        }
        gameCount.text = if (scanning && games.isEmpty()) "" else "${games.size}개"
        emptyMessage.visibility = if (games.isEmpty()) View.VISIBLE else View.GONE
        emptyMessage.text = when {
            scanning -> "게임 파일 확인 중…"
            query.isNotEmpty() || listFilter != GameFilter.ALL -> "표시할 게임 파일이 없습니다."
            scanWarning != null -> scanWarning
            else -> "등록된 게임이 없습니다.\n게임기 화면의 설정 메뉴에서 폴더나 파일을 추가하세요."
        }
    }

    private fun details(game: LibraryGame) {
        val type = game.type
        val options = mutableListOf<Pair<String, () -> Unit>>()
        if (game.launchBlockedReason(this) == null) options += "실행" to { launch(game) }
        if (game.canChoosePsp) {
            options += "PSP로 지정" to {
                preferences.edit().putString("platform:" + game.uri, "PSP").apply()
                scan()
            }
        }
        val favorite = preferences.getBoolean("favorite:" + game.id, false)
        options += (if (favorite) "즐겨찾기 해제" else "즐겨찾기") to {
            preferences.edit().putBoolean("favorite:" + game.id, !favorite).apply()
            render()
        }
        if (type?.gameBoy == true || type == SystemType.DS) options += "게임 저장 가져오기" to {
            pendingSaveImport = game
            savePicker.launch(arrayOf("*/*"))
        }
        AlertDialog.Builder(this).setTitle(game.name)
            .setItems(options.map { it.first }.toTypedArray()) { _, choice -> options[choice].second() }
            .setNegativeButton("닫기", null)
            .show()
    }

    private fun launch(game: LibraryGame) {
        val type = game.type ?: return
        if (importingSave) {
            toast("저장 데이터를 가져오는 중입니다.")
            return
        }
        val intent = when {
            type.gameBoy -> Intent(this, GameBoyActivity::class.java).apply {
                putExtra("name", game.name)
                putExtra("type", type.name)
                putExtra("entry", game.entry)
            }
            type == SystemType.DS -> Intent(this, EmulatorActivity::class.java).apply {
                GameFiles.markManagedDs(this@LibraryActivity, game.uri)
                (application as MelonDSApplication).initializeCore()
                putExtra("playdock.library", true)
            }
            type == SystemType.PSP -> Intent().setClassName(packageName, "org.ppsspp.ppsspp.PpssppActivity")
            else -> Intent(this, org.yuzu.yuzu_emu.activities.EmulationActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
        }.apply {
            data = game.uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(intent)
            preferences.edit().putLong("recent:" + game.id, System.currentTimeMillis()).apply()
        } catch (_: android.content.ActivityNotFoundException) {
            toast("코어를 열 수 없습니다.")
        } catch (_: SecurityException) {
            toast("파일 접근이 끊겼습니다. 폴더나 파일을 다시 선택하세요.")
        }
    }

    private fun showSettingsMenu(anchor: View) {
        val menuContext = ContextThemeWrapper(this, androidx.appcompat.R.style.ThemeOverlay_AppCompat_Dark)
        PopupMenu(menuContext, anchor, Gravity.END).apply {
            inflate(R.menu.play_dock_settings)
            MenuCompat.setGroupDividerEnabled(menu, true)
            menu.findItem(R.id.play_dock_unknown).isVisible = allGames.any { it.type == null }
            setOnMenuItemClickListener { handleSettingsItem(it.itemId) }
            show()
        }
    }

    private fun handleSettingsItem(id: Int): Boolean {
        when (id) {
            R.id.play_dock_haptics -> {
                val current = preferences.getInt("haptics", 35)
                val slider = android.widget.SeekBar(this).apply {
                    max = 100
                    progress = current
                }
                AlertDialog.Builder(this).setTitle("진동 강도 (0이면 끔)").setView(slider)
                    .setPositiveButton("저장") { _, _ ->
                        preferences.edit().putInt("haptics", slider.progress).apply()
                        PreferenceManager.getDefaultSharedPreferences(this).edit()
                            .putInt("input_touch_haptic_feedback_strength", slider.progress).apply()
                    }.setNegativeButton("취소", null).show()
            }
            R.id.play_dock_ds_settings, R.id.play_dock_ds_library -> {
                (application as MelonDSApplication).initializeCore()
                val screen = if (id == R.id.play_dock_ds_settings) SettingsActivity::class.java else RomListActivity::class.java
                startActivity(Intent(this, screen))
            }
            R.id.play_dock_sources -> sources()
            R.id.play_dock_licenses -> licenses()
            R.id.play_dock_switch -> {
                val reason = SwitchSupport.reason(this)
                if (reason == null) startActivity(Intent(this, org.yuzu.yuzu_emu.ui.main.MainActivity::class.java))
                else toast(reason)
            }
            R.id.play_dock_gba_bios -> gbaBiosPicker.launch(arrayOf("*/*"))
            R.id.play_dock_unknown -> selectConsole(null, pending = true)
            R.id.play_dock_add_folder -> folderPicker.launch(null)
            R.id.play_dock_add_file -> gamePicker.launch(arrayOf("*/*"))
            else -> return false
        }
        return true
    }

    private fun licenses() {
        val texts = linkedMapOf(
            "melonDS Android / melonDS — GPL-3.0" to "melonds.txt",
            "mGBA 0.10.5 — MPL-2.0" to "mgba.txt",
            "PPSSPP 1.20.4 — GPL-2.0-or-later" to "ppsspp.txt",
            "Eden — GPL-3.0-or-later" to "eden.txt",
        )
        AlertDialog.Builder(this).setTitle("코어와 라이선스")
            .setItems(texts.keys.toTypedArray()) { _, index ->
                val license = texts.entries.elementAt(index)
                val terms = assets.open("playdock/licenses/" + license.value).bufferedReader().use { it.readText() }
                AlertDialog.Builder(this).setTitle(license.key).setMessage(terms)
                    .setPositiveButton("닫기", null).show()
            }.setNegativeButton("닫기", null).show()
    }

    private fun sources() {
        val folders = preferences.getStringSet("folders", emptySet()).orEmpty()
        val documents = preferences.getStringSet("documents", emptySet()).orEmpty()
        val entries = (folders + documents).toList()
        if (entries.isEmpty()) { toast("등록된 폴더나 파일이 없습니다."); return }
        AlertDialog.Builder(this).setTitle("목록에서 제거할 위치")
            .setItems(entries.map { Uri.parse(it).lastPathSegment ?: it }.toTypedArray()) { _, i ->
                val item = entries[i]
                preferences.edit().putStringSet("folders", folders - item)
                    .putStringSet("documents", documents - item).apply()
                // Existing core configurations may share this persisted grant.
                scan()
            }.setNegativeButton("닫기", null).show()
    }

    private fun keepPermission(uri: Uri): Boolean = try {
        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    } catch (_: SecurityException) {
        toast("지속 접근을 허용하는 파일 공급자를 선택하세요.")
        false
    }

    private fun button(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 14f
        minimumHeight = dp(44)
        minWidth = 0
        minimumWidth = 0
        setPadding(dp(12), dp(4), dp(12), dp(4))
        styleButton(this, selected = false)
        layoutParams = LinearLayout.LayoutParams(-2, -2).apply {
            marginStart = dp(5)
            topMargin = dp(3)
            bottomMargin = dp(3)
        }
        setOnClickListener { action() }
    }

    private fun styleButton(button: Button, selected: Boolean) = with(button) {
        isSelected = selected
        setTextColor(if (selected) 0xff0c2734.toInt() else 0xffe8f0fc.toInt())
        background = RippleDrawable(
            ColorStateList.valueOf(0x36ffffff),
            roundedBackground(if (selected) 0xff9deaf2.toInt() else 0xff273448.toInt(), 10),
            null
        )
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
