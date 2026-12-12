package com.nitin.filemanager

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
    private var folder: DocumentFile? = null
    private lateinit var body: LinearLayout
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); home() }
    private fun shell(title:String) {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(16,16,16,16) }
        root.addView(TextView(this).apply { text=title; textSize=24f; setPadding(0,8,0,18) })
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(body) })
        setContentView(root)
    }
    private fun home() {
        shell("File Manager")
        listOf("Main storage","Downloads","Images","Audio","Videos","Documents","Storage Analysis").forEach { label ->
            body.addView(Button(this).apply { text=label; setOnClickListener { if(folder==null) pickFolder() else browse(folder!!) } })
        }
        body.addView(Button(this).apply { text="Choose storage folder"; setOnClickListener { pickFolder() } })
    }
    private fun pickFolder() { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),41) }
    @Deprecated("Legacy result API for broad device compatibility")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==41 && resultCode==RESULT_OK) data?.data?.let { uri ->
            contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            folder=DocumentFile.fromTreeUri(this,uri); folder?.let { browse(it) }
        }
    }
    private fun browse(dir:DocumentFile) {
        folder=dir; shell(dir.name ?: "Storage")
        body.addView(Button(this).apply { text="← Home"; setOnClickListener { home() } })
        body.addView(Button(this).apply { text="+ New folder"; setOnClickListener { createFolder() } })
        dir.listFiles().sortedBy { !it.isDirectory }.forEach { item ->
            body.addView(Button(this).apply {
                text=(if(item.isDirectory) "📁 " else "📄 ")+(item.name ?: "Item")
                gravity=Gravity.START
                setOnClickListener { if(item.isDirectory) browse(item) else open(item) }
                setOnLongClickListener { menu(item); true }
            })
        }
    }
    private fun createFolder() {
        val edit=EditText(this).apply { hint="Folder name" }
        AlertDialog.Builder(this).setTitle("New folder").setView(edit).setNegativeButton("Cancel",null)
            .setPositiveButton("Create") { _,_ -> edit.text.toString().trim().takeIf { it.isNotEmpty() }?.let { folder?.createDirectory(it) }; folder?.let { browse(it) } }.show()
    }
    private fun menu(item:DocumentFile) {
        AlertDialog.Builder(this).setTitle(item.name).setItems(arrayOf("Open","Rename","Delete")) { _,which -> when(which) {
            0 -> if(item.isDirectory) browse(item) else open(item)
            1 -> { val e=EditText(this).apply { setText(item.name ?: "") }; AlertDialog.Builder(this).setTitle("Rename").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Save") { _,_ -> item.renameTo(e.text.toString()); folder?.let { browse(it) } }.show() }
            2 -> AlertDialog.Builder(this).setMessage("Delete ${item.name}?").setNegativeButton("Cancel",null).setPositiveButton("Delete") { _,_ -> item.delete(); folder?.let { browse(it) } }.show()
        } }.show()
    }
    private fun open(item:DocumentFile) { try { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(item.uri,item.type ?: "*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } catch(_:Exception) { Toast.makeText(this,"No compatible app found",Toast.LENGTH_SHORT).show() } }
}