package ae.alsafi.home;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import android.provider.Settings;
import android.text.*;
import java.util.*;
import java.util.concurrent.*;

public class Home extends Activity {
String[] names={"التواصل","التدريب والكتب","الأعمال والعقارات","الطب والإسعاف","الذكاء والإبداع","المال والبنوك","الخدمات الحكومية","التسوق والطعام","السفر والتنقل","الصور والملفات","الترفيه","أدوات وأخرى","★ المفضلة","كل التطبيقات"};
SharedPreferences p; PackageManager pm;
ExecutorService worker=Executors.newSingleThreadExecutor();
int page,gen,photoGen; boolean active;
ArrayList<App> apps=new ArrayList<>(),shown=new ArrayList<>();
LinearLayout body,tabs; HorizontalScrollView bar; GridView grid; TextView title; EditText search; ImageView bg;
LinearLayout hero,dock;FrameLayout root,slot; TextClock time,date;
android.appwidget.AppWidgetHost host;
android.appwidget.AppWidgetManager wm;
int pending=-1;
void setupHero(){
hero=new LinearLayout(this);hero.setGravity(Gravity.CENTER);hero.setLayoutDirection(0);
LinearLayout stack=new LinearLayout(this);stack.setOrientation(1);stack.setGravity(Gravity.CENTER);
time=new TextClock(this);time.setTextSize(39);time.setTextColor(Color.WHITE);time.setGravity(Gravity.CENTER);
time.setTypeface(Typeface.create("sans-serif-light",0));
date=new TextClock(this);date.setTextSize(14);date.setTextColor(mint);date.setGravity(Gravity.CENTER);
date.setFormat12Hour("EEEE  •  d MMM");date.setFormat24Hour("EEEE  •  d MMM");
stack.addView(time,-1,-2);stack.addView(date,-1,-2);
hero.addView(stack,new LinearLayout.LayoutParams(0,-2,1));
hero.addView(new Face(),dp(100),dp(100));
hero.setOnClickListener(v->open(new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)));
date.setOnClickListener(v->open(new Intent(Intent.ACTION_VIEW,Uri.parse("content://com.android.calendar/time/"+System.currentTimeMillis()))));
hero.setOnLongClickListener(v->{clockOptions();return true;});
body.addView(hero,-1,dp(112));slot=new FrameLayout(this);body.addView(slot,-1,dp(110));
host=new android.appwidget.AppWidgetHost(this,2026);wm=android.appwidget.AppWidgetManager.getInstance(this);widget();
}
class Face extends View{
Paint pen=new Paint(1);
Face(){super(Home.this);}
void hand(Canvas c,float angle,float from,float to,float width,int color){
c.save();c.rotate(angle);pen.setColor(color);pen.setStrokeWidth(width);c.drawLine(0,-from,0,-to,pen);c.restore();}
protected void onDraw(Canvas c){
float r=getWidth()/2f;c.translate(r,r);c.scale(r/50,r/50);
pen.setStrokeCap(Paint.Cap.ROUND);pen.setColor(0x5507182b);c.drawCircle(0,0,47,pen);
for(int i=0;i<60;i++)hand(c,i*6,i%5==0?36:40,42,i%5==0?2:1,i%5==0?mint:0x77ffffff);
Calendar now=Calendar.getInstance();int m=now.get(12),s=now.get(13);
hand(c,now.get(10)*30+m/2f,0,21,4,Color.WHITE);hand(c,m*6+s/10f,0,31,3,Color.WHITE);
hand(c,s*6,-7,34,1.4f,mint);c.drawCircle(0,0,3,pen);
if(active&&isShown())postInvalidateDelayed(1000-System.currentTimeMillis()%1000);
}}
void clockOptions(){
new AlertDialog.Builder(this).setTitle("الساعة").setItems(new String[]{"رقمية وعقارب","رقمية بالثواني","عقارب فقط","إخفاء الساعة"},(d,i)->{p.edit().putInt("clock",i).apply();draw();}).show();}
void dashboard(boolean home){
int k=p.getInt("clock",0);
hero.setVisibility(home&&k!=3?0:8);hero.getChildAt(0).setVisibility(k==2?8:0);hero.getChildAt(1).setVisibility(k==1?8:0);
time.setFormat12Hour(k==1?"h:mm:ss a":"h:mm a");time.setFormat24Hour(k==1?"HH:mm:ss":"HH:mm");
hero.getChildAt(1).invalidate();
slot.setVisibility(home&&slot.getChildCount()>0?0:8);
dock.removeAllViews();
for(App a:apps)if(a.fav()&&!hidden(a)&&dock.getChildCount()<5){
ImageView v=new ImageView(this);try{v.setImageDrawable(pm.getActivityIcon(a.c));}catch(Exception e){continue;}
v.setContentDescription(a.name);v.setPadding(0,dp(6),0,dp(6));v.setOnClickListener(b->open(Intent.makeMainActivity(a.c)));v.setOnLongClickListener(b->{edit(a);return true;});dock.addView(v,new LinearLayout.LayoutParams(0,-1,1));}
dock.setVisibility(dock.getChildCount()>0&&search.length()==0?0:8);
}
boolean hidden(App a){return p.getBoolean("hidden"+a.id,false);}
void widget(){
slot.removeAllViews();int id=p.getInt("widget",-1);
if(id>=0)try{
android.appwidget.AppWidgetProviderInfo info=wm.getAppWidgetInfo(id);
if(info!=null){slot.addView(host.createView(this,id,info),-1,-1);TextView del=label("× إزالة",13,Color.WHITE);del.setBackground(box(0xee142539));del.setOnClickListener(v->removeWidget(null));slot.addView(del,new FrameLayout.LayoutParams(dp(78),dp(40),Gravity.TOP|Gravity.END));}
}catch(Exception ignored){}
}
void pickWidget(){
try{pending=host.allocateAppWidgetId();
startActivityForResult(new Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra("appWidgetId",pending),8);
}catch(Exception e){discard();note("منتقي الأدوات غير متاح على هذا الجهاز");}}
void discard(){if(pending>=0)host.deleteAppWidgetId(pending);pending=-1;p.edit().remove("pending").remove("targetDesk").apply();}
void widgetResult(int request,int result){
if(pending<0)return;
if(result!=RESULT_OK){discard();return;}
try{
android.appwidget.AppWidgetProviderInfo info=wm.getAppWidgetInfo(pending);
if(info==null){discard();return;}
if(request==8&&info.configure!=null){host.startAppWidgetConfigureActivityForResult(this,pending,0,9,null);return;}
if(p.contains("targetDesk")){desk=Math.min(count()-1,p.getInt("targetDesk",0));int id=pending;pending=-1;p.edit().remove("pending").remove("targetDesk").apply();add("#"+id);return;}
int old=p.getInt("widget",-1);p.edit().putInt("widget",pending).remove("pending").apply();pending=-1;
if(old>=0)host.deleteAppWidgetId(old);widget();go(0);
}catch(Exception e){discard();note("تعذر إضافة الأداة");}}
protected void onStart(){super.onStart();try{host.startListening();}catch(Exception ignored){}}
protected void onStop(){try{host.stopListening();}catch(Exception ignored){}super.onStop();}
void more(int i){
if(i==7)clockOptions();
if(i==8)new AlertDialog.Builder(this).setTitle("ألوان الواجهة").setItems(new String[]{"محيط","بنفسجي","غابة","ذهبي","أسود","خلفية الهاتف"},(d,j)->{p.edit().putInt("theme",j).putInt("wall",-1).putBoolean("rotate",false).apply();if(j!=5&&p.contains("uri")){release();p.edit().remove("uri").apply();}recreate();}).show();
if(i==9){p.edit().putBoolean("list",!p.getBoolean("list",false)).apply();draw();}
if(i==10)providers();
if(i==11){int old=p.getInt("widget",-1);if(old>=0)host.deleteAppWidgetId(old);p.edit().remove("widget").apply();widget();draw();}
if(i==12){
ArrayList<App> h=new ArrayList<>();for(App a:apps)if(hidden(a))h.add(a);
String[] labels=new String[h.size()];for(int j=0;j<h.size();j++)labels[j]=h.get(j).name;
new AlertDialog.Builder(this).setTitle("اضغط لإعادة الإظهار • "+h.size()).setItems(labels,(d,j)->{p.edit().remove("hidden"+h.get(j).id).apply();draw();}).show();}
if(i==13){p.edit().putBoolean("motion",!p.getBoolean("motion",true)).apply();note(p.getBoolean("motion",true)?"الحركة مفعلة":"الحركة متوقفة");}
if(i==14)new AlertDialog.Builder(this).setItems(new String[]{"خفيف","متوسط","داكن"},(d,j)->{p.edit().putInt("shade",j).apply();photo();}).show();
if(i==15)open(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://com.android.externalstorage.documents/root/primary"),"vnd.android.document/root"));
}

LinearLayout drawer,desktop,tiles;ScrollView canvas;TextView counter;int desk;
String key(){return "screen."+desk;}
int count(){return p.getInt("screens",1);}
ArrayList<String> items(){
ArrayList<String> a=new ArrayList<>();String s=p.getString(key(),"");if(!s.isEmpty())Collections.addAll(a,s.split("\\n"));return a;}
void save(ArrayList<String> a){p.edit().putString(key(),TextUtils.join("\n",a)).apply();showDesk(desk);}
void add(String item){ArrayList<String> a=items();if(!a.contains(item))a.add(item);save(a);}
void shortcutPicker(){
ArrayList<App> options=new ArrayList<>();for(App a:apps)if(!hidden(a))options.add(a);
if(options.isEmpty()){note("انتظر تحميل التطبيقات");return;}
String[] labels=new String[options.size()];boolean[] checked=new boolean[labels.length];ArrayList<String> list=items();
for(int i=0;i<labels.length;i++){labels[i]=options.get(i).name;checked[i]=list.contains(options.get(i).id);}
new AlertDialog.Builder(this).setTitle("اختصارات الصفحة").setMultiChoiceItems(labels,checked,(d,i,b)->checked[i]=b).setPositiveButton("حفظ",(d,j)->{
for(int i=0;i<labels.length;i++){String id=options.get(i).id;if(checked[i]&&!list.contains(id))list.add(id);if(!checked[i])list.remove(id);}save(list);}).setNegativeButton("إلغاء",null).show();}
void tools(){
new AlertDialog.Builder(this).setTitle("تخصيص الصفحة "+(desk+1)).setItems(new String[]{"اختيار اختصارات التطبيقات","إضافة ودجت • Widget","صفحة جديدة","ترتيب العناصر أو إزالتها","حذف هذه الصفحة","إعدادات AlSafi"},(d,i)->{
if(i==0)shortcutPicker();
if(i==1)providers();
if(i==2){int n=count();p.edit().putInt("screens",n+1).apply();showDesk(n);}
if(i==3){ArrayList<String> a=items();String[] labels=new String[a.size()];for(int j=0;j<a.size();j++)labels[j]=caption(a.get(j));if(a.isEmpty())note("الصفحة فارغة");else new AlertDialog.Builder(this).setItems(labels,(e,j)->change(a.get(j))).show();}
if(i==4){if(count()==1){note("هذه الصفحة الوحيدة");return;}new AlertDialog.Builder(this).setMessage("حذف الصفحة واختصاراتها وأدواتها فقط؟").setPositiveButton("حذف",(e,j)->{
for(String s:items())drop(s);int n=count();SharedPreferences.Editor edit=p.edit();for(int k=desk;k<n-1;k++)edit.putString("screen."+k,p.getString("screen."+(k+1),""));edit.remove("screen."+(n-1)).putInt("screens",n-1).apply();showDesk(Math.min(desk,n-2));}).setNegativeButton("إلغاء",null).show();}
if(i==5)settings();}).show();}
int wid(String s){return Integer.parseInt(s.substring(1));}
void drop(String s){if(s.startsWith("#")){try{host.deleteAppWidgetId(wid(s));}catch(Exception ignored){}p.edit().remove("height"+s).apply();}}
String caption(String s){try{if(s.startsWith("#"))return wm.getAppWidgetInfo(wid(s)).loadLabel(pm);return p.getString("rename"+s,pm.getActivityInfo(ComponentName.unflattenFromString(s),0).loadLabel(pm).toString());}catch(Exception e){return "غير متاح";}}
void change(String s){
ArrayList<String> a=items();int index=a.indexOf(s);if(index<0)return;
String[] actions={"تقديم","تأخير","إزالة من الصفحة","ارتفاع الودجت"};
new AlertDialog.Builder(this).setTitle(caption(s)).setItems(Arrays.copyOf(actions,s.startsWith("#")?4:3),(d,i)->{
if(i==3){new AlertDialog.Builder(this).setItems(new String[]{"صغير","متوسط","كبير","كامل"},(e,k)->{p.edit().putInt("height"+s,new int[]{90,160,240,340}[k]).apply();showDesk(desk);}).show();return;}
if(i==0&&index>0)Collections.swap(a,index,index-1);
if(i==1&&index<a.size()-1)Collections.swap(a,index,index+1);
if(i==2){if(s.startsWith("#")){removeWidget(s);return;}a.remove(s);drop(s);}save(a);}).show();}
String appTitle(String pkg){try{return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();}catch(Exception e){return pkg;}}
void gallery(ArrayList<android.appwidget.AppWidgetProviderInfo> all,String[] labels,java.util.function.IntConsumer choose){
Dialog dialog=new Dialog(this);dialog.requestWindowFeature(1);
LinearLayout base=new LinearLayout(this);base.setOrientation(1);base.setLayoutDirection(1);base.setBackgroundColor(0xff0c2032);base.setPadding(dp(12),dp(10),dp(12),dp(8));
TextView heading=label("معرض الودجت     •     إغلاق ×",18,mint);heading.setOnClickListener(v->dialog.dismiss());base.addView(heading,-1,dp(46));
EditText field=new EditText(this);field.setHint("بحث باسم التطبيق أو الودجت");field.setSingleLine();base.addView(field,-1,dp(54));
ListView list=new ListView(this);base.addView(list,new LinearLayout.LayoutParams(-1,0,1));
ArrayList<Integer> ids=new ArrayList<>();for(int i=0;i<labels.length;i++)ids.add(i);
BaseAdapter ad=new BaseAdapter(){
public int getCount(){return ids.size();}
public Object getItem(int i){return ids.get(i);}
public long getItemId(int i){return ids.get(i);}
public View getView(int i,View old,ViewGroup parent){
int idx=ids.get(i);android.appwidget.AppWidgetProviderInfo info=all.get(idx);
LinearLayout card=new LinearLayout(Home.this){public boolean onInterceptTouchEvent(MotionEvent ev){return true;}};
card.setOrientation(1);card.setBackground(box(0xff173749));card.setPadding(dp(10),dp(8),dp(10),dp(8));card.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
TextView name=label(labels[idx],15,Color.WHITE);card.addView(name,-1,-2);
FrameLayout area=new FrameLayout(Home.this);area.setImportantForAccessibility(4);card.addView(area,-1,dp(142));boolean preview=false;
RemoteViews rv=null;
if(android.os.Build.VERSION.SDK_INT>=35)try{rv=wm.getWidgetPreview(info.provider,info.getProfile(),1);}catch(Exception ignored){}
if(rv==null&&android.os.Build.VERSION.SDK_INT>=31&&info.previewLayout!=0)rv=new RemoteViews(info.provider.getPackageName(),info.previewLayout);
if(rv!=null)try{area.addView(rv.apply(Home.this,area),-1,-1);preview=true;}catch(Exception ignored){}
if(!preview){
ImageView image=new ImageView(Home.this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
Drawable icon=null;try{if(info.previewImage!=0)icon=info.loadPreviewImage(Home.this,0);}catch(Exception ignored){}
preview=icon!=null;
if(!preview)try{icon=info.loadIcon(Home.this,0);image.setPadding(0,dp(40),0,dp(40));}catch(Exception ignored){}
image.setImageDrawable(icon);area.addView(image,-1,-1);}
String size=android.os.Build.VERSION.SDK_INT>=31&&info.targetCellWidth>0?info.targetCellWidth+" × "+info.targetCellHeight:"";
card.addView(label((preview?size:"أيقونة فقط • لا تتوفر معاينة")+"    ＋ إضافة",14,mint),-1,dp(36));
card.setOnClickListener(v->{dialog.dismiss();choose.accept(idx);});return card;}};
list.setAdapter(ad);list.setDividerHeight(dp(10));
field.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable e){ids.clear();for(int i=0;i<labels.length;i++)if(labels[i].toLowerCase(Locale.ROOT).contains(e.toString().trim().toLowerCase(Locale.ROOT)))ids.add(i);ad.notifyDataSetChanged();list.setSelection(0);}});
dialog.setContentView(base);dialog.show();dialog.getWindow().setLayout((int)(root.getWidth()*.95),(int)(root.getHeight()*.9));}
void care(){
ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(m);
tile(String.format(Locale.US,"RAM   %.1f / %.1f GB متاحة",m.availMem/1073741824d,m.totalMem/1073741824d)+"\n"+(m.lowMemory?"النظام يرصد ضغطاً على الذاكرة":"لا يرصد النظام نقصاً في الذاكرة"),null);
tile("تنظيف الذاكرة  •  فتح العناية بالجهاز\nاختر الذاكرة ثم «تنظيف الآن»",()->{
Intent launch=pm.getLaunchIntentForPackage("com.samsung.android.lool");
if(launch!=null)try{startActivity(launch);return;}catch(Exception ignored){}
note("ابحث في الإعدادات عن العناية بالجهاز");open(new Intent(Settings.ACTION_SETTINGS));});}
String[][] links={
{"Safi ECG Lab","safi-ecg-training-lab"},{"Safi TCCC Academy","safi-tccc-academy"},{"Safi Academy • Assessment Hub","safi-assessment-hub"},{"Safi Launch","safi-launch"}};
void project(String slug){open(new Intent(Intent.ACTION_VIEW,Uri.parse("https://"+slug+".formalbasket64.chatgpt.site")));}
boolean motion(){return p.getBoolean("motion",true)&&android.animation.ValueAnimator.areAnimatorsEnabled();}
void appear(View v,int order){
if(!motion())return;
v.setTranslationY(dp(13));v.setAlpha(0);v.setScaleX(.91f);v.setScaleY(.91f);
v.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).setStartDelay(Math.min(order,8)*24).setDuration(225).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
LinearLayout iconLine;
void square(int index,int columns,String name,Drawable icon,int art,Runnable run){
if(index%columns==0){iconLine=new LinearLayout(this);iconLine.setWeightSum(columns);cards.addView(iconLine,-1,-2);}
LinearLayout cell=new LinearLayout(this);cell.setOrientation(1);cell.setGravity(Gravity.CENTER);
GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0x24ffffff,0x08ffffff});bg.setCornerRadius(dp(18));bg.setStroke(dp(1),0x20ffffff);
cell.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),bg,null));
View pic;
if(icon!=null){ImageView iv=new ImageView(this);iv.setImageDrawable(icon);pic=iv;}
else pic=new View(this){
protected void onDraw(Canvas c){
c.scale(getWidth()/64f,getHeight()/64f);Paint pen=new Paint(1);
int[] colors={0xfffc705e,0xff1bb19a,0xff9582ff,0xff398fe5};
pen.setColor(colors[art]);c.drawRoundRect(1,1,63,63,20,20,pen);
pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(3.5f);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);pen.setColor(Color.WHITE);
Path path=new Path();
if(art==0){path.moveTo(9,34);path.lineTo(21,34);path.lineTo(27,16);path.lineTo(35,48);path.lineTo(41,29);path.lineTo(45,34);path.lineTo(55,34);}
if(art==1){path.moveTo(32,11);path.lineTo(49,18);path.quadTo(51,43,32,53);path.quadTo(13,43,15,18);path.close();c.drawLine(25,30,39,30,pen);c.drawLine(32,23,32,37,pen);}
if(art==2){c.drawRoundRect(17,15,47,50,6,6,pen);c.drawLine(26,12,38,12,pen);path.moveTo(24,32);path.lineTo(30,38);path.lineTo(41,26);}
if(art==3){path.moveTo(14,43);path.lineTo(32,13);path.lineTo(50,43);path.lineTo(32,34);path.close();c.drawLine(32,42,32,51,pen);}
c.drawPath(path,pen);}};
cell.addView(pic,dp(45),dp(45));TextView title=label(name,12,Color.WHITE);title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);cell.addView(title,-1,dp(38));
cell.setOnClickListener(v->run.run());cell.setOnTouchListener((v,e)->{if(motion()){int a=e.getActionMasked();if(a==0||a==1||a==3){float scale=a==0?.91f:1;v.animate().setStartDelay(0).alpha(1).scaleX(scale).scaleY(scale).setDuration(100).start();}}return false;});
LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(102),1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));iconLine.addView(cell,lp);appear(cell,index);}
int filter=-1;
void overview(ArrayList<String> items){
int[] stats=new int[3],week=new int[7];Calendar cal=Calendar.getInstance();cal.set(Calendar.HOUR_OF_DAY,0);cal.set(Calendar.MINUTE,0);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);long[] days=new long[7];String[] labels=new String[7];
for(int i=6;i>=0;i--){days[i]=cal.getTimeInMillis();labels[i]=String.valueOf(cal.get(Calendar.DAY_OF_MONTH));cal.add(Calendar.DATE,-1);}
for(String id:items){long d=p.getLong("done"+id,0);stats[d==0?0:"مشروع".equals(p.getString("type"+id,""))?2:1]++;if(d>0)for(int j=6;j>=0;j--)if(d>=days[j]){week[j]++;break;}}
int percent=Rules.rate(items.size(),stats[0]);
View chart=new View(this){
long start=-1;
protected void onDraw(Canvas c){
long now=android.os.SystemClock.uptimeMillis();if(start<0)start=now;float f=motion()?Math.min(1,(now-start)/490f):1;
int w=getWidth();float r=Math.min(dp(42),w*.155f),cx=w-r-dp(15),cy=dp(65);
Paint pen=new Paint(1);pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(dp(7));pen.setStrokeCap(Paint.Cap.ROUND);pen.setColor(0x28ffffff);c.drawCircle(cx,cy,r,pen);pen.setColor(mint);c.drawArc(cx-r,cy-r,cx+r,cy+r,-90,percent*3.6f*f,false,pen);
pen.setStyle(Paint.Style.FILL);pen.setTextAlign(Paint.Align.CENTER);pen.setTextSize(dp(20));c.drawText(Math.round(percent*f)+"%",cx,cy+dp(7),pen);
float dx=(cx-r-dp(18))/7;int max=1;for(int n:week)max=Math.max(max,n);
pen.setTextSize(dp(12));pen.setColor(Color.WHITE);c.drawText("إنجازات آخر ٧ أيام",dx*3.5f+dp(6),dp(21),pen);
for(int i=0;i<7;i++){float xx=dp(6)+dx*(i+.5f),y=dp(94)-dp(47)*week[i]*f/max;pen.setColor(i==6?mint:0xff83adff);c.drawRoundRect(xx-dx*.24f,y,xx+dx*.24f,dp(97),dp(4),dp(4),pen);pen.setColor(Color.WHITE);c.drawText(labels[i],xx,dp(114),pen);if(week[i]>0)c.drawText(""+week[i],xx,y-dp(5),pen);}
if(f<1)postInvalidateOnAnimation();}};
chart.setContentDescription("إجمالي الإنجاز "+percent+"%، اليوم "+week[6]);chart.setBackground(box(0xff193951));cards.addView(chart,-1,dp(130));
LinearLayout line=new LinearLayout(this);cards.addView(line,-1,dp(70));String[] text={"متبقي","مهام منجزة","مشاريع منجزة"};
for(int i=0;i<3;i++){int j=i;TextView t=label(stats[i]+"\n"+text[i],13,filter==i?0xff071e2c:mint);if(filter==i)t.setBackground(box(mint));t.setOnClickListener(v->{filter=filter==j?-1:j;panel(3);});line.addView(t,new LinearLayout.LayoutParams(0,-1,1));}
if(items.isEmpty())tile("أضف أول مهمة لتبدأ متابعة تقدّمك",null);}

void training(){
tile("برامجي   •   فتح في المتصفح",null);
String[] captions={"ECG Lab","TCCC","Assessment","Launch"};
for(int i=0;i<4;i++){int k=i;square(i,4,captions[i],null,i,()->project(links[k][1]));}
tile("برامجي المثبتة والذكاء الاصطناعي",null);
Set<String> pins=p.getStringSet("trainpins",Collections.emptySet());int total=0;
for(App a:apps)if(!hidden(a)&&(pins.contains(a.id)||a.group()==4||a.auto==4||Rules.training(a.name+" "+a.c.getPackageName()))){
Drawable appIcon;try{appIcon=pm.getActivityIcon(a.c);}catch(Exception ex){appIcon=pm.getDefaultActivityIcon();}square(total++,3,a.name,appIcon,0,()->open(Intent.makeMainActivity(a.c)));}
if(total==0)tile("لم تظهر تطبيقات بعد • إعادة عرض القائمة",()->panel(2));
tile("＋ اختيار برامج إضافية من الهاتف",()->{
ArrayList<App> visible=new ArrayList<>();for(App a:apps)if(!hidden(a))visible.add(a);
String[] labels=new String[visible.size()];boolean[] marked=new boolean[labels.length];
for(int i=0;i<labels.length;i++){labels[i]=visible.get(i).name;marked[i]=pins.contains(visible.get(i).id);}
new AlertDialog.Builder(this).setTitle("اختصارات إضافية").setMultiChoiceItems(labels,marked,(d,i,b)->marked[i]=b).setPositiveButton("حفظ",(d,i)->{
Set<String> chosen=new HashSet<>();for(int k=0;k<marked.length;k++)if(marked[k])chosen.add(visible.get(k).id);
p.edit().putStringSet("trainpins",chosen).apply();panel(2);}).show();});
tile("كل تطبيقات التدريب والكتب",()->{closePanel();go(1);});
}
boolean registered,limited;
void emergency(Exception e){
limited=true;LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(Gravity.CENTER);box.setBackgroundColor(0xff0b2030);
box.addView(label("AlSafi  •  التدريب\nوضع مبسّط  •  "+e.getClass().getSimpleName(),17,Color.WHITE),-1,dp(110));
for(String[] pair:links){TextView t=label(pair[0],18,mint);t.setOnClickListener(v->project(pair[1]));box.addView(t,-1,dp(58));}
TextView b=label("اختيار الشاشة الرئيسية",17,Color.WHITE);b.setOnClickListener(v->open(new Intent(Settings.ACTION_HOME_SETTINGS)));box.addView(b,-1,dp(64));setContentView(box);}

void hub(){training();
tile("ربط AI والمشاركة والخطة السنوية",()->open(new Intent(this,Workspace.class)));
int todo=0,done=0;String first="";
for(String id:tasks())if(completed(id))done++;else{todo++;if(first.isEmpty())first=p.getString(id,"");}
tile("باقي "+todo+"   •   أنجزت "+done+"\n"+(first.isEmpty()?"خطط لمهمتك التالية":first),()->panel(3));
tile("وضع المدرّب   •   اختيار أدوات الجلسة",()->new AlertDialog.Builder(this).setItems(new String[]{"التدريب والكتب","الطب والإسعاف","مؤقت الحصة • 10 دقائق","مؤقت الحصة • 20 دقيقة","مؤقت الحصة • 45 دقيقة","تدوين ملاحظة تدريبية"},(d,i)->{
if(i<2){closePanel();go(i==0?1:3);}
else if(i<5){open(new Intent(android.provider.AlarmClock.ACTION_SET_TIMER).putExtra(android.provider.AlarmClock.EXTRA_LENGTH,new int[]{10,20,45}[i-2]*60).putExtra(android.provider.AlarmClock.EXTRA_MESSAGE,"AlSafi Training"));}
else input("ملاحظات التدريب",p.getString("trainingNote",""),s->{p.edit().putString("trainingNote",s).apply();panel(2);});}).show());
if(!p.getString("trainingNote","").isEmpty())tile(p.getString("trainingNote",""),null);
tile("＋ معرض الودجت",()->{closePanel();providers();});
care();news();}

void providers(){
try{
ArrayList<android.appwidget.AppWidgetProviderInfo> all=new ArrayList<>();
for(android.appwidget.AppWidgetProviderInfo info:wm.getInstalledProviders())if((info.widgetCategory&1)!=0)all.add(info);
Collections.sort(all,(a,b)->a.loadLabel(pm).compareToIgnoreCase(b.loadLabel(pm)));
if(all.isEmpty()){note("لا توجد أدوات متاحة");return;}
String[] labels=new String[all.size()];for(int i=0;i<labels.length;i++){android.appwidget.AppWidgetProviderInfo a=all.get(i);labels[i]=appTitle(a.provider.getPackageName())+" • "+a.loadLabel(pm);}
gallery(all,labels,i->{
try{android.appwidget.AppWidgetProviderInfo info=all.get(i);pending=host.allocateAppWidgetId();p.edit().putInt("pending",pending).putInt("targetDesk",desk).apply();
if(wm.bindAppWidgetIdIfAllowed(pending,info.provider))widgetResult(8,RESULT_OK);
else startActivityForResult(new Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_BIND).putExtra("appWidgetId",pending).putExtra("appWidgetProvider",info.provider),8);
}catch(Exception e){discard();note("تعذر ربط الأداة");}});
}catch(Exception e){note("تعذر عرض الأدوات");}}
void showDesk(int n){
desk=n;drawer.setVisibility(8);desktop.setVisibility(0);body.requestFocus();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(body.getWindowToken(),0);
counter.setText((desk+1)+" / "+count());tiles.removeAllViews();canvas.scrollTo(0,0);
LinearLayout row=null;int col=0,cols=p.getInt("cols",4);
for(String s:items()){
if(s.startsWith("#")){
row=null;int id=wid(s);
try{android.appwidget.AppWidgetProviderInfo info=wm.getAppWidgetInfo(id);if(info==null)continue;
android.appwidget.AppWidgetHostView w=host.createView(this,id,info);
int h=p.getInt("height"+s,Math.max(110,Math.min(340,(int)(info.minHeight/getResources().getDisplayMetrics().density)+16)));
int width=getResources().getConfiguration().screenWidthDp-24;
w.updateAppWidgetSize(null,width,h,width,h);tiles.addView(w,-1,dp(h));
LinearLayout editBar=new LinearLayout(this);editBar.setGravity(Gravity.END);TextView sizeButton=label("الحجم والترتيب",13,mint),del=label("×  إزالة",14,0xffffb6ad);del.setBackground(box(0x99142539));del.setOnClickListener(v->removeWidget(s));sizeButton.setOnClickListener(v->change(s));editBar.addView(sizeButton,dp(118),dp(44));editBar.addView(del,dp(90),dp(44));tiles.addView(editBar,-1,-2);
}catch(Exception e){note("تعذر عرض إحدى الأدوات");}continue;}
if(p.getBoolean("hidden"+s,false))continue;
ComponentName c=ComponentName.unflattenFromString(s);
try{Drawable icon=pm.getActivityIcon(c);
if(row==null||col==cols){row=new LinearLayout(this);row.setWeightSum(cols);tiles.addView(row,-1,-2);col=0;}
TextView t=label(p.getBoolean("hide",false)?"":caption(s),12,Color.WHITE);t.setContentDescription(caption(s));t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);
int size=dp(Math.min(p.getInt("size",48),(getResources().getConfiguration().screenWidthDp-30)/cols));icon.setBounds(0,0,size,size);t.setCompoundDrawables(null,icon,null,null);t.setCompoundDrawablePadding(dp(4));t.setOnClickListener(v->open(Intent.makeMainActivity(c)));t.setOnLongClickListener(v->{change(s);return true;});
row.addView(t,new LinearLayout.LayoutParams(0,size+dp(40),1));col++;
}catch(Exception ignored){}
}}
void setupDesk(){
drawer=new LinearLayout(this);drawer.setOrientation(1);
while(body.getChildCount()>0){View v=body.getChildAt(0);body.removeView(v);drawer.addView(v);}
body.addView(drawer,new LinearLayout.LayoutParams(-1,0,1));
desktop=new LinearLayout(this);desktop.setOrientation(1);body.addView(desktop,new LinearLayout.LayoutParams(-1,0,1));
TextView walls=label("◈  الخلفيات",14,mint);walls.setBackground(box(0x88102539));walls.setOnClickListener(v->studio());LinearLayout brandRow=new LinearLayout(this);ImageView brandLogo=new ImageView(this);brandLogo.setImageResource(getResources().getIdentifier("logo","drawable",getPackageName()));brandLogo.setContentDescription("AlSafi Smart Launcher — Mousa Safi");brandLogo.setOnClickListener(v->open(new Intent(this,Workspace.class)));brandRow.addView(brandLogo,dp(42),dp(42));brandRow.addView(walls,dp(118),dp(40));TextView plan=label("خطتي ومهامي",14,mint);plan.setOnClickListener(v->open(new Intent(this,Workspace.class)));brandRow.addView(plan,new LinearLayout.LayoutParams(0,dp(42),1));desktop.addView(brandRow,-1,dp(46));
canvas=new ScrollView(this);canvas.setFillViewport(true);tiles=new LinearLayout(this);tiles.setOrientation(1);canvas.addView(tiles,-1,-2);tiles.setOnLongClickListener(v->{tools();return true;});desktop.addView(canvas,new LinearLayout.LayoutParams(-1,0,1));
LinearLayout nav=new LinearLayout(this);desktop.addView(nav,-1,dp(46));
String[] actions={"›","＋","", "التطبيقات","‹","التدريب"};
for(int i=0;i<6;i++){int k=i;TextView b=label(actions[i],i==2||i==3||i==5?13:24,mint);if(i==2)counter=b;
b.setOnClickListener(v->{if(k==5)panel(2);else if(k==2)panel(1);else if(k==1)tools();else if(k==3)go(0);else showDesk(Rules.next(desk,k==0?-1:1,count()));});nav.addView(b,new LinearLayout.LayoutParams(0,-1,k==3||k==5?2f:1));}
LinearLayout strip=new LinearLayout(this);strip.setBackground(box(0xbb071725));body.addView(strip,-1,dp(74));
String[] labels={"الهاتف","الرسائل","الرئيسية","الكاميرا","المتصفح"};
Intent[] intents={new Intent(Intent.ACTION_DIAL,Uri.parse("tel:")),new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),null,new Intent("android.media.action.STILL_IMAGE_CAMERA"),new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER)};
String sms=null;try{sms=android.provider.Telephony.Sms.getDefaultSmsPackage(this);}catch(Exception ignored){}
if(sms!=null&&pm.getLaunchIntentForPackage(sms)!=null)intents[1]=pm.getLaunchIntentForPackage(sms);
else intents[1]=new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"));
int[] images={android.R.drawable.ic_menu_call,android.R.drawable.ic_dialog_email,android.R.drawable.ic_menu_view,android.R.drawable.ic_menu_camera,android.R.drawable.ic_menu_compass};
for(int i=0;i<5;i++){int k=i;TextView t=label(labels[i],11,Color.WHITE);Drawable icon=getDrawable(images[i]);
try{ComponentName c=intents[i]==null?getComponentName():intents[i].resolveActivity(pm);if(c!=null&&!c.getPackageName().equals("android"))icon=pm.getActivityIcon(c);}catch(Exception ignored){}
icon.setBounds(0,0,dp(38),dp(38));t.setCompoundDrawables(null,icon,null,null);t.setCompoundDrawablePadding(dp(3));
t.setOnClickListener(v->{if(k==2)showDesk(0);else open(intents[k]);});if(k==2)t.setOnLongClickListener(v->{panel(1);return true;});strip.addView(t,new LinearLayout.LayoutParams(0,-1,1));}
showDesk(0);}

int mint=0xff77efcf;
class App {
ComponentName c;String name,id;int auto;
App(ResolveInfo r){
c=new ComponentName(r.activityInfo.packageName,r.activityInfo.name);
id=c.flattenToString();name=r.loadLabel(pm).toString();
auto=Rules.group(name+" "+c.getPackageName(),r.activityInfo.applicationInfo.category);name=p.getString("rename"+id,name);
}
int group(){return p.getInt(id,auto);}
boolean fav(){return p.getBoolean("*"+id,false);}
}
int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
GradientDrawable box(int color){GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(18));return b;}
TextView label(String s,int size,int color){
TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);return v;}
void note(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
void open(Intent i){try{startActivity(i);}catch(Exception e){note("تعذر الفتح");refresh();}}
protected void onCreate(android.os.Bundle state){
super.onCreate(state);try{initialize();acceptShare(getIntent());}catch(Exception e){emergency(e);}}
void initialize(){p=getSharedPreferences("layout",0);pm=getPackageManager();
root=new FrameLayout(this);pending=p.getInt("pending",-1);
int theme=p.getInt("theme",0);mint=new int[]{0xff77efcf,0xffdabaff,0xffb4ed89,0xffffdc8b,0xffeeeeee,0xffa5edff}[theme];
int top=new int[]{0xff104153,0xff432961,0xff16463a,0xff593521,0xff000000,0xff102030}[theme];
root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,theme==4?0xff000000:0xff081423}));
bg=new ImageView(this);bg.setScaleType(ImageView.ScaleType.CENTER_CROP);root.addView(bg,-1,-1);scene=new Scene(false);root.addView(scene,-1,-1);
body=new LinearLayout(this);body.setOrientation(1);body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);body.setFocusableInTouchMode(true);
root.addView(body,-1,-1);setContentView(root);
body.setOnApplyWindowInsetsListener((v,w)->{
Insets i=w.getSystemWindowInsets();body.setPadding(i.left+dp(12),i.top+dp(10),i.right+dp(12),i.bottom+dp(8));return w;});
LinearLayout head=new LinearLayout(this);
title=label("",21,Color.WHITE);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setTypeface(Typeface.DEFAULT_BOLD);
head.addView(title,new LinearLayout.LayoutParams(0,-1,1));
ImageView brand=new ImageView(this);brand.setImageResource(getResources().getIdentifier("logo","drawable",getPackageName()));brand.setContentDescription("Mousa Safi — Smart Launcher");brand.setOnClickListener(v->open(new Intent(this,Workspace.class)));head.addView(brand,dp(42),dp(42));
TextView menu=label("AlSafi  ⚙",16,mint);menu.setOnClickListener(v->settings());head.addView(menu,dp(100),-1);
for(int delta:new int[]{-1,1}){TextView arrow=label(delta==1?"‹":"›",28,mint);arrow.setContentDescription(delta==1?"التالي":"السابق");arrow.setOnClickListener(v->go(Rules.next(page,delta,names.length)));head.addView(arrow,dp(40),-1);}
body.addView(head,-1,dp(48));setupHero();
search=new EditText(this);search.setHint("بحث في جميع التطبيقات");search.setTextSize(16);search.setSingleLine();search.setBackground(box(0x22ffffff));search.setPadding(dp(16),0,dp(16),0);
body.addView(search,-1,dp(48));
bar=new HorizontalScrollView(this);bar.setHorizontalScrollBarEnabled(false);tabs=new LinearLayout(this);bar.addView(tabs);body.addView(bar,-1,dp(66));
for(int i=0;i<names.length;i++){int n=i;TextView t=label(names[i],14,Color.WHITE);t.setPadding(dp(14),0,dp(14),0);t.setOnClickListener(v->go(n));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(42));lp.setMargins(4,dp(12),4,0);tabs.addView(t,lp);}
FrameLayout area=new FrameLayout(this);grid=new GridView(this);grid.setVerticalSpacing(dp(6));grid.setAdapter(adapter);area.addView(grid,-1,-1);
TextView empty=label("لا توجد تطبيقات هنا\nجرّب «كل التطبيقات» ثم اضغط مطولاً للنقل",16,Color.WHITE);area.addView(empty,-1,-1);grid.setEmptyView(empty);
body.addView(area,new LinearLayout.LayoutParams(-1,0,1));
dock=new LinearLayout(this);body.addView(dock,-1,dp(48));LinearLayout foot=new LinearLayout(this);
String[] shortcuts={"التواصل","★ المفضلة","الكل","الإعدادات"};
for(int i=0;i<4;i++){int n=i;TextView b=label(shortcuts[i],14,mint);b.setOnClickListener(v->{if(n==3)settings();else go(n==0?0:11+n);});foot.addView(b,new LinearLayout.LayoutParams(0,-1,1));}
foot.setBackground(box(0x88081b2b));body.addView(foot,-1,dp(50));
grid.setOnItemClickListener((a,v,i,l)->{App x=shown.get(i);open(Intent.makeMainActivity(x.c));});
grid.setOnItemLongClickListener((a,v,i,l)->{edit(shown.get(i));return true;});
search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence c,int a,int b,int d){}public void onTextChanged(CharSequence c,int a,int b,int d){}public void afterTextChanged(Editable s){draw();}});
IntentFilter f=new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
f.addAction(Intent.ACTION_PACKAGE_REPLACED);f.addAction(Intent.ACTION_PACKAGE_REMOVED);f.addAction(Intent.ACTION_PACKAGE_CHANGED);f.addDataScheme("package");
try{if(android.os.Build.VERSION.SDK_INT>=33)registerReceiver(changes,f,Context.RECEIVER_EXPORTED);else registerReceiver(changes,f);registered=true;}catch(Exception ignored){}
setupDesk();photo();draw();
}
BaseAdapter adapter=new BaseAdapter(){
public int getCount(){return shown.size();}
public Object getItem(int i){return shown.get(i);}
public long getItemId(int i){return i;}
public View getView(int i,View old,ViewGroup parent){
App a=shown.get(i);TextView t=old instanceof TextView?(TextView)old:label("",12,Color.WHITE);
t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);t.setText(p.getBoolean("hide",false)?"":a.name);t.setContentDescription(a.name);t.setCompoundDrawablePadding(dp(6));t.setPadding(0,dp(8),0,dp(6));t.setTextColor(a.fav()?mint:Color.WHITE);
int d=Math.min(dp(p.getInt("size",48)),Math.max(dp(24),grid.getWidth()/p.getInt("cols",4)-dp(4)));
Drawable icon;try{icon=pm.getActivityIcon(a.c);}catch(Exception e){icon=pm.getDefaultActivityIcon();}
icon.setBounds(0,0,d,d);if(p.getBoolean("list",false)){t.setText(a.name);t.setTextSize(16);t.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);t.setCompoundDrawablesRelative(icon,null,null,null);}else{t.setTextSize(12);t.setGravity(Gravity.CENTER);t.setCompoundDrawablesRelative(null,icon,null,null);}return t;}
};
BroadcastReceiver changes=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(Intent.ACTION_PACKAGE_REMOVED.equals(i.getAction())&&!i.getBooleanExtra(Intent.EXTRA_REPLACING,false)&&i.getData()!=null)prune(i.getData().getSchemeSpecificPart());refresh();if(desktop!=null&&desktop.isShown())showDesk(desk);}};
void prune(String pkg){SharedPreferences.Editor e=p.edit();for(int k=0;k<count();k++){String key="screen."+k;ArrayList<String> keep=new ArrayList<>();String raw=p.getString(key,"");for(String item:raw.split("\\n")){ComponentName c=ComponentName.unflattenFromString(item);if(c==null||!pkg.equals(c.getPackageName()))keep.add(item);}e.putString(key,TextUtils.join("\n",keep));}Set<String> pins=new HashSet<>(p.getStringSet("trainpins",Collections.emptySet()));pins.removeIf(item->{ComponentName c=ComponentName.unflattenFromString(item);return c!=null&&pkg.equals(c.getPackageName());});e.putStringSet("trainpins",pins).apply();}
void refresh(){
int token=++gen;
worker.execute(()->{
ArrayList<App> list=new ArrayList<>();
for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
if(!getPackageName().equals(r.activityInfo.packageName))try{list.add(new App(r));}catch(Exception ignored){}
}
Collections.sort(list,(a,b)->a.name.compareToIgnoreCase(b.name));
runOnUiThread(()->{if(token==gen&&!isDestroyed()){apps=list;draw();}});
});}
void draw(){
String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);shown.clear();
dashboard(page==0&&q.isEmpty()&&getResources().getConfiguration().screenHeightDp>=620);for(App a:apps)if(!hidden(a))if(q.isEmpty()?(page==13||(page==12?a.fav():a.group()==page)):(a.name+" "+a.c.getPackageName()).toLowerCase(Locale.ROOT).contains(q))shown.add(a);
title.setText((q.isEmpty()?names[page]:"نتائج البحث")+"  ·  "+shown.size());
grid.setNumColumns(p.getBoolean("list",false)?1:p.getInt("cols",4));adapter.notifyDataSetChanged();
for(int i=0;i<names.length;i++){TextView t=(TextView)tabs.getChildAt(i);boolean on=i==page&&q.isEmpty();t.setTextColor(on?0xff092533:Color.WHITE);t.setBackground(box(on?mint:0x18ffffff));}
bar.post(()->{View t=tabs.getChildAt(page);bar.scrollTo(t.getLeft()-(bar.getWidth()-t.getWidth())/2,0);});
}
void go(int n){desktop.setVisibility(8);drawer.setVisibility(0);if(n!=page&&p.getBoolean("motion",true)){grid.animate().cancel();grid.setTranslationX(dp(Rules.next(page,1,names.length)==n?-42:42));grid.setAlpha(.45f);grid.animate().translationX(0).alpha(1).setDuration(190).start();}page=n;search.setText("");body.requestFocus();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);grid.setSelection(0);}
void edit(App a){
new AlertDialog.Builder(this).setTitle(a.name).setItems(new String[]{"نقل إلى صفحة",a.fav()?"إزالة من المفضلة":"إضافة للمفضلة","استعادة التصنيف التلقائي","معلومات التطبيق","تعديل الاسم","إخفاء من الواجهة","إضافة إلى الصفحة الرئيسية الحالية"},(d,i)->{
if(i==0)new AlertDialog.Builder(this).setItems(Arrays.copyOf(names,12),(e,j)->{p.edit().putInt(a.id,j).apply();go(j);}).show();
if(i==1)p.edit().putBoolean("*"+a.id,!a.fav()).apply();
if(i==2)p.edit().remove(a.id).apply();
if(i==4){EditText field=new EditText(this);field.setSingleLine();field.setText(a.name);new AlertDialog.Builder(this).setView(field).setTitle("اسم محلي").setPositiveButton("حفظ",(e,j)->{String name=field.getText().toString().trim();if(!name.isEmpty())p.edit().putString("rename"+a.id,name).apply();refresh();}).setNeutralButton("الأصلي",(e,j)->{p.edit().remove("rename"+a.id).apply();refresh();}).show();}
if(i==6)add(a.id);if(i==5)p.edit().putBoolean("hidden"+a.id,true).apply();
if(i==3)open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.c.getPackageName())));
draw();}).show();}
void settings(){

new AlertDialog.Builder(this).setTitle("AlSafi Smart Launcher Pro").setItems(new String[]{"اختيار الشاشة الرئيسية","حجم الأيقونات","عدد الأعمدة","إظهار أو إخفاء الأسماء","استوديو الخلفيات والقفل","استعادة الخلفية الأصلية","إعدادات الهاتف","تصميم الساعة","ألوان الواجهة وخلفية الهاتف","التبديل بين قائمة وشبكة","إضافة ودجت للرئيسية","إزالة أداة التواصل القديمة","التطبيقات المخفية","تبديل حركة التنقل","تعتيم الخلفية","فتح الملفات"},(d,i)->{
if(i>=7){more(i);return;}
if(i==0)open(new Intent(Settings.ACTION_HOME_SETTINGS));
if(i==1||i==2){int[] values=i==1?new int[]{32,40,48,56,64}:new int[]{3,4,5,6};String[] labels=new String[values.length];for(int k=0;k<values.length;k++)labels[k]=""+values[k];
new AlertDialog.Builder(this).setItems(labels,(e,j)->{p.edit().putInt(i==1?"size":"cols",values[j]).apply();draw();}).show();}
if(i==3){p.edit().putBoolean("hide",!p.getBoolean("hide",false)).apply();draw();}
if(i==4)studio();
if(i==5)applyWall(-1,null,false);
if(i==6)open(new Intent(Settings.ACTION_SETTINGS));
}).show();}
void release(){try{getContentResolver().releasePersistableUriPermission(Uri.parse(p.getString("uri","")),1);}catch(Exception ignored){}}
protected void onActivityResult(int r,int result,Intent data){
super.onActivityResult(r,result,data);if(r==8||r==9){widgetResult(r,result);return;}
if(r==7&&result==RESULT_OK&&data!=null&&data.getData()!=null){
Uri u=data.getData();worker.execute(()->{try{Drawable photo=ImageDecoder.decodeDrawable(ImageDecoder.createSource(getContentResolver(),u),(decoder,info,src)->{decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int max=Math.max(info.getSize().getWidth(),info.getSize().getHeight());decoder.setTargetSampleSize(Math.max(1,(max+959)/960));});runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())previewWall(-2,u,photo);});}catch(Exception e){runOnUiThread(()->note("اختر صورة محلية أخرى"));}});}}
void removeWidget(String item){
new AlertDialog.Builder(this).setTitle("إزالة الودجت؟").setMessage("سيُزال من هذه الصفحة فقط ويظل التطبيق مثبتاً.").setPositiveButton("إزالة",(d,i)->{
if(item==null){more(11);return;}
ArrayList<String> list=items();if(list.remove(item)){save(list);drop(item);note("تمت الإزالة");}
}).setNegativeButton("إلغاء",null).show();}
String[] styles={"نبض الصحراء  •  AI","مدار التركواز  •  3D","شفق بنفسجي  •  حركة","كثبان ذهبية  •  حركة","مجرة هادئة  •  3D","موج أخضر  •  حركة","نجوم الغروب  •  3D"};
String[] moods={"خذ نفساً وابدأ بخطوة","ركّز على مهمة واحدة","خذ استراحة قصيرة","تذكّر إنجازاً من اليوم","وقت للهدوء","جدّد نشاطك","جهّز أول مهمة للغد"};
class Scene extends View{
int mode;Paint ink=new Paint(3);Path wave=new Path();Shader sky;boolean preview;
int[] colors={0,0xff47f4de,0xffb197ff,0xffffb252,0xff67adff,0xff6ceaaa,0xffff8492};
Scene(boolean small){super(Home.this);preview=small;}
void style(int i){mode=i;sky=null;invalidate();}
protected void onDraw(Canvas c){
if(mode<=0)return;
int w=getWidth(),h=getHeight(),color=colors[mode];if(w==0||h==0)return;
if(sky==null)sky=new RadialGradient(w*.44f,h*.64f,h*.65f,new int[]{(color&0xffffff)|0x40000000,0x00132138},null,Shader.TileMode.CLAMP);
c.drawColor(0xff030916);ink.setShader(sky);c.drawRect(0,0,w,h,ink);ink.setShader(null);
boolean play=active&&isShown()&&motion()&&!((android.os.PowerManager)getSystemService(POWER_SERVICE)).isPowerSaveMode();
double t=play?android.os.SystemClock.uptimeMillis()%120000*Math.PI/10000:1;
ink.setColor(color);
if(mode==1||mode==4||mode==6){
ink.setStyle(Paint.Style.FILL);
for(int i=0;i<420;i++){
double a=2.399963*i+t*(mode==4?1:0.5),b=(i+.5)/210-1,r=Math.sqrt(1-b*b),xx=Math.cos(a)*r,z=Math.sin(a)*r,yy=b;
if(mode!=1){xx*=1.8;yy*=.28;}
double tilt=.45+.16*Math.sin(t),depth=z*Math.cos(tilt)+yy*Math.sin(tilt),scale=w*.37/(1.5-depth*.55);
ink.setAlpha((int)(130+depth*100));c.drawCircle((float)(w*.5+(xx*.89-yy*.42)*scale),(float)(h*.58+(yy*Math.cos(tilt)-z*Math.sin(tilt)+xx*.38)*scale),Math.max(.8f,(float)(w*.002*(1.5+depth))),ink);}
}else{
ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(Math.max(1,w/850f));
for(int i=0;i<38;i++){wave.reset();ink.setAlpha(45+i*4);
for(int j=0;j<=76;j++){float u=j/76f;float y=(float)(h*(.5+i*.006+.105*Math.sin(u*5+t+i*.047)+.04*Math.cos(9*u-t)));if(j==0)wave.moveTo(0,y);else wave.lineTo(w*u,y);}c.drawPath(wave,ink);}}
ink.setAlpha(255);if(play)postInvalidateDelayed(50);}
}
Scene scene;int displayed=-1;Bitmap pulse;
int day(){Calendar now=Calendar.getInstance();return (int)java.time.LocalDate.now().toEpochDay();}
int choice(){return Rules.wall(day(),p.getInt("wallDay",day()),p.getInt("wall",-1),p.getBoolean("rotate",false));}
void suggestion(){
if(!active||isFinishing()||isDestroyed()||!p.getBoolean("askDaily",false)||p.getInt("asked",0)==day()||!desktop.isShown()||!hasWindowFocus())return;
p.edit().putInt("asked",day()).apply();
new AlertDialog.Builder(this).setTitle("خلفية اليوم").setMessage(moods[day()%7]).setPositiveButton("معاينة",(d,i)->previewWall(day()%7,null,null)).setNegativeButton("لاحقاً",null).show();}
void studio(){
int start=day()%7;
new AlertDialog.Builder(this).setTitle("استوديو الخلفيات").setItems(new String[]{"اقتراح اليوم  •  "+styles[start],"نبض الصحراء  •  مولّدة بالذكاء الاصطناعي","معرض الحركة و 3D","صورة شخصية أو GIF","تغيير يومي تلقائي  •  "+(p.getBoolean("rotate",false)?"مفعّل":"متوقف"),"تذكير يومي عند فتح الرئيسية  •  "+(p.getBoolean("askDaily",false)?"مفعّل":"متوقف"),"خلفية شاشة القفل","تعتيم خلفية اللانشر","استعادة الخلفية الأصلية"},(d,i)->{
if(i==0||i==1)previewWall(i==0?start:0,null,null);
if(i==2)new AlertDialog.Builder(this).setItems(styles,(e,k)->previewWall(k,null,null)).show();
if(i==3)pickPhoto();
if(i==4){if(p.getBoolean("rotate",false)){int keep=choice();p.edit().putInt("wall",keep).putBoolean("rotate",false).apply();note("ثبّتت الخلفية الحالية");}
else new AlertDialog.Builder(this).setMessage("تغيير خلفية اللانشر بين التصاميم السبعة عند أول عودة كل يوم؟ تبقى شاشة القفل كما هي.").setPositiveButton("تفعيل",(e,k)->applyWall(start,null,true)).setNegativeButton("إلغاء",null).show();}
if(i==5){boolean next=!p.getBoolean("askDaily",false);p.edit().putBoolean("askDaily",next).putInt("asked",day()).apply();note(next?"يبدأ التذكير غداً":"تم إيقاف التذكير");}
if(i==6)new AlertDialog.Builder(this).setTitle("شاشة القفل • لقطة ثابتة").setItems(new String[]{"خلفية اللانشر الحالية","إعدادات خلفيات الهاتف"},(e,k)->{if(k==0)lockScreen();else open(new Intent(Intent.ACTION_SET_WALLPAPER));}).show();
if(i==7)more(14);if(i==8)applyWall(-1,null,false);
}).show();}
void pickPhoto(){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true),7);}catch(Exception e){note("تعذر فتح الصور");}}
void applyWall(int style,Uri selected,boolean rotate){
String old=p.getString("uri",null);
if(selected!=null)try{getContentResolver().takePersistableUriPermission(selected,1);}catch(Exception e){note("اختر صورة محفوظة محلياً");return;}
if(old!=null&&!old.equals(String.valueOf(selected)))release();
p.edit().putString("uri",selected==null?null:selected.toString()).putInt("theme",0).putInt("wall",style).putInt("wallDay",day()).putBoolean("rotate",rotate).putInt("asked",day()).apply();recreate();}
void previewWall(int k,Uri uri,Drawable drawable){
FrameLayout sample=new FrameLayout(this);sample.setBackgroundColor(0xff03111b);
ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);
if(k>0){Scene v=new Scene(true);v.style(k);sample.addView(v,-1,-1);}
else{sample.addView(image,-1,-1);if(k==0)loadPulse(image);else{image.setImageDrawable(drawable);if(drawable instanceof Animatable)((Animatable)drawable).start();}}
TextView hint=label(k<0?"معاينة خاصة":moods[k],15,Color.WHITE);hint.setBackground(box(0x66132633));sample.addView(hint,new FrameLayout.LayoutParams(-1,dp(46),Gravity.BOTTOM));
LinearLayout box=new LinearLayout(this);box.setGravity(Gravity.CENTER);box.addView(sample,Math.min(dp(240),root.getWidth()/2),Math.min(dp(440),root.getHeight()/2));
AlertDialog dialog=new AlertDialog.Builder(this).setTitle(k<0?"صورتك":styles[k]).setView(box).setPositiveButton("اعتمدها",(d,i)->applyWall(k,uri,false)).setNegativeButton("إلغاء",null).setNeutralButton("جرّب غيرها",(d,i)->{if(k<0)pickPhoto();else previewWall((k+1)%7,null,null);}).create();
dialog.setOnDismissListener(d->{if(drawable instanceof Animatable)((Animatable)drawable).stop();});dialog.show();}
void loadPulse(ImageView image){
if(pulse!=null){image.setImageBitmap(pulse);return;}int token=photoGen;
worker.execute(()->{try(java.io.InputStream in=getAssets().open("pulse.webp")){Bitmap art=BitmapFactory.decodeStream(in);runOnUiThread(()->{if(!isDestroyed()&&(image!=bg||token==photoGen)){pulse=art;image.setImageBitmap(art);}});}catch(Exception ignored){}});}
void lockScreen(){
if(scene.mode<=0&&bg.getDrawable()==null){note("اعتمد صورة أو مشهداً أولاً");return;}
new AlertDialog.Builder(this).setTitle("تغيير خلفية القفل؟").setMessage("سيتم استبدال خلفية القفل الحالية بلقطة ثابتة من الخلفية فقط، دون الأيقونات.").setPositiveButton("تعيين للقفل",(dialog,i)->{
try{View source=scene.mode>0?scene:bg;int width=source.getWidth(),height=source.getHeight();float scale=Math.min(1,1920f/Math.max(width,height));Bitmap bitmap=Bitmap.createBitmap((int)(width*scale),(int)(height*scale),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bitmap);c.scale(scale,scale);source.draw(c);
worker.execute(()->{try{int id=WallpaperManager.getInstance(this).setBitmap(bitmap,null,false,WallpaperManager.FLAG_LOCK);runOnUiThread(()->note(id>0?"تم تعيين خلفية القفل":"تعذر التعيين"));}catch(Exception e){runOnUiThread(()->note("تعذّر التغيير • استخدم إعدادات الهاتف"));}finally{bitmap.recycle();}});}catch(Exception e){note("تعذّر أخذ لقطة • جرّب صورة ثابتة");}}).setNegativeButton("إلغاء",null).show();}
void animateBg(boolean run){Drawable d=bg.getDrawable();if(d instanceof Animatable){if(run)((Animatable)d).start();else ((Animatable)d).stop();}}
void photo(){
int token=++photoGen;animateBg(false);bg.setImageDrawable(null);body.setBackgroundColor(0);
displayed=choice();scene.style(displayed);int shade=new int[]{0x55001020,0x88001020,0xbb001020}[p.getInt("shade",1)];
String s=p.getString("uri",null);
if(p.getInt("theme",0)==5){getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));root.setBackgroundColor(0);body.setBackgroundColor(shade);return;}
if(displayed>=0){if(displayed==0)loadPulse(bg);body.setBackgroundColor(p.contains("shade")?shade:0x22001020);return;}if(s==null)return;
worker.execute(()->{try{
Drawable d=ImageDecoder.decodeDrawable(ImageDecoder.createSource(getContentResolver(),Uri.parse(s)),(decoder,info,src)->{
decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);int max=Math.max(info.getSize().getWidth(),info.getSize().getHeight());int limit=info.isAnimated()?960:1920;
decoder.setTargetSampleSize(Math.max(1,(max+limit-1)/limit));});
runOnUiThread(()->{if(token==photoGen&&!isDestroyed()){bg.setImageDrawable(d);body.setBackgroundColor(shade);animateBg(active);}});
}catch(Exception e){runOnUiThread(()->note("تعذر تحميل الصورة"));}});}
Dialog panel;LinearLayout cards;int feedToken;boolean top,bottom;
String[] titles={"أدوات سريعة","بطاقات اليوم","التدريب والذكاء الاصطناعي","المهام والمشاريع"};
void tile(String text, Runnable action){
TextView t=label(text,16,action==null?Color.WHITE:mint);t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);t.setPadding(dp(16),dp(13),dp(16),dp(13));t.setBackground(box(0xff173349));t.setMinHeight(dp(52));if(action!=null)t.setOnClickListener(v->action.run());
LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(8);cards.addView(t,lp);}
void closePanel(){if(panel!=null)panel.dismiss();feedToken++;}
void panel(int id){
closePanel();panel=new Dialog(this);panel.requestWindowFeature(Window.FEATURE_NO_TITLE);
LinearLayout outer=new LinearLayout(this);outer.setOrientation(1);outer.setLayoutDirection(1);GradientDrawable surface=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{id==3?0xff233156:0xff16414b,0xff081629,0xff0e2034});surface.setCornerRadius(dp(26));outer.setBackground(surface);outer.setPadding(dp(12),dp(10),dp(12),dp(8));
LinearLayout tabs2=new LinearLayout(this);
String[] labels={"أدوات","بطاقات","التدريب","مهام","×"};
for(int i=0;i<5;i++){int j=i;TextView b=label(labels[i],i==4?25:14,j==id?0xff071725:Color.WHITE);if(i==id)b.setBackground(box(mint));b.setOnClickListener(v->{if(j==4)closePanel();else panel(j);});tabs2.addView(b,new LinearLayout.LayoutParams(0,-1,1));}
outer.addView(tabs2,-1,dp(46));TextView h=label(titles[id],22,Color.WHITE);h.setTypeface(Typeface.DEFAULT_BOLD);outer.addView(h,-1,dp(58));
ScrollView sv=new ScrollView(this);cards=new LinearLayout(this);cards.setOrientation(1);sv.addView(cards,-1,-2);outer.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
panel.setContentView(outer);panel.getWindow().setBackgroundDrawable(new ColorDrawable(0));panel.show();panel.getWindow().setLayout((int)(root.getWidth()*.95),(int)(root.getHeight()*.83));
if(motion()){outer.setTranslationX(id==2?-dp(68):id==3?dp(68):0);outer.setTranslationY(id==0?-dp(45):id==1?dp(45):0);outer.setAlpha(.5f);outer.animate().alpha(1).translationX(0).translationY(0).setDuration(245).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();}
if(id==0)quick();if(id==1)today();if(id==2)hub();if(id==3)jobs();}
void quick(){care();
tile("فحص المكررات ومراجعة المساحة",()->open(new Intent(this,StorageReview.class)));
tile("الخطة السنوية والربط مع أدوات العمل",()->open(new Intent(this,Workspace.class)));
String[] labels={"الإنترنت و Wi-Fi","بلوتوث","الصوت","الشاشة والسطوع","البطارية","التخزين","التنزيلات","إعدادات الجهاز"};
String[] actions={Settings.Panel.ACTION_INTERNET_CONNECTIVITY,Settings.ACTION_BLUETOOTH_SETTINGS,Settings.ACTION_SOUND_SETTINGS,Settings.ACTION_DISPLAY_SETTINGS,Settings.ACTION_BATTERY_SAVER_SETTINGS,Settings.ACTION_INTERNAL_STORAGE_SETTINGS,android.app.DownloadManager.ACTION_VIEW_DOWNLOADS,Settings.ACTION_SETTINGS};
for(int i=0;i<labels.length;i++){int j=i;tile(labels[i],()->open(new Intent(actions[j])));}
tile("تخصيص الشاشة الرئيسية",()->{closePanel();tools();});
tile("إعدادات AlSafi",()->{closePanel();settings();});}
void input(String title,String initial,java.util.function.Consumer<String> save){
EditText field=new EditText(this);field.setText(initial);field.setMaxLines(6);field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(800)});
new AlertDialog.Builder(this).setTitle(title).setView(field).setPositiveButton("حفظ",(d,i)->save.accept(field.getText().toString().trim())).setNegativeButton("إلغاء",null).show();}
void today(){
tile("الخطة السنوية والمهام المرتبطة",()->open(new Intent(this,Workspace.class)));
int battery=((android.os.BatteryManager)getSystemService(BATTERY_SERVICE)).getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
tile(new java.text.SimpleDateFormat("EEEE، d MMMM",new Locale("ar")).format(new Date())+"   •   البطارية "+battery+"%\nفتح التقويم",()->open(new Intent(Intent.ACTION_VIEW,Uri.parse("content://com.android.calendar/time/"+System.currentTimeMillis()))));
ArrayList<String> list=tasks();int done=0;String first="";
for(String s:list)if(completed(s))done++;else if(first.isEmpty())first=p.getString(s,"");
tile("المتبقي "+(list.size()-done)+"   •   المنجز "+done+"\n"+(first.isEmpty()?"إضافة مهمة أو مشروع":first),()->panel(3));
tile("مفكرة سريعة  ✎\n"+p.getString("memo","اضغط للكتابة"),()->input("ملاحظة محلية",p.getString("memo",""),s->{p.edit().putString("memo",s).apply();panel(1);}));
long end=p.getLong("focus",0);
if(end>System.currentTimeMillis()){
Chronometer timer=new Chronometer(this);timer.setTextColor(mint);timer.setTextSize(28);timer.setGravity(Gravity.CENTER);timer.setCountDown(true);timer.setBase(android.os.SystemClock.elapsedRealtime()+end-System.currentTimeMillis());timer.setOnChronometerTickListener(t->{if(android.os.SystemClock.elapsedRealtime()>=t.getBase()){t.stop();t.setText("انتهت الجلسة");}});cards.addView(timer,-1,dp(62));timer.start();
tile("إنهاء التركيز",()->{p.edit().remove("focus").apply();panel(1);});
}else tile("بدء جلسة تركيز  •  25 دقيقة بلا تنبيه",()->{p.edit().putLong("focus",System.currentTimeMillis()+1500000).apply();panel(1);});
tile("المفضلة",()->{closePanel();go(12);});tile("التدريب والكتب",()->{closePanel();go(1);});tile("الطب والإسعاف",()->{closePanel();go(3);});}
ArrayList<String> tasks(){ArrayList<String> a=new ArrayList<>();String raw=p.getString("tasks","");if(!raw.isEmpty())Collections.addAll(a,raw.split(","));return a;}
boolean completed(String id){return p.getLong("done"+id,0)>0;}
void jobs(){
tile("الخطة السنوية • اجتماعات، مؤتمرات وإجازات",()->open(new Intent(this,Workspace.class)));
ArrayList<String> a=tasks();overview(a);
for(String type:new String[]{"مهمة","مشروع"})tile("＋ إضافة "+type,()->input(type,"",s->{if(s.isEmpty())return;filter=-1;String id=UUID.randomUUID().toString();a.add(0,id);p.edit().putString("tasks",TextUtils.join(",",a)).putString(id,s).putString("type"+id,type).apply();panel(3);}));
Collections.sort(a,(x,y)->Long.compare(p.getLong("done"+y,0),p.getLong("done"+x,0)));
for(int i=0;i<3;i++){
if(filter!=-1&&filter!=i)continue;tile(new String[]{"بانتظار التنفيذ","آخر الإنجازات","المشاريع المنجزة"}[i],null);
for(String id:a){
boolean done=completed(id);String type=p.getString("type"+id,"مهمة"),name=p.getString(id,"");
if((!done?0:type.equals("مشروع")?2:1)!=i)continue;
String stamp=done?"  •  "+new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date(p.getLong("done"+id,0))):"";
tile((done?"✓ ":"○ ")+type+stamp+"\n"+name,()->new AlertDialog.Builder(this).setTitle(name).setItems(new String[]{done?"إعادة فتح":"تم الإنجاز","تعديل","حذف"},(d,j)->{
if(j==0){filter=-1;if(!done){cards.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);note("تم الإنجاز ✓");}p.edit().putLong("done"+id,done?0:System.currentTimeMillis()).apply();panel(3);}
if(j==1)input("تعديل",name,s->{if(!s.isEmpty())p.edit().putString(id,s).apply();panel(3);});
if(j==2)new AlertDialog.Builder(this).setMessage("حذف هذا العنصر؟").setPositiveButton("حذف",(e,k)->{ArrayList<String> b=tasks();b.remove(id);p.edit().putString("tasks",TextUtils.join(",",b)).remove(id).remove("done"+id).remove("type"+id).apply();panel(3);}).setNegativeButton("إلغاء",null).show();}).show());}}}
void news(){
tile("أخبار Google • الإمارات\nعند التفعيل يتصل التطبيق بخدمة Google عند فتح هذه اللوحة فقط. لا يرسل مهامك أو ملفاتك.",null);
boolean enabled=p.getBoolean("feed",false);
tile(enabled?"إيقاف الأخبار ومسح العناوين":"تفعيل الأخبار وتحميل العناوين",()->{p.edit().putBoolean("feed",!enabled).remove("cache").apply();panel(2);});
if(!enabled)return;
int token=++feedToken;
int loading=cards.getChildCount();tile("جاري التحديث…",null);
new Thread(()->{
String result=null;
try{java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL("https://news.google.com/rss?hl=ar&gl=AE&ceid=AE:ar").openConnection();c.setConnectTimeout(6000);c.setReadTimeout(7000);c.setInstanceFollowRedirects(false);
try(java.io.InputStream in=c.getInputStream()){
org.xmlpull.v1.XmlPullParser xml=android.util.Xml.newPullParser();xml.setInput(in,"UTF-8");String title=null,link=null;boolean item=false;int n=0;StringBuilder buf=new StringBuilder();
for(int event=xml.next();event!=1&&n<12;event=xml.next()){
String tag=xml.getName();if(event==2){if("item".equals(tag)){item=true;title=link=null;}
else if(item&&"title".equals(tag))title=xml.nextText().replaceAll("[\\r\\n\\t]"," ");
else if(item&&"link".equals(tag))link=xml.nextText();}
if(event==3&&"item".equals(tag)){item=false;if(title!=null&&link!=null&&link.startsWith("https://news.google.com/")){buf.append(title).append("\t").append(link).append("\n");n++;}}}
if(n>0)result=buf.toString();}finally{c.disconnect();}}catch(Exception ignored){}
String data=result;
runOnUiThread(()->{if(token!=feedToken||isDestroyed()||!panel.isShowing())return;
if(data!=null)p.edit().putString("cache",data).putLong("when",System.currentTimeMillis()).apply();
cards.removeViewAt(loading);String cache=p.getString("cache","");
tile((data==null?"تعذر التحديث • ":"")+(cache.isEmpty()?"إعادة المحاولة":"آخر جلب "+new java.text.SimpleDateFormat("dd/MM HH:mm").format(new Date(p.getLong("when",0)))+" • تحديث"),()->panel(2));
for(String line:cache.split("\n")){String[] pair=line.split("\t");if(pair.length==2)tile(pair[0],()->open(new Intent(Intent.ACTION_VIEW,Uri.parse(pair[1]))));}
});}).start();}

float x,y;boolean swipe;
public boolean dispatchTouchEvent(MotionEvent e){if(limited)return super.dispatchTouchEvent(e);
if(e.getActionMasked()==0){x=e.getX();y=e.getY();top=!canvas.canScrollVertically(-1);bottom=!canvas.canScrollVertically(1);int[] loc=new int[2];grid.getLocationInWindow(loc);swipe=y>=loc[1]&&y<loc[1]+grid.getHeight();hero.getLocationInWindow(loc);if(hero.isShown()&&y>=loc[1]&&y<loc[1]+hero.getHeight())swipe=true;}
if(desktop.isShown()&&e.getActionMasked()==1){
int action=Rules.gesture(x,e.getX()-x,e.getY()-y,root.getWidth(),dp(60),top,bottom,e.getEventTime()-e.getDownTime());
if(action>=0){MotionEvent c=MotionEvent.obtain(e);c.setAction(3);super.dispatchTouchEvent(c);c.recycle();
if(action<4)panel(action);else showDesk(Rules.next(desk,action==4?1:-1,count()));return true;}
return super.dispatchTouchEvent(e);}
if(e.getActionMasked()==1&&swipe&&e.getEventTime()-e.getDownTime()<700&&Math.abs(e.getX()-x)>Math.max(dp(68),Math.abs(e.getY()-y)*1.6)){
MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(3);super.dispatchTouchEvent(cancel);cancel.recycle();if(desktop.isShown())showDesk(Rules.next(desk,e.getX()>x?1:-1,count()));else go(Rules.next(page,e.getX()>x?1:-1,names.length));return true;}
return super.dispatchTouchEvent(e);}
protected void onResume(){super.onResume();if(limited)return;active=true;if(displayed!=choice())photo();scene.invalidate();root.postDelayed(this::suggestion,1100);hero.getChildAt(1).invalidate();animateBg(true);refresh();}
protected void onPause(){active=false;if(!limited)animateBg(false);super.onPause();}
protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(limited)return;closePanel();showDesk(0);acceptShare(i);}
void acceptShare(Intent i){if(i==null||!Intent.ACTION_SEND.equals(i.getAction())||!"text/plain".equals(i.getType()))return;CharSequence text=i.getCharSequenceExtra(Intent.EXTRA_TEXT);i.setAction(Intent.ACTION_MAIN);if(text!=null&&!text.toString().trim().isEmpty()){String s=text.toString();open(new Intent(this,Workspace.class).putExtra("shared",s.substring(0,Math.min(800,s.length()))));}}
public void onBackPressed(){if(limited){finish();return;}showDesk(drawer.isShown()?desk:0);}
protected void onDestroy(){closePanel();if(registered)unregisterReceiver(changes);worker.shutdownNow();super.onDestroy();}
}
