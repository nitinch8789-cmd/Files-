package com.nitin.filemanager
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.net.Uri
import java.io.File
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.documentfile.provider.DocumentFile

class MainActivity : Activity() {
 private var rootFolder: DocumentFile?=null
 private var currentFolder: DocumentFile?=null
 private lateinit var content: LinearLayout
 private var query=""
 private var grid=true
 private val bg=Color.rgb(7,15,34)
 private val panel=Color.rgb(17,32,60)
 private val cyan=Color.rgb(57,213,238)
 private val white=Color.WHITE
 private val muted=Color.rgb(160,180,205)
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun shape(c:Int,s:Int=Color.TRANSPARENT)=GradientDrawable().apply{setColor(c);cornerRadius=dp(18).toFloat();if(s!=Color.TRANSPARENT)setStroke(dp(1),s)}
 private fun label(t:String,z:Float,c:Int=white,b:Boolean=false)=TextView(this).apply{text=t;textSize=z;setTextColor(c);if(b)setTypeface(null,Typeface.BOLD)}
 private fun btn(t:String,act:()->Unit)=label(t,14f,white,true).apply{gravity=Gravity.CENTER;setPadding(dp(13),dp(12),dp(13),dp(12));background=shape(panel,Color.rgb(40,72,112));setOnClickListener{act()}}
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);home()}
 private fun base(title:String,sub:String="File Manager"){
  val root=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(12),dp(16),dp(12));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(bg,Color.rgb(10,29,57),bg))}
  val top=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL}
  top.addView(label("▰",30f,cyan,true))
  val names=LinearLayout(this).apply{orientation=1;setPadding(dp(10),0,0,0)}
  names.addView(label(title,23f,white,true));names.addView(label(sub,11f,muted))
  top.addView(names,LinearLayout.LayoutParams(0,-2,1f));top.addView(btn("⌕"){search()})
  top.addView(btn("⋮"){drawer()},LinearLayout.LayoutParams(-2,-2).apply{leftMargin=dp(7)})
  root.addView(top)
  val scroll=ScrollView(this)
  content=LinearLayout(this).apply{orientation=1;setPadding(0,dp(14),0,dp(22))}
  scroll.addView(content);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f));setContentView(root)
 }
 private fun spacer(h:Int){content.addView(View(this),LinearLayout.LayoutParams(1,dp(h)))}
 private fun section(t:String){content.addView(label(t,15f,cyan,true).apply{setPadding(dp(3),dp(18),0,dp(10))})}
 private fun tile(icon:String,title:String,detail:String,act:()->Unit)=LinearLayout(this).apply{
  orientation=1;setPadding(dp(14),dp(14),dp(10),dp(14));background=shape(panel,Color.rgb(42,77,117));setOnClickListener{act()}
  addView(label(icon,28f,cyan,true));addView(label(title,15f,white,true));addView(label(detail,10f,muted))
 }
 private fun home(){
  base("G Files","Premium File Manager")
  val hero=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(16),dp(16),dp(16));background=shape(Color.rgb(20,49,83),cyan)}
  hero.addView(label("Nitin Chaudhary",23f,white,true));hero.addView(label("LOCAL STORAGE  •  FAST FILE ACCESS",10f,cyan,true))
  val actions=LinearLayout(this).apply{gravity=Gravity.CENTER}
  actions.addView(btn("Choose Storage"){pick()},LinearLayout.LayoutParams(0,-2,1f))
  actions.addView(btn("Network"){network()},LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(8)})
  hero.addView(actions);content.addView(hero)
  section("Storage")
  val cards=LinearLayout(this).apply{orientation=0}
  cards.addView(tile("📁","Main Storage","Browse files and folders"){if(rootFolder==null)pick() else browse(rootFolder!!)},LinearLayout.LayoutParams(0,-2,1f))
  cards.addView(tile("⬇","Downloads","Download directory"){category("Download")},LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(9)})
  content.addView(cards)
  section("Categories")
  listOf(listOf("▧  Images","▶  Videos"),listOf("♫  Audio","▤  Documents"),listOf("♧  APKs","▣  Archives"),listOf("▦  Apps","♲  Recycle Bin")).forEach{r->
   val line=LinearLayout(this).apply{orientation=0}
   r.forEachIndexed{i,v->line.addView(btn(v){category(v.substringAfter("  "))},LinearLayout.LayoutParams(0,dp(60),1f).apply{if(i==1)leftMargin=dp(8)})}
   content.addView(line);spacer(8)
  }
  section("File Tools")
  listOf("◷   Recent files","☆   Bookmarks","◉   Storage analysis","◌   Hidden files").forEach{content.addView(btn(it){info("This module will be added after the core file operations are complete.")});spacer(7)}
  content.addView(label("Choose a storage folder once. Android will remember the permission for future sessions.",11f,muted).apply{setPadding(dp(4),dp(12),dp(4),0)})
 }
 private fun pick(){
  if(Build.VERSION.SDK_INT>=30 && !Environment.isExternalStorageManager()){
   try { startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:"+packageName))) }
   catch(_:Exception){ startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
   Toast.makeText(this,"Allow access to manage all files, then return to G Files.",Toast.LENGTH_LONG).show()
  } else {
   rootFolder=DocumentFile.fromFile(Environment.getExternalStorageDirectory())
   rootFolder?.let{browse(it)}
  }
 }
 override fun onResume(){super.onResume();if(Build.VERSION.SDK_INT>=30 && Environment.isExternalStorageManager() && rootFolder==null){rootFolder=DocumentFile.fromFile(Environment.getExternalStorageDirectory());rootFolder?.let{browse(it)}}}
 @Deprecated("Legacy result API")
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==41&&resultCode==RESULT_OK)data?.data?.let{u->contentResolver.takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION);rootFolder=DocumentFile.fromTreeUri(this,u);rootFolder?.let{browse(it)}}}
 private fun browse(dir:DocumentFile){
  currentFolder=dir;base(dir.name?:"Storage","LOCAL  /  "+(dir.name?:"Root"))
  val tools=LinearLayout(this).apply{orientation=0}
  tools.addView(btn("‹ Home"){home()},LinearLayout.LayoutParams(0,-2,1f))
  tools.addView(btn("+ Folder"){newFolder()},LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(5)})
  tools.addView(btn(if(grid)"List" else "Grid"){grid=!grid;browse(dir)},LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(5)})
  content.addView(tools);content.addView(label(dir.uri.path?:"",10f,muted).apply{setPadding(dp(4),dp(12),0,dp(12))})
  val files=try{dir.listFiles().toList().sortedWith(compareBy<DocumentFile>{!it.isDirectory}.thenBy{it.name?.lowercase()?:""})}catch(_:Exception){emptyList()}
  val shown=files.filter{(it.name?:"").contains(query,true)}
  if(shown.isEmpty())content.addView(label("This folder is empty",14f,muted).apply{setPadding(dp(12),dp(25),0,0)})
  shown.forEach{f->
   val row=LinearLayout(this).apply{orientation=0;gravity=Gravity.CENTER_VERTICAL;setPadding(dp(12),dp(10),dp(8),dp(10));background=shape(panel);setOnClickListener{if(f.isDirectory)browse(f)else open(f)};setOnLongClickListener{menu(f);true}}
   row.addView(label(if(f.isDirectory)"📁" else icon(f.name),25f))
   val info=LinearLayout(this).apply{orientation=1;setPadding(dp(12),0,0,0)}
   info.addView(label(f.name?:"Unnamed",14f,white,true));info.addView(label(if(f.isDirectory)"Folder" else size(f.length()),10f,muted))
   row.addView(info,LinearLayout.LayoutParams(0,-2,1f));row.addView(btn("⋮"){menu(f)})
   content.addView(row);spacer(6)
  }
  query=""
 }
 private fun icon(n:String?):String{val x=n?.lowercase()?:"";return when{listOf(".jpg",".png",".webp").any{x.endsWith(it)}->"▧";listOf(".mp4",".mkv").any{x.endsWith(it)}->"▶";listOf(".mp3",".wav").any{x.endsWith(it)}->"♫";listOf(".zip",".7z").any{x.endsWith(it)}->"▣";else->"▤"}}
 private fun size(n:Long)=when{n<1024->"$n B";n<1048576->"\${n/1024} KB";else->String.format("%.1f MB",n/1048576.0)}
 private fun newFolder(){val e=EditText(this).apply{hint="Folder name"};AlertDialog.Builder(this).setTitle("Create folder").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Create"){_,_->val n=e.text.toString().trim();if(n.isNotEmpty())currentFolder?.createDirectory(n);currentFolder?.let{browse(it)}}.show()}
 private fun menu(f:DocumentFile){AlertDialog.Builder(this).setTitle(f.name).setItems(arrayOf("Open","Rename","Delete","Details")){_,i->when(i){0->if(f.isDirectory)browse(f)else open(f);1->rename(f);2->AlertDialog.Builder(this).setMessage("Delete "+f.name+"?").setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->f.delete();currentFolder?.let{browse(it)}}.show();3->info("Name: "+f.name+"\nType: "+if(f.isDirectory)"Folder" else f.type+"\nSize: "+size(f.length()))}}.show()}
 private fun rename(f:DocumentFile){val e=EditText(this).apply{setText(f.name?:"")};AlertDialog.Builder(this).setTitle("Rename").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->f.renameTo(e.text.toString().trim());currentFolder?.let{browse(it)}}.show()}
 private fun open(f:DocumentFile){try{startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(f.uri,f.type?:"*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(_:Exception){Toast.makeText(this,"No compatible app found",Toast.LENGTH_SHORT).show()}}
 private fun search(){val e=EditText(this).apply{hint="Search current folder"};AlertDialog.Builder(this).setTitle("Search").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Search"){_,_->query=e.text.toString();currentFolder?.let{browse(it)}?:pick()}.show()}
 private fun category(name:String){
  val root=rootFolder;if(root==null){pick();return}
  val folder=root.findFile(name);if(folder?.isDirectory==true){browse(folder);return}
  val ext=when(name.lowercase()){"images"->listOf("jpg","jpeg","png","webp","gif");"videos"->listOf("mp4","mkv","mov","avi");"audio"->listOf("mp3","wav","m4a","flac");"documents"->listOf("pdf","doc","docx","txt");"apks"->listOf("apk");"archives","zip"->listOf("zip","7z","rar","tar");else->emptyList()}
  val found=root.listFiles().filter{f->ext.any{f.name?.lowercase()?.endsWith("."+it)==true}}
  base(name,"CATEGORY VIEW");found.forEach{f->content.addView(btn(icon(f.name)+"   "+f.name+"   •   "+size(f.length())){open(f)});spacer(6)}
  if(found.isEmpty())content.addView(label("No matching items in the selected root folder.",13f,muted))
 }
 private fun drawer(){AlertDialog.Builder(this).setTitle("G Files • Menu").setItems(arrayOf("Home","Main Storage","Downloads","Recent files","Bookmarks","Storage analysis","Settings","Network storage")){_,i->when(i){0->home();1->if(rootFolder==null)pick()else browse(rootFolder!!);2->category("Download");3,4,5,6->info("This section is planned for the next feature module.");7->network()}}.show()}
 private fun network(){info("Network locations such as SMB, FTP, SFTP and WebDAV need a separate network module. This build currently handles local storage.")}
 private fun info(m:String){AlertDialog.Builder(this).setMessage(m).setPositiveButton("OK",null).show()}
}