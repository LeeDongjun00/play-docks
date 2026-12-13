package me.magnum.melonds.playdock

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class GameBoyLayoutActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val system = SystemType.entries.firstOrNull { it.gameBoy && it.name == intent.getStringExtra("type") }
        if (system == null) { finish(); return }
        title = "${system.title} 버튼·화면 배치"
        val layout = GameBoyLayout(this, system)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xff0c1316.toInt()) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        val tools = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val selector = Spinner(this).apply {
            contentDescription = "배치할 구성 요소"
            adapter = ArrayAdapter(this@GameBoyLayoutActivity, android.R.layout.simple_spinner_dropdown_item,
                layout.parts.map { it.title })
        }
        val size = SeekBar(this).apply { max = 100; contentDescription = "선택한 구성 요소 크기" }
        val pad = GameBoyPad(this, layout, onSelect = { part -> selector.setSelection(layout.parts.indexOf(part)) })
        fun select(part: GameBoyPart) {
            pad.selected = part
            size.progress = Math.round(layout[part].scale * 100) - 50
        }
        selector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, index: Int, id: Long) = select(layout.parts[index])
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        size.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                if (fromUser) {
                    layout[pad.selected] = layout[pad.selected].copy(scale = (50 + value) / 100f)
                    pad.invalidate()
                }
            }
            override fun onStartTrackingTouch(bar: SeekBar?) = Unit
            override fun onStopTrackingTouch(bar: SeekBar?) = Unit
        })
        fun button(label: String, action: () -> Unit) = Button(this).apply { text = label; setOnClickListener { action() } }
        tools.addView(selector)
        tools.addView(TextView(this).apply { text = "크기" })
        tools.addView(size, LinearLayout.LayoutParams((140 * resources.displayMetrics.density).toInt(), -2))
        tools.addView(button("기본 배치") { layout.reset(); select(pad.selected) })
        tools.addView(button("취소") { finish() })
        tools.addView(button("저장") { layout.save(); finish() })
        root.addView(HorizontalScrollView(this).apply { addView(tools) })
        root.addView(pad, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }
}
