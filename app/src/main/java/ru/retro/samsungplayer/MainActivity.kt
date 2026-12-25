package ru.retro.samsungplayer

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {
    private var player: MediaPlayer? = null
    private var currentUri: Uri? = null
    private var duration = 0
    private var repeat = false
    private var shuffle = false
    private var muted = false
    private var volume = 1f
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var title: TextView
    private lateinit var album: TextView
    private lateinit var artist: TextView
    private lateinit var ticker: TextView
    private lateinit var cover: ImageView
    private lateinit var elapsed: TextView
    private lateinit var total: TextView
    private lateinit var seek: SeekBar
    private lateinit var play: Button
    private lateinit var repeatButton: Button
    private lateinit var shuffleButton: Button
    private lateinit var volumeButton: Button
    private var dragging = false

    private val tick = object : Runnable {
        override fun run() {
            val p = player
            if (p != null && !dragging) {
                val pos = p.currentPosition
                seek.progress = pos
                elapsed.text = time(pos)
            }
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.navigationBarColor = Color.rgb(19, 8, 43)
        window.statusBarColor = Color.rgb(19, 8, 43)
        buildUi()
        handler.post(tick)
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(22, 16, 22, 16)
            setBackgroundColor(Color.rgb(25, 8, 52))
        }
        setContentView(root)

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
        }
        root.addView(left, LinearLayout.LayoutParams(0, -1, 0.43f))

        val artFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(46, 28, 83))
            setPadding(8, 8, 8, 8)
        }
        left.addView(artFrame, LinearLayout.LayoutParams(-1, 0, 0.68f))
        cover = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.rgb(218, 228, 246))
            setImageResource(android.R.drawable.ic_media_play)
            imageTintList = android.content.res.ColorStateList.valueOf(Color.rgb(60, 75, 120))
        }
        artFrame.addView(cover, FrameLayout.LayoutParams(-1, -1))

        title = infoText(20, true, Color.rgb(210, 224, 255))
        album = infoText(18, false, Color.rgb(185, 204, 245))
        artist = infoText(18, false, Color.rgb(185, 204, 245))
        left.addView(title)
        left.addView(album)
        left.addView(artist)

        val times = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        elapsed = infoText(15, true, Color.WHITE)
        total = infoText(15, true, Color.WHITE)
        times.addView(elapsed, LinearLayout.LayoutParams(0, -2, 1f))
        times.addView(total)
        left.addView(times)

        seek = SeekBar(this).apply {
            max = 1000
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(125, 137, 190))
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.rgb(215, 220, 250))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(70, 58, 105))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(s: SeekBar?) { dragging = true }
                override fun onStopTrackingTouch(s: SeekBar?) {
                    player?.seekTo(s?.progress ?: 0); dragging = false
                }
                override fun onProgressChanged(s: SeekBar?, p: Int, user: Boolean) { if (user) elapsed.text = time(p) }
            })
        }
        left.addView(seek)

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; }
        left.addView(controls)
        fun control(label: String, action: () -> Unit): Button {
            return Button(this).apply {
                text = label; textSize = 17f; isAllCaps = false
                setTextColor(Color.rgb(220, 230, 255))
                backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(38, 31, 76))
                setOnClickListener { action() }
            }
        }
        play = control("Ⅱ", { togglePlay() })
        controls.addView(play, LinearLayout.LayoutParams(0, 54, 1f).apply { setMargins(2, 0, 2, 0) })
        controls.addView(control("◀◀", { seekBy(-10000) }), LinearLayout.LayoutParams(0, 54, 1f))
        controls.addView(control("▶▶", { seekBy(10000) }), LinearLayout.LayoutParams(0, 54, 1f))
        controls.addView(control("|◀", { previous() }), LinearLayout.LayoutParams(0, 54, 1f))
        controls.addView(control("▶|", { next() }), LinearLayout.LayoutParams(0, 54, 1f))

        val modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        left.addView(modes)
        repeatButton = control("↻", { repeat = !repeat; repeatButton.alpha = if (repeat) 1f else .55f })
        shuffleButton = control("⤨", { shuffle = !shuffle; shuffleButton.alpha = if (shuffle) 1f else .55f })
        volumeButton = control("◖))", { muted = !muted; player?.setVolume(if (muted) 0f else volume, if (muted) 0f else volume); volumeButton.text = if (muted) "×" else "◖))" })
        modes.addView(repeatButton, LinearLayout.LayoutParams(0, 50, 1f))
        modes.addView(shuffleButton, LinearLayout.LayoutParams(0, 50, 1f))
        modes.addView(volumeButton, LinearLayout.LayoutParams(0, 50, 1f))

        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 6, 8, 0) }
        root.addView(right, LinearLayout.LayoutParams(0, -1, 0.57f))
        ticker = TextView(this).apply {
            text = "♫  ВЫБЕРИТЕ МУЗЫКУ                                      SAMSUNG"
            textSize = 17f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(255, 225, 75))
            setBackgroundColor(Color.rgb(44, 21, 64))
            setPadding(12, 10, 12, 10)
            setBackgroundResource(android.R.drawable.dialog_holo_light_frame)
        }
        right.addView(ticker, LinearLayout.LayoutParams(-1, -2))
        val hint = TextView(this).apply {
            text = "Локальная музыкальная коллекция\n\nНажмите «Открыть музыку», чтобы выбрать аудиофайл."
            textSize = 17f; setTextColor(Color.rgb(105, 91, 145)); gravity = Gravity.CENTER
        }
        right.addView(hint, LinearLayout.LayoutParams(-1, 0, 1f))
        right.addView(control("＋  Открыть музыку", { pickAudio() }), LinearLayout.LayoutParams(-1, 54))
    }

    private fun infoText(size: Int, bold: Boolean, color: Int) = TextView(this).apply {
        textSize = size.toFloat(); setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(4, 2, 4, 2)
        text = if (size == 20) "Нет воспроизводимой композиции" else " "
    }

    private fun pickAudio() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
        }
        startActivityForResult(i, 41)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) data?.data?.let { uri ->
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            loadTrack(uri)
        }
    }

    private fun loadTrack(uri: Uri) {
        try {
            player?.release()
            currentUri = uri
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(this, uri)
            val name = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Неизвестная композиция"
            val albumName = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Локальная музыка"
            val artistName = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Неизвестный исполнитель"
            title.text = name
            album.text = albumName
            artist.text = artistName
            ticker.text = "♫  $name                                      $artistName"
            val bytes = mmr.embeddedPicture
            if (bytes != null) cover.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
            else cover.setImageResource(android.R.drawable.ic_media_play)
            mmr.release()

            player = MediaPlayer().apply {
                setDataSource(this@MainActivity, uri)
                setOnPreparedListener {
                    duration = it.duration
                    seek.max = duration
                    total.text = time(duration)
                    it.start()
                    play.text = "Ⅱ"
                }
                setOnCompletionListener {
                    if (repeat) { it.seekTo(0); it.start() } else play.text = "▶"
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть этот аудиофайл", Toast.LENGTH_LONG).show()
        }
    }

    private fun togglePlay() {
        val p = player ?: run { pickAudio(); return }
        if (p.isPlaying) { p.pause(); play.text = "▶" }
        else { p.start(); play.text = "Ⅱ" }
    }
    private fun seekBy(delta: Int) { player?.let { it.seekTo((it.currentPosition + delta).coerceIn(0, it.duration)) } }
    private fun previous() { player?.seekTo(0) }
    private fun next() { player?.seekTo(0); player?.start() }
    private fun time(ms: Int): String = String.format(Locale.US, "%d:%02d", ms / 60000, (ms / 1000) % 60)

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        player?.release()
        player = null
        super.onDestroy()
    }
}
