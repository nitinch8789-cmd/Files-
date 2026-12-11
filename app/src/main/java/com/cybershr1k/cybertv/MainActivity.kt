package com.cybershr1k.cybertv

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.documentfile.provider.DocumentFile
import java.text.DecimalFormat

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 10, 18)
    private val card = Color.rgb(17, 27, 43)
    private val cyan = Color.rgb(72, 223, 255)
    private val muted = Color.rgb(164, 181, 204)
    private val prefs by lazy { getSharedPreferences("cyber_tv", MODE_PRIVATE) }
    private var root: DocumentFile? = null
    private var current: DocumentFile? = null
    private var filter = "ALL"
    private var clipboard: DocumentFile? = null
    private var moveMode = false
    private lateinit var list: LinearLayout
    private lateinit var path: TextView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        buildUi()
        restoreFolder()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(34), dp(22), dp(34), dp(18))
            background = shape(bg, Color.rgb(40, 91, 120), 20)
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(this).apply {
            text = "CYBER TV"; textSize = 30f; setTextColor(cyan)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(TextView(this).apply {
            text = "FILE COMMAND CENTER  •  v1.0"; textSize = 12f; setTextColor(muted)
        })
        shell.addView(header)
        shell.addView(View(this).apply { setBackgroundColor(Color.rgb(40, 75, 100)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(14); bottomMargin = dp(14) })

        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        action(actions, "OPEN STORAGE") { chooseFolder() }
        action(actions, "HOME") { current = root; render() }
        action(actions, "REFRESH") { render() }
        action(actions, "PASTE") { paste() }
        action(actions, "INFO") { storageInfo() }
        shell.addView(actions)

        path = TextView(this).apply { textSize = 14f; setTextColor(cyan); setPadding(0, dp(16), 0, dp(8)) }
        shell.addView(path)
        val filters = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        listOf("ALL", "FOLDERS", "IMAGES", "VIDEOS", "AUDIO", "DOCS").forEach { f ->
            val b = button(f, true)
            b.setOnClickListener { filter = f; render() }
            filters.addView(b, LinearLayout.LayoutParams(-2, dp(40)).apply { rightMargin = dp(7) })
        }
        shell.addView(filters)
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, dp(8)) }
        scroll.addView(list)
        shell.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        status = TextView(this).apply { textSize = 12f; setTextColor(muted); setPadding(0, dp(8), 0, 0) }
        shell.addView(status)
        setContentView(shell)
    }

    private fun action(row: LinearLayout, label: String, run: () -> Unit) {
        val b = button(label)
        b.setOnClickListener { run() }
        row.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(7) })
    }

    private fun button(label: String, small: Boolean = false) = Button(this).apply {
        text = label; textSize = if (small) 10f else 11f; isAllCaps = false
        setTextColor(Color.WHITE); background = shape(Color.rgb(24, 43, 64), Color.rgb(48, 91, 118), 10)
        minHeight = dp(if (small) 38 else 46); minWidth = dp(58)
        stateListAnimator = null
        setOnFocusChangeListener { v, focus ->
            v.background = shape(if (focus) Color.rgb(20, 104, 132) else Color.rgb(24, 43, 64),
                if (focus) cyan else Color.rgb(48, 91, 118), 10)
            v.scaleX = if (focus) 1.04f else 1f; v.scaleY = if (focus) 1.04f else 1f
        }
    }

    private fun chooseFolder() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        startActivityForResult(i, 41)
    }

    @Deprecated("Legacy callback retained for broad Android TV compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            runCatching { contentResolver.takePersistableUriPermission(uri, flags) }
            root = DocumentFile.fromTreeUri(this, uri); current = root
            prefs.edit().putString("tree", uri.toString()).apply()
            render()
        }
    }

    private fun restoreFolder() {
        prefs.getString("tree", null)?.let { saved ->
            runCatching { root = DocumentFile.fromTreeUri(this, Uri.parse(saved)); current = root }
        }
        render()
    }

    private fun render() {
        list.removeAllViews()
        val dir = current
        if (dir == null || !dir.isDirectory) {
            path.text = "NO STORAGE LOCATION SELECTED"
            status.text = "Choose OPEN STORAGE and grant access to internal storage or a USB folder."
            list.addView(TextView(this).apply {
                text = "WELCOME TO CYBER TV\n\nBrowse internal storage and USB drives with your remote.\n\nSelect OPEN STORAGE to begin."
                textSize = 21f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                setPadding(dp(45), dp(60), dp(45), dp(60))
            })
            return
        }
        path.text = "LOCATION  /  ${dir.name ?: "Storage"}"
        val files = runCatching { dir.listFiles().toList().sortedWith(compareBy<DocumentFile> { !it.isDirectory }.thenBy { it.name?.lowercase() ?: "" }) }.getOrDefault(emptyList())
        val shown = files.filter { matches(it) }
        status.text = "${shown.size} ITEMS  •  ${size(files.filter { it.isFile }.sumOf { it.length() })} IN THIS FOLDER"
        if (shown.isEmpty()) list.addView(TextView(this).apply {
            text = "No items in this category"; textSize = 18f; setTextColor(muted); setPadding(dp(20), dp(30), 0, dp(20))
        })
        shown.forEach { file -> list.addView(fileRow(file)) }
        if (dir.uri != root?.uri) {
            val up = button("←  PARENT FOLDER")
            up.setOnClickListener { current = dir.parentFile ?: root; render() }
            list.addView(up, LinearLayout.LayoutParams(-1, dp(48)))
        }
    }

    private fun matches(f: DocumentFile): Boolean {
        if (filter == "ALL") return true
        if (filter == "FOLDERS") return f.isDirectory
        if (f.isDirectory) return false
        val mime = f.type ?: ""
        return when (filter) {
            "IMAGES" -> mime.startsWith("image/")
            "VIDEOS" -> mime.startsWith("video/")
            "AUDIO" -> mime.startsWith("audio/")
            "DOCS" -> mime.startsWith("text/") || mime.contains("pdf") || mime.contains("officedocument") || mime.contains("msword")
            else -> true
        }
    }

    private fun fileRow(f: DocumentFile): View {
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(14), dp(7), dp(10), dp(7))
            background = shape(card, Color.rgb(43, 79, 105), 12)
            isFocusable = true; isFocusableInTouchMode = true
            setOnFocusChangeListener { v, focus ->
                v.background = shape(if (focus) Color.rgb(24, 75, 99) else card, if (focus) cyan else Color.rgb(43, 79, 105), 12)
            }
        }
        row.addView(TextView(this).apply {
            text = if (f.isDirectory) "▣" else icon(f.type); textSize = 25f; setTextColor(cyan); gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        labels.addView(TextView(this).apply { text = f.name ?: "Unnamed"; textSize = 16f; setTextColor(Color.WHITE); maxLines = 1 })
        labels.addView(TextView(this).apply {
            text = if (f.isDirectory) "FOLDER" else "${f.type ?: "FILE"}  •  ${size(f.length())}"
            textSize = 11f; setTextColor(muted)
        })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        val opts = button("OPTIONS", true)
        opts.setOnClickListener { options(f) }; row.addView(opts)
        row.setOnClickListener { if (f.isDirectory) { current = f; filter = "ALL"; render() } else open(f) }
        row.setOnKeyListener { _, code, event ->
            if (event.action == KeyEvent.ACTION_DOWN && (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_BUTTON_Y)) { options(f); true } else false
        }
        return row.apply { layoutParams = LinearLayout.LayoutParams(-1, dp(68)).apply { bottomMargin = dp(7) } }
    }

    private fun icon(m: String?) = when {
        m == null -> "▤"; m.startsWith("image/") -> "▧"; m.startsWith("video/") -> "▶"
        m.startsWith("audio/") -> "♫"; m.contains("pdf") -> "▥"; else -> "▤"
    }

    private fun open(f: DocumentFile) {
        runCatching {
            val i = Intent(Intent.ACTION_VIEW).setDataAndType(f.uri, f.type ?: "*/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(i, "Open with"))
        }.onFailure { toast("No compatible app found.") }
    }

    private fun options(f: DocumentFile) {
        val entries = arrayOf("Open", "Details", "Copy", "Move", "Rename", "Delete")
        AlertDialog.Builder(this).setTitle(f.name ?: "File options").setItems(entries) { _, which ->
            when (which) {
                0 -> if (f.isDirectory) { current = f; render() } else open(f)
                1 -> details(f)
                2 -> { clipboard = f; moveMode = false; toast("Copied. Open destination and choose PASTE.") }
                3 -> { clipboard = f; moveMode = true; toast("Ready to move. Open destination and choose PASTE.") }
                4 -> rename(f)
                5 -> AlertDialog.Builder(this).setTitle("Delete item?").setMessage("This cannot be undone.")
                    .setNegativeButton("CANCEL", null).setPositiveButton("DELETE") { _, _ ->
                        if (f.delete()) { toast("Deleted"); render() } else toast("Delete failed")
                    }.show()
            }
        }.show()
    }

    private fun paste() {
        val src = clipboard ?: run { toast("Choose Copy or Move on an item first."); return }
        val dst = current ?: run { toast("Choose a destination folder."); return }
        if (!dst.isDirectory || src.uri == dst.uri) { toast("Invalid destination."); return }
        try {
            copyInto(src, dst, uniqueName(dst, src.name ?: "item"))
            if (moveMode && !src.delete()) toast("Copied; original could not be deleted.")
            else toast(if (moveMode) "Moved successfully." else "Copied successfully.")
            clipboard = null; render()
        } catch (e: Exception) { toast("Operation failed: ${e.message ?: "storage error"}") }
    }

    private fun copyInto(src: DocumentFile, dst: DocumentFile, name: String) {
        if (src.isDirectory) {
            val folder = dst.createDirectory(name) ?: error("Cannot create folder")
            src.listFiles().forEach { child -> copyInto(child, folder, uniqueName(folder, child.name ?: "item")) }
        } else {
            val target = dst.createFile(src.type ?: "application/octet-stream", name) ?: error("Cannot create file")
            contentResolver.openInputStream(src.uri).use { input ->
                requireNotNull(input) { "Cannot read source" }
                contentResolver.openOutputStream(target.uri, "w").use { output ->
                    requireNotNull(output) { "Cannot write destination" }; input.copyTo(output)
                }
            }
        }
    }

    private fun uniqueName(dir: DocumentFile, name: String): String {
        if (dir.findFile(name) == null) return name
        val dot = name.lastIndexOf('.'); val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 1
        while (dir.findFile("$base ($n)$ext") != null) n++
        return "$base ($n)$ext"
    }

    private fun rename(f: DocumentFile) {
        val edit = EditText(this).apply { setText(f.name ?: ""); setTextColor(Color.WHITE) }
        AlertDialog.Builder(this).setTitle("Rename item").setView(edit)
            .setNegativeButton("CANCEL", null).setPositiveButton("RENAME") { _, _ ->
                val name = edit.text.toString().trim()
                if (name.isNotBlank() && f.renameTo(name)) { toast("Renamed"); render() } else toast("Rename failed")
            }.show()
    }

    private fun details(f: DocumentFile) {
        AlertDialog.Builder(this).setTitle("ITEM DETAILS")
            .setMessage("Name: ${f.name}\nType: ${if (f.isDirectory) "Folder" else f.type ?: "Unknown"}\nSize: ${size(f.length())}\nModified: ${f.lastModified()}")
            .setPositiveButton("CLOSE", null).show()
    }

    private fun storageInfo() {
        val dir = current ?: run { toast("Select storage first"); return }
        val items = runCatching { dir.listFiles().toList() }.getOrDefault(emptyList())
        AlertDialog.Builder(this).setTitle("FOLDER INFO")
            .setMessage("Folders: ${items.count { it.isDirectory }}\nFiles: ${items.count { it.isFile }}\nFile data: ${size(items.filter { it.isFile }.sumOf { it.length() })}\n\nDevice-wide capacity is not exposed by the selected-folder access API.")
            .setPositiveButton("OK", null).show()
    }

    private fun size(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB"); var value = bytes.toDouble(); var i = 0
        while (value >= 1024 && i < units.lastIndex) { value /= 1024; i++ }
        return "${DecimalFormat("#.##").format(value)} ${units[i]}"
    }

    private fun shape(fill: Int, stroke: Int, radius: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = dp(radius).toFloat(); setColor(fill); setStroke(dp(1), stroke)
        }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    override fun onBackPressed() {
        val parent = current?.parentFile
        if (parent != null && current?.uri != root?.uri) { current = parent; render() }
        else super.onBackPressed()
    }
}
