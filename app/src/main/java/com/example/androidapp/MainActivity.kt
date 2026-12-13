package com.example.androidapp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val bg=Color(0xFF090D0C); private val panel=Color(0xFF141B18); private val panel2=Color(0xFF1B2420)
private val green=Color(0xFF38D996); private val mint=Color(0xFF8BF0C2); private val gold=Color(0xFFE9BD69)
private val muted=Color(0xFF8A9891); private val red=Color(0xFFFF7777); private val white=Color(0xFFF2F7F4)
data class Entry(val id:String=UUID.randomUUID().toString(),val title:String,val amount:Double,val category:String,val income:Boolean,val time:Long=System.currentTimeMillis())

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val prefs=getSharedPreferences("fintrack",MODE_PRIVATE); val data=mutableStateListOf<Entry>()
  try{val a=JSONArray(prefs.getString("entries","[]")); for(i in 0 until a.length()){val o=a.getJSONObject(i);data.add(Entry(o.optString("id"),o.optString("title"),o.optDouble("amount"),o.optString("category"),o.optBoolean("income"),o.optLong("time")))}}catch(_:Exception){}
  setContent{MaterialTheme(colorScheme=darkColorScheme(primary=green,onPrimary=bg,secondary=gold,background=bg,surface=panel,onSurface=white,surfaceVariant=panel2)){
   FinTrack(data){list->val a=JSONArray();list.forEach{e->a.put(JSONObject().apply{put("id",e.id);put("title",e.title);put("amount",e.amount);put("category",e.category);put("income",e.income);put("time",e.time)})};prefs.edit().putString("entries",a.toString()).apply()}
  }}
 }
}
@Composable private fun FinTrack(data:SnapshotStateList<Entry>,save:(List<Entry>)->Unit){
 var tab by remember{mutableIntStateOf(0)};var adding by remember{mutableStateOf(false)}
 Scaffold(containerColor=bg,bottomBar={NavigationBar(containerColor=panel){listOf("Обзор","Операции","Бюджет","Ещё").forEachIndexed{i,s->val icons=listOf(Icons.Default.Home,Icons.Default.ReceiptLong,Icons.Default.PieChart,Icons.Default.Settings);NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Icon(icons[i],s)},label={Text(s,fontSize=10.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=green,selectedTextColor=green,indicatorColor=Color(0xFF244638),unselectedIconColor=muted,unselectedTextColor=muted))}}},floatingActionButton={if(tab!=3)FloatingActionButton(onClick={adding=true},containerColor=green,contentColor=bg){Icon(Icons.Default.Add,"Добавить")}}){p->Box(Modifier.fillMaxSize().padding(p)){when(tab){0->Home(data){tab=1};1->History(data){e->data.remove(e);save(data.toList())};2->Budget(data);else->More(data.size){data.clear();save(emptyList())}}}}
 if(adding)NewEntry({adding=false}){data.add(0,it);save(data.toList());adding=false}
}
@Composable private fun Home(data:List<Entry>,all:()->Unit){
 val inc=data.filter{it.income}.sumOf{it.amount};val out=data.filter{!it.income}.sumOf{it.amount};val recent=data.sortedByDescending{it.time}.take(4)
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  item{Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("FINTRACK",color=green,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp);Text("Ваши финансы",color=white,fontSize=27.sp,fontWeight=FontWeight.Bold)};Icon(Icons.Default.AccountBalanceWallet,null,tint=green,modifier=Modifier.size(30.dp))}}
  item{Card(shape=RoundedCornerShape(26.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFF18372B)),modifier=Modifier.fillMaxWidth()){Column(Modifier.padding(22.dp)){Text("ОБЩИЙ БАЛАНС",color=mint,fontSize=11.sp,letterSpacing=1.5.sp);Spacer(Modifier.height(8.dp));Text(money(inc-out),color=white,fontSize=34.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.height(18.dp));Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Pill("Доходы",inc,true,Modifier.weight(1f));Pill("Расходы",out,false,Modifier.weight(1f))}}}}
  item{Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){Stat("Доходы",inc,green,Modifier.weight(1f));Stat("Расходы",out,red,Modifier.weight(1f))}}
  item{Heading("Структура расходов");if(out>0)Breakdown(data.filter{!it.income})else Empty("Пока нет расходов","Добавьте операцию, чтобы увидеть аналитику.")}
  item{Heading("Последние операции","Все",all)}
  if(recent.isEmpty())item{Empty("Здесь пока пусто","Нажмите +, чтобы добавить доход или расход.")}
  items(recent,key={it.id}){EntryRow(it)}
 }
}
@Composable private fun Pill(label:String,value:Double,positive:Boolean,modifier:Modifier){Column(modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF244638)).padding(12.dp)){Text(label,color=mint,fontSize=11.sp);Text(money(value),color=white,fontSize=16.sp,fontWeight=FontWeight.Bold)}}
@Composable private fun Stat(label:String,value:Double,tint:Color,modifier:Modifier){Card(modifier,shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.padding(15.dp)){Text(label,color=muted,fontSize=12.sp);Text(money(value),color=tint,fontSize=17.sp,fontWeight=FontWeight.Bold,maxLines=1)}}}
@Composable private fun Heading(title:String,action:String?=null,click:(()->Unit)?=null){Row(verticalAlignment=Alignment.CenterVertically){Text(title,color=white,fontSize=18.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));if(action!=null)Text(action,color=green,modifier=Modifier.clickable{click?.invoke()})}}
@Composable private fun Breakdown(list:List<Entry>){
 val total=list.sumOf{it.amount};val groups=list.groupBy{it.category}.mapValues{it.value.sumOf{e->e.amount}}.toList().sortedByDescending{it.second};val colors=listOf(green,gold,Color(0xFF73A7FF),Color(0xFFBA8CFF),Color(0xFFFF8F70))
 Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(panel).padding(16.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){Canvas(Modifier.size(88.dp)){var start=-90f;groups.take(5).forEachIndexed{i,e->val sweep=(e.second/total*360).toFloat();drawArc(colors[i%colors.size],start,sweep,false,style=Stroke(14.dp.toPx(),cap=StrokeCap.Butt));start+=sweep}};Spacer(Modifier.width(16.dp));Column{Text("Всего расходов",color=muted,fontSize=11.sp);Text(money(total),color=white,fontSize=20.sp,fontWeight=FontWeight.Bold);Text(list.size.toString()+" операций",color=muted,fontSize=11.sp)}}
  groups.take(5).forEachIndexed{i,e->Row(Modifier.padding(top=10.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(8.dp).clip(CircleShape).background(colors[i%colors.size]));Spacer(Modifier.width(8.dp));Text(e.first,color=white,modifier=Modifier.weight(1f),fontSize=12.sp);Text((e.second/total*100).toInt().toString()+"%",color=muted,fontSize=12.sp);Spacer(Modifier.width(8.dp));Text(money(e.second),color=white,fontSize=12.sp)}}
 }
}
@Composable private fun History(data:List<Entry>,remove:(Entry)->Unit){
 var filter by remember{mutableIntStateOf(0)};val shown=data.sortedByDescending{it.time}.filter{filter==0||(filter==1&&it.income)||(filter==2&&!it.income)}
 Column(Modifier.fillMaxSize().padding(horizontal=20.dp)){Spacer(Modifier.height(22.dp));Text("Операции",color=white,fontSize=28.sp,fontWeight=FontWeight.Bold);Text("Вся история ваших денег",color=muted);Spacer(Modifier.height(14.dp))
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Все","Доходы","Расходы").forEachIndexed{i,s->FilterChip(selected=filter==i,onClick={filter=i},label={Text(s)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Color(0xFF244638),selectedLabelColor=green))}}
 if(shown.isEmpty())Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Empty("Нет операций","Добавьте первую запись с помощью +.")}
 else LazyColumn(contentPadding=PaddingValues(bottom=80.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(shown,key={it.id}){e->Row(verticalAlignment=Alignment.CenterVertically){Box(Modifier.weight(1f)){EntryRow(e)};IconButton(onClick={remove(e)}){Icon(Icons.Default.DeleteOutline,"Удалить",tint=muted)}}}}
 }
}
@Composable private fun EntryRow(e:Entry){
 val tint=if(e.income)green else red;val date=SimpleDateFormat("dd MMM · HH:mm",Locale("ru")).format(Date(e.time))
 Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(panel).padding(13.dp),verticalAlignment=Alignment.CenterVertically){
  Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(panel2),contentAlignment=Alignment.Center){Icon(iconFor(e.category),null,tint=tint)}
  Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(e.title,color=white,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(e.category+" · "+date,color=muted,fontSize=10.sp)}
  Text((if(e.income)"+" else "−")+money(e.amount),color=tint,fontWeight=FontWeight.Bold,fontSize=13.sp)
 }
}
@Composable private fun Budget(data:List<Entry>){
 val list=data.filter{!it.income};val total=list.sumOf{it.amount};val groups=list.groupBy{it.category}.mapValues{it.value.sumOf{e->e.amount}}.toList().sortedByDescending{it.second}
 Column(Modifier.fillMaxSize().padding(20.dp)){Spacer(Modifier.height(8.dp));Text("Бюджет",color=white,fontSize=28.sp,fontWeight=FontWeight.Bold);Text("Аналитика расходов по категориям",color=muted);Spacer(Modifier.height(20.dp))
 Card(shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=panel)){Column(Modifier.padding(18.dp)){Text("Все расходы",color=muted);Text(money(total),color=white,fontSize=30.sp,fontWeight=FontWeight.Bold);Text(groups.size.toString()+" категорий · "+list.size+" операций",color=green)}}
 Spacer(Modifier.height(20.dp));Heading("Категории")
 if(groups.isEmpty())Empty("Нет статистики","Добавьте расходы, и здесь появится аналитика.")
 else LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)){items(groups){e->Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(panel).padding(15.dp)){Row{Text(e.first,color=white,modifier=Modifier.weight(1f));Text(money(e.second),color=white,fontWeight=FontWeight.Bold)};Spacer(Modifier.height(9.dp));LinearProgressIndicator(progress={if(total>0)(e.second/total).toFloat() else 0f},modifier=Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),color=green,trackColor=panel2);Text((e.second/total*100).toInt().toString()+"% расходов",color=muted,fontSize=11.sp)}}}
 }
}
@Composable private fun More(count:Int,clear:()->Unit){
 var confirm by remember{mutableStateOf(false)}
 Column(Modifier.fillMaxSize().padding(20.dp)){Spacer(Modifier.height(8.dp));Text("Настройки",color=white,fontSize=28.sp,fontWeight=FontWeight.Bold);Text("Управление приложением",color=muted);Spacer(Modifier.height(22.dp))
 Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(18.dp)){Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Security,null,tint=green);Spacer(Modifier.width(12.dp));Column{Text("Данные на устройстве",color=white,fontWeight=FontWeight.SemiBold);Text("Операции хранятся локально и не отправляются на сервер.",color=muted,fontSize=11.sp)}}}
 Spacer(Modifier.height(10.dp));Card(colors=CardDefaults.cardColors(containerColor=panel),shape=RoundedCornerShape(18.dp)){Row(Modifier.padding(16.dp)){Icon(Icons.Default.ReceiptLong,null,tint=gold);Spacer(Modifier.width(12.dp));Column{Text("Всего записей: "+count,color=white,fontWeight=FontWeight.SemiBold);Text("FinTrack · версия 1.0",color=muted,fontSize=11.sp)}}}
 Spacer(Modifier.height(16.dp));OutlinedButton(onClick={confirm=true},modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.outlinedButtonColors(contentColor=red)){Icon(Icons.Default.DeleteForever,null);Spacer(Modifier.width(8.dp));Text("Удалить все данные")}
 Spacer(Modifier.weight(1f));Text("FINTRACK",color=green,fontWeight=FontWeight.Bold,letterSpacing=3.sp,modifier=Modifier.align(Alignment.CenterHorizontally));Text("Финансы под контролем.",color=muted,fontSize=11.sp,modifier=Modifier.align(Alignment.CenterHorizontally))}
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Удалить все данные?")},text={Text("Все операции будут безвозвратно удалены.")},confirmButton={TextButton(onClick={clear();confirm=false}){Text("Удалить",color=red)}},dismissButton={TextButton(onClick={confirm=false}){Text("Отмена")}},containerColor=panel)
}
@Composable private fun NewEntry(close:()->Unit,save:(Entry)->Unit){
 var title by remember{mutableStateOf("")};var amount by remember{mutableStateOf("")};var category by remember{mutableStateOf("Продукты")};var income by remember{mutableStateOf(false)};var menu by remember{mutableStateOf(false)}
 val categories=if(income)listOf("Зарплата","Подработка","Подарок","Инвестиции","Другое")else listOf("Продукты","Транспорт","Дом","Покупки","Здоровье","Развлечения","Связь","Другое")
 AlertDialog(onDismissRequest=close,containerColor=panel,title={Text("Новая операция",color=white,fontWeight=FontWeight.Bold)},text={
  Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
   Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(panel2).padding(4.dp)){listOf("Расход","Доход").forEachIndexed{i,s->Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if(income==(i==1))Color(0xFF244638) else Color.Transparent).clickable{income=i==1;category=if(income)"Зарплата" else "Продукты"}.padding(10.dp),contentAlignment=Alignment.Center){Text(s,color=if(income==(i==1))green else muted)}}}
   OutlinedTextField(title,{title=it},label={Text("Название")},singleLine=true)
   OutlinedTextField(amount,{amount=it.replace(',','.').filter{c->c.isDigit()||c=='.'}},label={Text("Сумма (€)")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
   Box{OutlinedButton(onClick={menu=true},modifier=Modifier.fillMaxWidth()){Text("Категория: "+category,modifier=Modifier.weight(1f),color=white);Icon(Icons.Default.ExpandMore,null,tint=green)};DropdownMenu(expanded=menu,onDismissRequest={menu=false}){categories.forEach{c->DropdownMenuItem(text={Text(c)},onClick={category=c;menu=false})}}}
  }
 },confirmButton={Button(onClick={save(Entry(title=title.trim(),amount=amount.toDouble(),category=category,income=income))},enabled=title.isNotBlank()&&(amount.toDoubleOrNull()?:0.0)>0,colors=ButtonDefaults.buttonColors(containerColor=green,contentColor=bg)){Text("Сохранить")}},dismissButton={TextButton(onClick=close){Text("Отмена",color=muted)}})
}
@Composable private fun Empty(title:String,subtitle:String){Column(Modifier.fillMaxWidth().padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.Insights,null,tint=green,modifier=Modifier.size(30.dp));Spacer(Modifier.height(8.dp));Text(title,color=white,fontWeight=FontWeight.SemiBold);Text(subtitle,color=muted,fontSize=11.sp)}}
private fun money(v:Double)=String.format(Locale.GERMANY,"%,.2f €",v)
private fun iconFor(c:String)=when(c){"Продукты"->Icons.Default.ShoppingBasket;"Транспорт"->Icons.Default.DirectionsCar;"Дом"->Icons.Default.Home;"Покупки"->Icons.Default.ShoppingBag;"Здоровье"->Icons.Default.Favorite;"Развлечения"->Icons.Default.Movie;"Зарплата"->Icons.Default.Work;"Инвестиции"->Icons.Default.TrendingUp;else->Icons.Default.Payments}
