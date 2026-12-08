package me.magnum.melonds.playdock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal object GameBoyNative {
    init { System.loadLibrary("playdock_gameboy") }
    external fun open(path: String, bios: String): DoubleArray?
    external fun frame(mask: Int, frame: IntArray, audio: ShortArray): Int
    external fun save(state: Boolean): ByteArray?
    external fun restore(state: Boolean, data: ByteArray): Boolean
    external fun close()
}

class GameBoyActivity : AppCompatActivity() {
    private companion object {
        val coreThread = HandlerThread("mGBA").apply { start() }
        val worker = Handler(coreThread.looper)
        const val UP = 1 shl 4
        const val DOWN = 1 shl 5
        const val LEFT = 1 shl 6
        const val RIGHT = 1 shl 7
    }

    private lateinit var picture: Picture
    private lateinit var pauseButton: Button
    private lateinit var performance: TextView
    private val screenUpdate = AtomicBoolean(false)
    private val frame = IntArray(256 * 224 + 2)
    private val stream = ShortArray(4096)
    @Volatile private var active = false
    @Volatile private var closed = false
    @Volatile private var paused = false
    @Volatile private var held = 0
    private var touchKeys = 0
    private var padKeys = 0
    private var stick = 0
    private var lastVibration = 0L
    private var haptics = 0
    private var slot = 1
    private var ready = false
    private var files: GameBoyFiles? = null
    private var audio: AudioTrack? = null
    private var battery: ByteArray? = null
    private var framePeriodMs = 16.74
    private var nextFrame = 0.0
    private var lastSave = 0L
    private var frameCount = 0
    private var measuredSince = 0L

    private val runFrame = object : Runnable {
        override fun run() {
            if (!ready || !active || closed || paused) return
            played = true
            val count = GameBoyNative.frame(held, frame, stream)
            if (count > 0) audio?.write(stream, 0, count, AudioTrack.WRITE_NON_BLOCKING)
            if (frame[0] > 0 && screenUpdate.compareAndSet(false, true)) {
                val pixels = frame.copyOf(2 + frame[0] * frame[1])
                runOnUiThread {
                    if (!isDestroyed) picture.setFrame(pixels)
                    screenUpdate.set(false)
                }
            }
            val now = SystemClock.uptimeMillis()
            if (++frameCount > 1 && now - measuredSince >= 1000) {
                val fps = frameCount * 1000.0 / (now - measuredSince)
                val text = String.format(java.util.Locale.KOREA, "%.1f FPS · %.0f%%", fps, fps * framePeriodMs / 10)
                runOnUiThread { if (!isDestroyed) performance.text = text }
                measuredSince = now
                frameCount = 0
            }
            if (now - lastSave >= 5000) {
                persistBattery()
                lastSave = now
            }
            nextFrame += framePeriodMs
            if (nextFrame < now - 2 * framePeriodMs) nextFrame = now.toDouble()
            worker.postAtTime(this, nextFrame.toLong())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        val type = intent.getStringExtra("type")?.let { name -> SystemType.entries.find { it.name == name } }
        if (uri == null || type?.gameBoy != true) {
            finish()
            return
        }
        slot = savedInstanceState?.getInt("slot") ?: 1
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xff0c1316.toInt())
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        val toolbar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        toolbar.addView(Button(this).apply { text = "종료"; setOnClickListener { finish() } })
        pauseButton = Button(this).apply { text = "일시정지"; setOnClickListener { togglePause() } }
        toolbar.addView(pauseButton)
        toolbar.addView(Button(this).apply { text = "저장 상태"; setOnClickListener { stateDialog() } })
        performance = TextView(this).apply {
            setTextColor(0xffb7cdc9.toInt())
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            text = "ROM 확인 중"
            setPadding(0, 0, dp(12), 0)
        }
        toolbar.addView(performance, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(toolbar)
        val display = FrameLayout(this)
        picture = Picture(this)
        display.addView(picture, FrameLayout.LayoutParams(-1, -1))
        display.addView(Controls(this), FrameLayout.LayoutParams(-1, -1))
        root.addView(display, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        val entry = intent.getStringExtra("entry")
        worker.post {
            if (closed) return@post
            try {
                val game = GameBoyFiles.open(this, uri, entry, type)
                files = game
                val timing = GameBoyNative.open(game.rom.absolutePath, File(filesDir, "cores/mgba/bios").absolutePath)
                    ?: error("mGBA에서 ROM을 열 수 없습니다.")
                ready = true
                framePeriodMs = 1000.0 / timing[0]
                readBattery(game)
                startAudio(timing[1].toInt())
                restartFrames()
            } catch (error: Exception) {
                showError(error.message ?: "게임을 열 수 없습니다.", true)
            } catch (_: LinkageError) {
                showError("mGBA 라이브러리를 로드할 수 없습니다.", true)
            }
        }
    }

    private fun readBattery(game: GameBoyFiles) {
        val save = game.save()
        if (!save.isFile) return
        if (save.length() !in 1L..512L * 1024) {
            showError("저장 데이터 크기가 올바르지 않습니다.", true)
            paused = true
            return
        }
        val bytes = save.readBytes()
        if (GameBoyNative.restore(false, bytes)) battery = bytes
        else {
            // Keep the existing file available if the core rejects the imported data.
            paused = true
            showError("게임 저장을 불러올 수 없습니다.", true)
        }
    }

    private fun startAudio(rate: Int) {
        val buffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        if (buffer <= 0) return
        audio = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
                .setBufferSizeInBytes(maxOf(buffer, rate / 10 * 4))
                .build()
        }.getOrNull()
    }

    private fun closesOrPauses() = !active || closed || paused

    private fun restartFrames() {
        worker.removeCallbacks(runFrame)
        if (!ready || closesOrPauses()) return
        audio?.play()
        val now = SystemClock.uptimeMillis()
        nextFrame = now.toDouble()
        measuredSince = now
        frameCount = 0
        worker.post(runFrame)
    }

    private fun suspendFrames() {
        worker.removeCallbacks(runFrame)
        audio?.let { if (it.playState == AudioTrack.PLAYSTATE_PLAYING) { it.pause(); it.flush() } }
        persistBattery()
    }

    private fun persistBattery() {
        if (!ready || (!played && battery == null)) return
        val game = files ?: return
        val bytes = GameBoyNative.save(false) ?: return
        if (battery?.contentEquals(bytes) == true) return
        try {
            GameFiles.write(game.save(), bytes)
            battery = bytes
        } catch (_: Exception) {
            showError("게임 저장을 기록할 수 없습니다.")
        }
    }

    private var played = false

    override fun onResume() {
        super.onResume()
        haptics = getSharedPreferences("playdock", MODE_PRIVATE).getInt("haptics", 35).coerceIn(0, 100)
        active = true
        worker.post { restartFrames() }
    }

    override fun onPause() {
        active = false
        touchKeys = 0
        padKeys = 0
        stick = 0
        held = 0
        worker.post { suspendFrames() }
        super.onPause()
    }

    override fun onDestroy() {
        closed = true
        worker.post {
            suspendFrames()
            if (ready) GameBoyNative.close()
            ready = false
            audio?.release()
            audio = null
            files?.rom?.delete()
        }
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("slot", slot)
        super.onSaveInstanceState(outState)
    }

    private fun togglePause() {
        paused = !paused
        pauseButton.text = if (paused) "계속" else "일시정지"
        worker.post { if (paused) suspendFrames() else restartFrames() }
    }

    private fun stateDialog() {
        val wasPaused = paused
        if (!wasPaused) togglePause()
        val slots = (1..5).map { "슬롯 $it" }.toTypedArray()
        AlertDialog.Builder(this).setTitle("저장 상태").setSingleChoiceItems(slots, slot - 1) { _, i -> slot = i + 1 }
            .setPositiveButton("저장") { _, _ -> useState(true) }
            .setNeutralButton("불러오기") { _, _ -> useState(false) }
            .setNegativeButton("취소", null)
            .setOnDismissListener { if (!wasPaused && paused) togglePause() }.show()
    }

    private fun useState(save: Boolean) {
        val selected = slot
        worker.post {
            val result = runCatching {
                val state = files?.state(selected) ?: error("게임을 불러오는 중입니다.")
                if (save) {
                    val bytes = GameBoyNative.save(true) ?: error("저장 상태를 만들 수 없습니다.")
                    GameFiles.write(state, bytes)
                } else {
                    if (!state.isFile) error("비어 있는 슬롯입니다.")
                    require(state.length() in 1L..8 * 1024 * 1024L) { "올바르지 않은 저장 상태입니다." }
                    check(GameBoyNative.restore(true, state.readBytes())) { "이 저장 상태를 불러올 수 없습니다." }
                }
            }
            showError(result.exceptionOrNull()?.message ?: if (save) "상태를 저장했습니다." else "상태를 불러왔습니다.")
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.source and (InputDevice.SOURCE_GAMEPAD or InputDevice.SOURCE_JOYSTICK) != 0) {
            val key = when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A -> 1 shl 8
                KeyEvent.KEYCODE_BUTTON_B -> 1
                KeyEvent.KEYCODE_BUTTON_L1 -> 1 shl 10
                KeyEvent.KEYCODE_BUTTON_R1 -> 1 shl 11
                KeyEvent.KEYCODE_BUTTON_SELECT -> 1 shl 2
                KeyEvent.KEYCODE_BUTTON_START -> 1 shl 3
                KeyEvent.KEYCODE_DPAD_UP -> UP
                KeyEvent.KEYCODE_DPAD_DOWN -> DOWN
                KeyEvent.KEYCODE_DPAD_LEFT -> LEFT
                KeyEvent.KEYCODE_DPAD_RIGHT -> RIGHT
                else -> 0
            }
            if (key != 0) {
                padKeys = if (event.action == KeyEvent.ACTION_DOWN) padKeys or key else padKeys and key.inv()
                held = touchKeys or padKeys or stick
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_JOYSTICK != InputDevice.SOURCE_JOYSTICK) {
            return super.onGenericMotionEvent(event)
        }
        fun axis(main: Int, hat: Int): Float {
            val hatValue = event.getAxisValue(hat)
            return if (kotlin.math.abs(hatValue) > 0.5f) hatValue else event.getAxisValue(main)
        }
        stick = direction(axis(MotionEvent.AXIS_X, MotionEvent.AXIS_HAT_X),
            axis(MotionEvent.AXIS_Y, MotionEvent.AXIS_HAT_Y), 0.4f)
        held = touchKeys or padKeys or stick
        return true
    }

    private fun direction(x: Float, y: Float, dead: Float): Int {
        val horizontal = if (x < -dead) LEFT else if (x > dead) RIGHT else 0
        val vertical = if (y < -dead) UP else if (y > dead) DOWN else 0
        return horizontal or vertical
    }

    private fun updateTouch(mask: Int) {
        val pressed = mask and touchKeys.inv()
        touchKeys = mask
        held = touchKeys or padKeys or stick
        val now = SystemClock.uptimeMillis()
        if (pressed == 0 || haptics == 0 || now - lastVibration < 45 || paused) return
        lastVibration = now
        @Suppress("DEPRECATION")
        val vibrator = getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= 26) {
            val amplitude = if (vibrator.hasAmplitudeControl()) (haptics * 255 / 100).coerceAtLeast(1)
                else VibrationEffect.DEFAULT_AMPLITUDE
            vibrator.vibrate(VibrationEffect.createOneShot(21, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(21L)
        }
    }

    private fun showError(message: String, fatal: Boolean = false) = runOnUiThread {
        if (!isFinishing && !isDestroyed) {
            if (fatal) AlertDialog.Builder(this).setMessage(message).setCancelable(false)
                .setPositiveButton("라이브러리로 돌아가기") { _, _ -> finish() }.show()
            else Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class Picture(context: Context) : View(context) {
        private var bitmap: Bitmap? = null
        private val paint = Paint()
        private val destination = RectF()
        fun setFrame(frame: IntArray) {
            val w = frame[0]
            val h = frame[1]
            val image = bitmap?.takeIf { it.width == w && it.height == h }
                ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            image.setPixels(frame, 2, w, 0, 0, w, h)
            bitmap = image
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            val image = bitmap ?: return
            val scale = minOf(width.toFloat() * 0.76f / image.width, height.toFloat() / image.height)
            val horizontal = (width - image.width * scale) / 2
            val vertical = (height - image.height * scale) / 2
            destination.set(horizontal, vertical, width - horizontal, height - vertical)
            canvas.drawBitmap(image, null, destination, paint)
        }
    }

    private data class Control(val label: String, val x: Float, val y: Float, val mask: Int)

    private inner class Controls(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val controls = listOf(
            Control("A", .93f, .56f, 1 shl 8), Control("B", .83f, .72f, 1),
            Control("L", .09f, .20f, 1 shl 10), Control("R", .91f, .20f, 1 shl 11),
            Control("SE", .35f, .89f, 1 shl 2), Control("ST", .65f, .89f, 1 shl 3),
        )
        private val radius get() = minOf(dp(39).toFloat(), width * .065f, height * .12f)

        override fun onDraw(canvas: Canvas) {
            controls.forEach { circle(canvas, it.label, width * it.x, height * it.y, it.mask) }
            val arm = radius * 1.25f
            circle(canvas, "▲", width * .12f, height * .63f - arm, UP)
            circle(canvas, "▼", width * .12f, height * .63f + arm, DOWN)
            circle(canvas, "◀", width * .12f - arm, height * .63f, LEFT)
            circle(canvas, "▶", width * .12f + arm, height * .63f, RIGHT)
        }

        private fun circle(canvas: Canvas, name: String, x: Float, y: Float, mask: Int) {
            paint.color = if (touchKeys and mask == 0) 0xce30474a.toInt() else 0xef9ae7d7.toInt()
            canvas.drawCircle(x, y, radius * .84f, paint)
            paint.color = if (touchKeys and mask == 0) Color.WHITE else 0xff0d3330.toInt()
            paint.textSize = radius * .55f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(name, x, y - (paint.ascent() + paint.descent()) / 2, paint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            var mask = 0
            if (event.actionMasked != MotionEvent.ACTION_CANCEL && event.actionMasked != MotionEvent.ACTION_UP) {
                for (index in 0 until event.pointerCount) {
                    if (event.actionMasked == MotionEvent.ACTION_POINTER_UP && index == event.actionIndex) continue
                    val x = event.getX(index)
                    val y = event.getY(index)
                    controls.forEach {
                        val dx = x - width * it.x
                        val dy = y - height * it.y
                        if (dx * dx + dy * dy < radius * radius) mask = mask or it.mask
                    }
                    val dx = x - width * .12f
                    val dy = y - height * .63f
                    if (kotlin.math.abs(dx) < radius * 2.25f && kotlin.math.abs(dy) < radius * 2.25f) {
                        mask = mask or direction(dx, dy, radius * .45f)
                    }
                }
            }
            updateTouch(mask)
            invalidate()
            if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
            return true
        }

        override fun performClick(): Boolean { super.performClick(); return true }
    }
}
