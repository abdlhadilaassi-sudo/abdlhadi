package com.jumplog.app
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.room.Room
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID

private val Blue=Color(0xFF1450C8)
private val Orange=Color(0xFFFF6A1F)
private val Green=Color(0xFF127A46)
private val Brown=Color(0xFF9A3B12)
class MainActivity:ComponentActivity(){
 private val db by lazy { Room.databaseBuilder(applicationContext,JumpDatabase::class.java,"jump-log.db").build() }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{
  val dark=isSystemInDarkTheme()
  MaterialTheme(colorScheme=if(dark) darkColorScheme(primary=Color(0xFF9DBBFF),background=Color(0xFF0B1220),surface=Color(0xFF141D30),secondary=Orange) else lightColorScheme(primary=Blue,background=Color(0xFFEEF2F8),surface=Color.White,secondary=Orange)){ JumpApp(db.store()) }
 }}
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun JumpApp(store:Store){
 val scope=rememberCoroutineScope(); val ctx=LocalContext.current
 val settings by store.settings().collectAsState(initial=null)
 val checks by store.checks().collectAsState(initial=emptyList())
 val guides by store.guides().collectAsState(initial=emptyList())
 LaunchedEffect(Unit){store.initialize(Settings())}
 val st=settings
 if(st==null){ Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()};return }
 val raw=Plan.offset(st.startDate); val now=raw.coerceIn(0,83)
 var tab by rememberSaveable { mutableIntStateOf(0) }; var selected by rememberSaveable { mutableIntStateOf(now) }; var week by rememberSaveable { mutableIntStateOf(now/7+1) }; var guide by rememberSaveable { mutableStateOf<String?>(null) }
 val done=checks.count{it.status=="done"&&!Plan.session(it.week,it.day).rest}
 fun save(c:CheckIn){scope.launch{store.save(c);Toast.makeText(ctx,"Saved",Toast.LENGTH_SHORT).show()}}
 BackHandler(guide!=null){guide=null}
 Scaffold(containerColor=MaterialTheme.colorScheme.background,topBar={Column(Modifier.fillMaxWidth().background(Blue).padding(18.dp)){
 Text("JUMP LOG",color=Color.White,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(when{raw<0->"Program starts ${st.startDate}";raw>=84->"Program finished";else->"Week ${now/7+1} of 12 · ${Plan.days[now%7]}"},color=Color.White,modifier=Modifier.weight(1f));Text("$done / 71",color=Color.White)}
 Spacer(Modifier.height(10.dp));LinearProgressIndicator(progress={done/71f},modifier=Modifier.fillMaxWidth().height(8.dp),color=Orange,trackColor=Color.White.copy(alpha=.25f))
 }},bottomBar={NavigationBar { listOf("Today","Week","Exercises","Progress").forEachIndexed{i,t->NavigationBarItem(selected=tab==i,onClick={tab=i;guide=null;if(i==0)selected=now;if(i==1)week=selected/7+1},icon={Text(listOf("✓","▦","↔","▥")[i],style=MaterialTheme.typography.titleLarge)},label={Text(t)})} }}){pad->
 key(tab,selected){Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 when(tab){
 0-> {val w=selected/7+1;val d=selected%7;val s=Plan.session(w,d);val c=checks.find{it.week==w&&it.day==d}?:CheckIn(w,d)
 key(selected){DayCard(w,d,st.startDate.plusDays(selected.toLong()),s,c,guides,{guide=it},::save)}
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){OutlinedButton(onClick={selected--},enabled=selected>0){Text("← Previous day")};OutlinedButton(onClick={selected++},enabled=selected<83){Text("Next day →")}}
 }
 1-> Panel{Heading("Week $week");Text(Plan.months[(week-1)/4]);Plan.targets[week]?.let{Text("Test: ${it.first}")};Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){(1..12).forEach{FilterChip(selected=week==it,onClick={week=it},label={Text("$it")})}}
 (0..6).forEach{d->val s=Plan.session(week,d);val c=checks.find{it.week==week&&it.day==d};Row(Modifier.fillMaxWidth().clickable{selected=(week-1)*7+d;tab=0}.heightIn(min=64.dp).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Text(Plan.days[d].take(3),fontWeight=FontWeight.Bold,modifier=Modifier.width(42.dp));Column(Modifier.weight(1f)){Text(s.title);if(!c?.comment.isNullOrBlank())Text(c!!.comment.lineSequence().first(),maxLines=1,style=MaterialTheme.typography.bodySmall)};val status=when{c?.status=="done"->"Done";c?.status=="skipped"->"Skipped";raw in 0..83&&now==(week-1)*7+d->"Today";s.rest->"Rest";else->"To do"};Text(status,color=when(status){"Done"->Green;"Skipped"->Brown;"Today"->Orange;else->MaterialTheme.colorScheme.onSurface},modifier=Modifier.padding(start=8.dp))};HorizontalDivider()}}
 2-> Panel{Heading("Exercises");Text("Tap an exercise to add your own guide.");Plan.library.forEach{(group,names)->Text(group,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=14.dp));names.forEach{n->ExerciseRow(n,"","",guides.any{it.name==n&&it.hasGuide}){guide=n}}}}
 3-> ProgressPanel(st,checks,done){scope.launch{store.save(it);selected=Plan.offset(it.startDate).coerceIn(0,83);Toast.makeText(ctx,"Settings saved",Toast.LENGTH_SHORT).show()}}
 }
 }}
 }
 guide?.let{n->GuideSheet(n,guides.find{it.name==n}?:ExerciseGuide(n),{guide=null}){g->store.save(g)}}
}
@Composable private fun Panel(content:@Composable ColumnScope.()->Unit){Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)}}
@Composable private fun Heading(t:String){Text(t,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)}
@Composable private fun ExerciseRow(n:String,sets:String,note:String,has:Boolean,onClick:()->Unit){Row(Modifier.fillMaxWidth().clickable(onClick=onClick).heightIn(min=56.dp).padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(n,fontWeight=FontWeight.Medium);if(note.isNotBlank())Text(note,style=MaterialTheme.typography.bodySmall)};Text(sets,fontWeight=FontWeight.Bold);Text(if(has)"▶" else "+",color=if(has)Orange else MaterialTheme.colorScheme.primary,modifier=Modifier.padding(start=12.dp))};HorizontalDivider()}
@Composable private fun DayCard(w:Int,d:Int,date:LocalDate,s:Session,c:CheckIn,guides:List<ExerciseGuide>,open:(String)->Unit,save:(CheckIn)->Unit){
 var comment by rememberSaveable(c.updatedAt) {mutableStateOf(c.comment)};var jump by rememberSaveable(c.updatedAt){mutableStateOf(c.jumpCm?.toString()?:"")};var weight by rememberSaveable(c.updatedAt){mutableStateOf(c.weightKg?.toString()?:"")};var status by rememberSaveable(c.updatedAt){mutableStateOf(c.status)}
 fun record(){save(CheckIn(w,d,status,comment.trim(),jump.toDoubleOrNull(),weight.toDoubleOrNull(),System.currentTimeMillis()))}
 Panel{Text("Week $w · ${Plan.days[d]} · $date",style=MaterialTheme.typography.bodySmall);Heading(s.title);if(s.note.isNotBlank())Text(s.note,modifier=Modifier.background(MaterialTheme.colorScheme.primaryContainer,RoundedCornerShape(10.dp)).padding(12.dp));s.exercises.forEach{e->ExerciseRow(e.name,e.sets,e.note,guides.any{it.name==e.name&&it.hasGuide}){open(e.name)}};if(s.rest)Text("Rest well. Sleep 8 hours.")
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={status=if(status=="done")"" else "done";record()},modifier=Modifier.weight(1f).heightIn(min=52.dp),colors=ButtonDefaults.buttonColors(containerColor=if(status=="done")Green else MaterialTheme.colorScheme.surfaceVariant,contentColor=if(status=="done")Color.White else MaterialTheme.colorScheme.onSurface)){Text("✓ Done")};Button(onClick={status=if(status=="skipped")"" else "skipped";record()},modifier=Modifier.weight(1f).heightIn(min=52.dp),colors=ButtonDefaults.buttonColors(containerColor=if(status=="skipped")Brown else MaterialTheme.colorScheme.surfaceVariant,contentColor=if(status=="skipped")Color.White else MaterialTheme.colorScheme.onSurface)){Text("Skipped")}}
 OutlinedTextField(comment,{comment=it},label={Text("Comment")},placeholder={Text("Weights, energy, how it felt…")},modifier=Modifier.fillMaxWidth().heightIn(min=110.dp));Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){NumberField(jump,{jump=it},if(w in listOf(4,8,12))"Jump cm · test week" else "Jump (cm)",Modifier.weight(1f));NumberField(weight,{weight=it},"Weight (kg)",Modifier.weight(1f))};Button(onClick={record()},modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text("Save")}}
}
@Composable private fun NumberField(v:String,change:(String)->Unit,label:String,modifier:Modifier=Modifier){OutlinedTextField(v,change,label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=modifier)}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun ProgressPanel(st:Settings,checks:List<CheckIn>,done:Int,save:(Settings)->Unit){
 val rows=checks.filter{it.jumpCm!=null||it.weightKg!=null};val last=rows.lastOrNull{it.jumpCm!=null}?.jumpCm;val kg=rows.lastOrNull{it.weightKg!=null}?.weightKg;val gain=if(last!=null&&st.baseJumpCm!=null)last-st.baseJumpCm else null
 var base by rememberSaveable(st.baseJumpCm){mutableStateOf(st.baseJumpCm?.toString()?:"")};var date by rememberSaveable(st.startDate.toString()){mutableStateOf(st.startDate.toString())};var error by remember{mutableStateOf(false)}
 Panel{Heading("Progress");Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Stat("$done","sessions done",Modifier.weight(1f));Stat(gain?.let{String.format(java.util.Locale.US,"%+.1f",it)}?:"–","cm gained",Modifier.weight(1f));Stat(kg?.toString()?:"–","latest kg",Modifier.weight(1f))};Text("Checkpoints",style=MaterialTheme.typography.titleLarge);Plan.targets.forEach{(w,t)->Text("Week $w     ${t.first}     ${t.second}");HorizontalDivider()};Text("Your tests",style=MaterialTheme.typography.titleLarge);if(rows.isEmpty())Text("No tests yet.");rows.forEach{r->Text("W${r.week} ${Plan.days[r.day].take(3)}    ${r.jumpCm?.let{"$it cm"}?:"–"}    ${r.weightKg?.let{"$it kg"}?:"–"}");HorizontalDivider()};Text("Settings",style=MaterialTheme.typography.titleLarge);OutlinedTextField(date,{date=it;error=false},label={Text("Start date (YYYY-MM-DD)")},isError=error,singleLine=true,modifier=Modifier.fillMaxWidth());NumberField(base,{base=it},"Starting jump (cm)",Modifier.fillMaxWidth());Button(onClick={try{val m=Plan.monday(LocalDate.parse(date));date=m.toString();save(st.copy(startDate=m,baseJumpCm=base.toDoubleOrNull()))}catch(e:Exception){error=true}},modifier=Modifier.fillMaxWidth()){Text("Save settings")};Text("Saved on this device only.",style=MaterialTheme.typography.bodySmall)}
}
@Composable private fun Stat(v:String,label:String,modifier:Modifier){Column(modifier.background(MaterialTheme.colorScheme.background,RoundedCornerShape(12.dp)).padding(10.dp)){Text(v,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text(label,style=MaterialTheme.typography.bodySmall)}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun GuideSheet(n:String,initial:ExerciseGuide,close:()->Unit,save:suspend(ExerciseGuide)->Unit){
 val ctx=LocalContext.current;val scope=rememberCoroutineScope();var g by remember(n){mutableStateOf(initial)};var busy by remember{mutableStateOf(false)}
 fun persist(next:ExerciseGuide){val old=g;g=next;scope.launch{try{save(next);listOf(old.imagePath,old.videoPath).filterNotNull().filter{it!=next.imagePath&&it!=next.videoPath}.forEach{File(it).delete()}}catch(e:Exception){Toast.makeText(ctx,"Save failed",Toast.LENGTH_SHORT).show()}}}
 fun pick(uri:Uri?,video:Boolean){if(uri==null)return;scope.launch{busy=true;try{val path=withContext(Dispatchers.IO){val dir=File(ctx.filesDir,"media").apply{mkdirs()};val f=File(dir,UUID.randomUUID().toString()+if(video)".video" else ".image");try{ctx.contentResolver.openInputStream(uri)?.use{input->f.outputStream().use{input.copyTo(it)}}?:error("Unable to read file");f.absolutePath}catch(e:Exception){f.delete();throw e}};persist(if(video)g.copy(videoPath=path) else g.copy(imagePath=path))}catch(e:Exception){Toast.makeText(ctx,"Could not copy media",Toast.LENGTH_LONG).show()}finally{busy=false}}}
 val imagePicker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){pick(it,false)};val videoPicker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){pick(it,true)}
 ModalBottomSheet(onDismissRequest={if(!busy)close()}){Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){Heading(n);g.videoPath?.let{Video(it)};g.imagePath?.let{AsyncImage(model=File(it),contentDescription=n,modifier=Modifier.fillMaxWidth().heightIn(max=300.dp))};if(g.imagePath==null&&g.videoPath==null)Text("No photo or video yet");if(g.description.isNotBlank())Text(g.description);if(g.link.startsWith("https://",true))OutlinedButton(onClick={try{ctx.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(g.link)))}catch(e:Exception){Toast.makeText(ctx,"No browser available",Toast.LENGTH_SHORT).show()}}){Text("Open link ↗")};Text("Edit guide",style=MaterialTheme.typography.titleLarge);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(enabled=!busy,onClick={imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))}){Text("Add photo")};OutlinedButton(enabled=!busy,onClick={videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))}){Text("Add video")}};if(g.imagePath!=null)TextButton(enabled=!busy,onClick={persist(g.copy(imagePath=null))}){Text("Remove photo")};if(g.videoPath!=null)TextButton(enabled=!busy,onClick={persist(g.copy(videoPath=null))}){Text("Remove video")};if(busy)LinearProgressIndicator(Modifier.fillMaxWidth());OutlinedTextField(g.description,{g=g.copy(description=it)},label={Text("Description")},modifier=Modifier.fillMaxWidth().heightIn(min=100.dp));OutlinedTextField(g.link,{g=g.copy(link=it)},label={Text("HTTPS link")},isError=g.link.isNotBlank()&&!g.link.startsWith("https://",true),modifier=Modifier.fillMaxWidth());Button(enabled=!busy&&(g.link.isBlank()||g.link.startsWith("https://",true)),onClick={persist(g);Toast.makeText(ctx,"Guide saved",Toast.LENGTH_SHORT).show()},modifier=Modifier.fillMaxWidth()){Text("Save guide")};Spacer(Modifier.height(24.dp))}}
}
@Composable private fun Video(path:String){val ctx=LocalContext.current;val player=remember(path){ExoPlayer.Builder(ctx).build().apply{setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))));prepare()}};DisposableEffect(player){onDispose{player.release()}};AndroidView(factory={PlayerView(it).apply{this.player=player}},update={it.player=player},modifier=Modifier.fillMaxWidth().height(220.dp))}
