package iq.dhergam.saff;
import android.app.*;
import org.json.JSONArray;
import android.os.*;
import android.content.*;
import android.net.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import android.graphics.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Browse extends Activity {
 final ArrayList<Tab> tabs=new ArrayList<>();
 Tab current,waitingTab; FrameLayout frame; TextView address,count,tally; ProgressBar progress;
 private Notebook book;
 SharedPreferences prefs; volatile Gate gate; String js,watch,picker,popup; boolean en;
 View full; WebChromeClient.CustomViewCallback hide;
 final int bg=0xff09141e,card=0xff142738,mint=0xff66efd1;
 int dp(int d){return Math.round(getResources().getDisplayMetrics().density*d);}
 String t(String ar,String english){return en?english:ar;}
 void note(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 android.graphics.drawable.GradientDrawable pill(int color){
  android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
  g.setColor(color);g.setCornerRadius(dp(18));return g;
 }
 TextView text(String s,int size,int color){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setGravity(Gravity.CENTER);return v;
 }
 TextView button(LinearLayout bar,String title,String desc,Runnable action){
  TextView v=text(title,21,mint);v.setContentDescription(desc);v.setOnClickListener(x->action.run());
  bar.addView(v,new LinearLayout.LayoutParams(0,dp(52),1));return v;
 }
 LinearLayout row(LinearLayout parent){
  LinearLayout bar=new LinearLayout(this);bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
  bar.setGravity(Gravity.CENTER_VERTICAL);parent.addView(bar,-1,dp(52));return bar;
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  // Context is attached now. Never read SharedPreferences in the Activity constructor.
  book=new Notebook(this);
  prefs=Store.prefs(this);
  en=prefs.getBoolean("en",false);gate=new Gate(this,Gate.user(this));
  popup=Store.asset(this,"popup.js");js=Store.asset(this,"filter.js");watch=Store.asset(this,"watch.js");picker=Store.asset(this,"picker.js");
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(bg);
  progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);root.addView(progress,-1,dp(3));
  frame=new FrameLayout(this);root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout line=row(root);
  tally=button(line,"0",t("الحماية","Protection"),this::protection);tally.setTextSize(15);
  address=text("",15,Color.WHITE);address.setBackground(pill(card));address.setSingleLine(true);
  address.setEllipsize(android.text.TextUtils.TruncateAt.START);address.setTextDirection(View.TEXT_DIRECTION_LTR);
  address.setPadding(dp(12),0,dp(12),0);address.setOnClickListener(v->edit());
  line.addView(address,new LinearLayout.LayoutParams(0,dp(44),4));
  button(line,"↻",t("تحديث","Refresh"),()->{if(current.web!=null)current.web.reload();});
  LinearLayout nav=row(root);
  button(nav,"‹",t("رجوع","Back"),this::onBackPressed);
  button(nav,"›",t("تقديم","Forward"),()->{if(current.web!=null&&current.web.canGoForward())current.web.goForward();});
  button(nav,"◈",t("عدسة التغييرات","Change lens"),book::capture);
  button(nav,"＋",t("تبويب جديد","New tab"),()->open(null));
  count=button(nav,"1",t("التبويبات","Tabs"),this::switcher);count.setTextSize(16);
  button(nav,"⋮",t("القائمة","Menu"),this::menu);
  if(Build.VERSION.SDK_INT>=30){
   getWindow().setDecorFitsSystemWindows(false);
   root.setOnApplyWindowInsetsListener((view,w)->{
    android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
    view.setPadding(i.left,i.top,i.right,i.bottom);return WindowInsets.CONSUMED;
   });
  }
  setContentView(root);
  new Thread(()->Store.init(getApplicationContext())).start();
  open(external(getIntent()));if(getIntent().getBooleanExtra("shelf",false))book.shelf();else if(getIntent().getBooleanExtra("demo",false))demo();
 }
 String external(Intent i){return Address.resolve(i.getStringExtra("url"),false);}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);String u=external(i);if(u!=null)open(u);}
 void open(String u){
  if(u!=null&&Popup.denied(Uri.parse(u).getHost())){
   if(current!=null){current.blocked(Uri.parse(u).getHost(),"popup");return;}
   u=null;
  }
  if(tabs.size()>=8){note(t("أغلق تبويباً أولاً، الحد ٨","Close a tab first. Limit 8"));return;}
  Tab tab=new Tab();tabs.add(tab);select(tab);if(u!=null)tab.load(u);
 }
 void cancelWaiting(){
  if(waitingTab!=null)waitingTab.drop();
 }
 void select(Tab tab){
  if(tab!=current)cancelWaiting();
  leaveFull();
  if(current!=null&&current.web!=null){current.web.onPause();current.web.setVisibility(View.GONE);}
  current=tab;tab.home.setVisibility(tab.web==null?View.VISIBLE:View.GONE);
  for(Tab other:tabs)if(other!=tab)other.home.setVisibility(View.GONE);
  if(tab.web!=null){tab.web.setVisibility(View.VISIBLE);tab.web.onResume();}
  refresh();
 }
 void refresh(){
  if(current==null)return;
  address.setText(current.host.isEmpty()?t("ابحث أو اكتب عنواناً","Search or enter address"):current.host);
  count.setText("[ "+tabs.size()+" ]");
  tally.setText(current.paused?"OFF":(current.lock.isEmpty()?"":"◆ ")+current.hits.get());
  int n=current.web==null?100:current.web.getProgress();
  progress.setProgress(n);progress.setVisibility(n>=100?View.INVISIBLE:View.VISIBLE);
 }
 void close(){closeTab(current);}
 void closeTab(Tab old){
  if(old==null||old.disposed)return;
  if(old.pending){old.drop();return;}
  int index=tabs.indexOf(old);if(index<0)return;
  boolean foreground=old==current;
  if(foreground){cancelWaiting();leaveFull();current=null;}
  Tab back=old.opener;
  tabs.remove(old);old.dispose();
  for(Tab child:tabs)if(child.opener==old)child.opener=null;
  if(!foreground){refresh();return;}
  if(tabs.isEmpty())open(null);
  else select(back!=null&&tabs.contains(back)?back:tabs.get(Math.min(index,tabs.size()-1)));
 }
 void switcher(){
  String[] names=new String[tabs.size()+1];
  for(int i=0;i<tabs.size();i++){Tab a=tabs.get(i);names[i]=(a==current?"●  ":"")+(a.host.isEmpty()?t("بداية","Start"):a.host);}
  names[tabs.size()]=t("إغلاق التبويب الحالي","Close current tab");
  new AlertDialog.Builder(this).setTitle(t("التبويبات","Tabs")).setItems(names,(d,k)->{if(k==names.length-1)close();else if(k<tabs.size())select(tabs.get(k));}).show();
 }
 void edit(){
  EditText e=new EditText(this);e.setSingleLine();e.setHint(t("بحث عبر DuckDuckGo أو رابط","DuckDuckGo search or URL"));
  if(current.web!=null)e.setText(current.web.getUrl());e.selectAll();
  AlertDialog a=new AlertDialog.Builder(this).setView(e).setPositiveButton(t("فتح","Go"),(d,k)->{
   String u=Address.resolve(e.getText().toString(),true);
   if(u==null)note(t("عنوان غير صالح","Invalid address"));else current.load(u);
  }).setNegativeButton(android.R.string.cancel,null).create();
  e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
  e.setOnEditorActionListener((v,id,key)->{a.getButton(-1).performClick();return true;});
  a.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);a.show();e.requestFocus();
 }
 void protection(){
  Tab tab=current;
  new AlertDialog.Builder(this).setTitle(t("حماية التبويب","Tab protection"))
   .setMessage(t("طلبات محجوبة  ","Requests blocked  ")+tab.hits.get()+"\n"+t("نوافذ مرفوضة  ","Windows denied  ")+tab.windows+"\n"+t("نسمح بالنوافذ اللي تفتحها بضغطك ونفحص وجهتها حتى لو وقفت فلتر الطلبات.","Tap-opened windows are checked for ads even when request filtering is paused."))
   .setPositiveButton(tab.paused?t("استئناف","Resume"):t("إيقاف الفلتر","Pause filter"),(d,k)->{tab.paused=!tab.paused;refresh();if(tab.web!=null)tab.web.reload();})
   .setNegativeButton(android.R.string.cancel,null).show();
 }
 void favorites(){
  ArrayList<String> list=new ArrayList<>(prefs.getStringSet("stars",Collections.emptySet()));Collections.sort(list);
  if(list.isEmpty()){note(t("المفضلة فارغة","No bookmarks"));return;}
  new AlertDialog.Builder(this).setTitle(t("المفضلة","Bookmarks")).setItems(list.toArray(new String[0]),(d,k)->current.load(list.get(k))).show();
 }
 void menu(){
  String u=current.web==null?null:current.web.getUrl();
  Set<String> stars=new HashSet<>(prefs.getStringSet("stars",Collections.emptySet()));
  boolean strict=prefs.getBoolean("strict",false);
  String[] options={t("المفضلة","Bookmarks"),stars.contains(u)?t("حذف من المفضلة","Remove bookmark"):t("إضافة للمفضلة","Bookmark page"),t("مشاركة الرابط","Share link"),t("إخفاء عنصر","Hide element"),strict?t("التبديل للمتوازن","Use Balanced"):t("التبديل للمشدّد","Use Strict"),t("تحديث قائمة الحظر","Update blocklist"),en?"العربية":"English",t("إغلاق التبويب","Close tab"),t("فحص النوافذ محلياً","Popup test · Arabic"),t("عدسة التغييرات • قراءة ومقارنة","Read and compare"),t("مكتبتي دون إنترنت","Offline library"),t("إنقاذ الصفحة","Repair this page"),current.lock.isEmpty()?t("تثبيت النطاق","Lock to host"):t("إلغاء تثبيت النطاق","Unlock host"),t("بحث داخل الصفحة","Find on page"),current.lean?t("إظهار الصور","Show images"):t("توفير البيانات • بلا صور","Data saver • no images"),t("مسح بيانات المواقع","Clear site data"),t("إغلاق التبويبات والعودة للوحة","Close tabs and return"),t("روابط بدون ضغط","No-click links"),t("تجربة عدسة التغييرات","Change demo · Arabic")};
  int[] order={17,9,10,11,12,14,13,0,1,2,3,4,5,6,8,18,7,15,16};
  String[] sorted=new String[order.length];for(int i=0;i<order.length;i++)sorted[i]=options[order[i]];
  new AlertDialog.Builder(this).setTitle("Sentinel Lens").setItems(sorted,(d,position)->{
   int k=order[position];if(k==17)links();if(k==18)demo();
   if(k==9)book.capture();
   if(k==10)book.shelf();
   if(k==11)repair();
   if(k==12){
    if(current.host.isEmpty()){note(t("افتح موقع أولاً","Open a site first"));return;}
    current.lock=current.lock.isEmpty()?current.host:"";refresh();
    note(current.lock.isEmpty()?t("ألغي التثبيت","Unlocked"):t("تأكيد قبل مغادرة ","Ask before leaving ")+current.lock);
   }
   if(k==13)findText();
   if(k==14){
    current.lean=!current.lean;
    if(current.web!=null){current.web.getSettings().setLoadsImagesAutomatically(!current.lean);current.web.reload();}
    note(current.lean?t("تحميل الصور متوقف","Images off"):t("تحميل الصور مفعّل","Images on"));
   }
   if(k==15)wipe();
   if(k==16)new AlertDialog.Builder(this).setMessage(t("إغلاق كل التبويبات؟","Close all tabs?")).setPositiveButton(android.R.string.ok,(x,i)->finish()).setNegativeButton(android.R.string.cancel,null).show();
   if(k==0)favorites();
   if(k>=1&&k<=3&&!Address.safe(u)){note(t("افتح صفحة أولاً","Open a page first"));return;}
   if(k==1){if(!stars.remove(u))stars.add(u);prefs.edit().putStringSet("stars",stars).apply();note(t("تم","Done"));}
   if(k==2)startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,prefs.getBoolean("clean",true)?Filter.cleaned(u):u),null));
   if(k==3){current.web.evaluateJavascript(picker,null);note(t("المس العنصر لإخفائه","Tap an element to hide it"));}
   if(k==4||k==5){
    if(Store.updating)return;Store.updating=true;
    if(k==4)prefs.edit().putBoolean("strict",!strict).apply();
    new Thread(()->{try{
     if(k==5)Store.update(this);int n=Store.init(this).size();
     runOnUiThread(()->{if(!isDestroyed()){note(t("عدد النطاقات  ","Domains  ")+n);if(current.web!=null)current.web.reload();}});
    }catch(Exception ex){runOnUiThread(()->note(t("تعذّر التحديث","Update failed")));}finally{Store.updating=false;}}).start();
   }
   if(k==6){prefs.edit().putBoolean("en",!en).apply();en=!en;refresh();note(t("تتحدث صفحة البداية في التبويب الجديد","New tabs use the selected language"));}
   if(k==7)close();
   if(k==8){
    if(tabs.size()>=8){note(t("أغلق تبويباً أولاً","Close a tab first"));return;}
    open(null);current.home.setVisibility(View.GONE);current.setup();
    current.testPage=true;current.web.loadUrl("https://test.invalid/");
   }
  }).show();
 }
 class Tab {
  final ScrollView home=new ScrollView(Browse.this);
  final AtomicInteger hits=new AtomicInteger();
  volatile boolean paused=!prefs.getBoolean("enabled",true),disposed;
  boolean lean;
  volatile String lock="",exception="",owner="";
  final LinkedHashMap<String,Integer> sources=new LinkedHashMap<>();
  volatile String host="";
  WebView web;int windows;long lastRedirect;
  Tab(){
   LinearLayout box=new LinearLayout(Browse.this);home.setFillViewport(true);home.addView(box);
   box.setGravity(Gravity.CENTER);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),0,dp(20),0);
   ImageView mark=new ImageView(Browse.this);mark.setImageResource(getApplicationInfo().icon);box.addView(mark,dp(72),dp(72));
   TextView title=text("Sentinel Lens",31,Color.WHITE);title.setTypeface(Typeface.DEFAULT_BOLD);
   box.addView(title,-1,dp(60));
   TextView tag=text(t("حظر الإعلانات والنوافذ المنبثقة","Ad and popup protection"),14,mint);
   box.addView(tag,-1,dp(50));
   TextView search=text(t("ابحث أو اكتب عنواناً","Search or enter address"),16,Color.WHITE);
   search.setBackground(pill(card));search.setOnClickListener(v->edit());box.addView(search,-1,dp(56));
   TextView star=text(t("☆   المفضلة","☆   Bookmarks"),16,mint);star.setOnClickListener(v->favorites());box.addView(star,-1,dp(66));
   TextView saved=text(t("◈   مكتبتي دون إنترنت","◈   Offline library"),16,Color.WHITE);
   saved.setBackground(pill(card));saved.setOnClickListener(v->book.shelf());box.addView(saved,-1,dp(54));
   TextView tryIt=text(t("جرّب مقارنة الأسعار","Try a price change · AR"),15,mint);
   tryIt.setOnClickListener(v->demo());box.addView(tryIt,-1,dp(56));frame.addView(home,-1,-1);
  }
  void blocked(String h,String why){
   if(disposed)return;
   if(h!=null&&!h.isEmpty()&&h.length()<=254){
    synchronized(sources){if(sources.size()<60||sources.containsKey(h))sources.put(h,1+sources.getOrDefault(h,0));}
    Store.hit(getApplicationContext(),h,why);
   }
   hits.incrementAndGet();tally.post(()->{if(current==this)refresh();});}
  void dispose(){
   disposed=true;frame.removeView(home);
   if(web!=null){web.stopLoading();frame.removeView(web);web.destroy();}
  }
  void load(String url){
   if(!Address.safe(url)||disposed)return;
   if(url.equals("https://lens.invalid/demo")){
    if(web==null){home.setVisibility(View.GONE);setup();}
    web.loadDataWithBaseURL(url,Store.asset(Browse.this,"demo.html"),"text/html","UTF-8",url);return;
   }
   String h=Uri.parse(url).getHost();
   Rules list=Store.base;
   if(Popup.denied(h)||(!paused&&!gate.filter.allow.blocks(h)&&(gate.filter.deny.blocks(h)||gate.filter.extra.blocks(h)||(list!=null&&list.blocks(h))))){
    blocked(h,"navigation");note(t("رابط محظور  ","Blocked  ")+h);return;
   }
   if(web==null){home.setVisibility(View.GONE);setup();}
   if(Lens.crosses(lock,h)){ask(url);return;}
   web.loadUrl(paused||!prefs.getBoolean("clean",true)?url:Filter.cleaned(url));
  }
  void ask(String url){
   if(disposed||current!=this)return;
   long now=SystemClock.elapsedRealtime();if(now-lastRedirect<1200)return;lastRedirect=now;
   new AlertDialog.Builder(Browse.this).setTitle(t("مغادرة النطاق المثبت؟","Leave locked host?"))
    .setMessage(lock+"   →   "+Uri.parse(url).getHost())
    .setNegativeButton(t("بقاء","Stay"),null)
    .setPositiveButton(t("تبويب منفصل","Separate tab"),(d,i)->open(url)).show();
  }
  // Only one child may be waiting for a destination. Android supplies the URL
  // after the transport is accepted. Keep this WebView hidden until a valid commit.
  Tab opener;
  volatile boolean pending,rejected;
  boolean scripted,testPage;
  final Runnable expire=()->{
   if(pending&&!disposed){drop();note(t("ما وصل رابط صالح للنافذة","Window timed out"));}
  };
  boolean requestWindow(boolean gesture,Message msg){
   if(gesture&&current==this&&waitingTab!=null&&waitingTab.rejected)cancelWaiting();
   if(!Popup.requested(gesture,current==this&&!disposed&&!isFinishing()&&!isDestroyed(),
                       waitingTab!=null,tabs.size())||msg==null||!(msg.obj instanceof WebView.WebViewTransport)){
    windows++;
    if(gesture&&tabs.size()>=8)note(t("أغلق تبويباً أولاً، الحد ٨","Close a tab first. Limit 8"));
    return false;
   }
   Tab child=new Tab();
   waitingTab=child;
   child.opener=this;child.pending=true;child.scripted=true;child.lean=lean;
   child.home.setVisibility(View.GONE);
   try{
    child.setup();
    ((WebView.WebViewTransport)msg.obj).setWebView(child.web);
    msg.sendToTarget();
    frame.postDelayed(child.expire,25000);
    return true;
   }catch(RuntimeException failure){
    child.drop();windows++;return false;
   }
  }
  void drop(){
   if(disposed)return;
   if(waitingTab==this)waitingTab=null;
   frame.removeCallbacks(expire);
   pending=false;opener=null;
   dispose();
  }
  void reject(String h){
   if(disposed||rejected)return;
   if(pending){
    rejected=true;
    if(opener!=null&&!opener.disposed){opener.windows++;opener.blocked(h,"popup");}
    frame.post(this::drop);
   }else blocked(h,"redirect");
  }
  boolean denyWindow(String url){
   if(!scripted)return false;
   if(disposed||rejected)return true;
   if(pending&&Popup.blank(url))return false;
   if(Popup.blocked(url,gate.filter,Store.base)){
    reject(url==null?null:Uri.parse(url).getHost());return true;
   }
   String dest=Uri.parse(url).getHost();
   if(pending&&opener!=null&&Lens.crosses(opener.lock,dest)){
    opener.ask(url);rejected=true;frame.post(this::drop);return true;
   }
   return false;
  }
  void reveal(String url){
   if(!pending||disposed||rejected||url==null||Popup.blank(url)||!url.equals(web.getUrl()))return;
   if(denyWindow(url))return;
   if(current!=opener||opener==null||opener.disposed||tabs.size()>=8||isFinishing()||isDestroyed()){
    frame.post(this::drop);return;
   }
   waitingTab=null;pending=false;frame.removeCallbacks(expire);
   host=Uri.parse(url).getHost();
   tabs.add(this);select(this);
  }
  void setup(){
   web=new WebView(Browse.this);if(pending)web.setVisibility(View.INVISIBLE);frame.addView(web,-1,-1);
   web.setOnLongClickListener(v->{
    WebView.HitTestResult hit=web.getHitTestResult();
    if(hit==null||!(hit.getType()==WebView.HitTestResult.SRC_ANCHOR_TYPE||hit.getType()==WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE))return false;
    String u=hit.getExtra();if(!Address.safe(u))return false;
    new AlertDialog.Builder(Browse.this).setTitle(Uri.parse(u).getHost()).setMessage(u)
     .setPositiveButton(t("تبويب جديد","New tab"),(d,k)->open(u))
     .setNegativeButton(android.R.string.cancel,null).show();return true;
   });
  WebSettings s=web.getSettings();s.setAllowContentAccess(false);s.setAllowFileAccess(false);s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
  s.setJavaScriptCanOpenWindowsAutomatically(false);s.setLoadsImagesAutomatically(!lean);
  s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(true);s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
  CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onCreateWindow(WebView v,boolean dialog,boolean gesture,Message msg){
    return requestWindow(gesture,msg);
   }
   @Override public void onCloseWindow(WebView view){
    if(scripted&&view==web)frame.post(()->closeTab(Tab.this));
   }
   public void onShowCustomView(View v,CustomViewCallback cb){
    if(disposed||current!=Tab.this||full!=null){cb.onCustomViewHidden();return;}
    full=v;hide=cb;
    v.setBackgroundColor(Color.BLACK);
    ((FrameLayout)getWindow().getDecorView()).addView(v,new FrameLayout.LayoutParams(-1,-1));
   }
   public void onHideCustomView(){if(current==Tab.this)leaveFull();}
   public void onProgressChanged(WebView v,int n){if(current!=Tab.this)return;progress.setProgress(n);progress.setVisibility(n>=100?View.INVISIBLE:View.VISIBLE);}
  });
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
    Uri dest=r.getUrl(); String destHost=dest.getHost();
    if(r.isForMainFrame()&&scripted){
     if(pending&&Popup.blank(dest.toString()))return false;
     if(denyWindow(dest.toString()))return true;
    }
    if(Popup.denied(destHost)){blocked(destHost,"popup");return true;}
    if(!"https".equalsIgnoreCase(dest.getScheme()))return true;
    if(!r.isForMainFrame())return false;
    if(disposed||destHost==null||!Address.safe(dest.toString()))return true;
    if(Lens.crosses(lock,destHost)){ask(dest.toString());return true;}
    if(paused||gate.filter.allow.blocks(destHost))return false;
    String target=dest.toString();
    Rules snapshot=Store.base;
    if(gate.filter.deny.blocks(destHost)||gate.filter.extra.blocks(destHost)||(snapshot!=null&&snapshot.blocks(destHost))){
     blocked(destHost,"redirect");return true;
    }
    if(!Filter.redirect(host,destHost,r.hasGesture(),r.isRedirect()))return false;
    if(!r.hasGesture()||r.isRedirect()||!Address.safe(target)){blocked(destHost,"redirect");return true;}
    long now=SystemClock.elapsedRealtime();
    if(current!=Tab.this||now-lastRedirect<1500){blocked(destHost,"redirect");return true;}
    lastRedirect=now;
    new AlertDialog.Builder(Browse.this).setTitle(en?"Leave WitAnime?":"تريد تطلع من WitAnime؟")
     .setMessage(destHost).setNegativeButton(en?"Stay":"ابقَ هنا",(d,k)->blocked(destHost,"redirect"))
     .setPositiveButton(en?"Open once":"افتح مرة",(d,k)->load(target)).show();
    return true;
   }
   public void onPageStarted(WebView v,String url,Bitmap icon){
    if(disposed)return;
    if(denyWindow(url)){v.stopLoading();return;}
    if(url==null||Popup.blank(url))return;
    String h=Uri.parse(url).getHost();
    if(Popup.denied(h)){
     v.stopLoading();blocked(h,"popup");
     if(v.canGoBack())v.goBack();
     return;
    }
    if(Lens.crosses(lock,h)){v.stopLoading();if(Address.safe(url))ask(url);return;}
    if(!host.equalsIgnoreCase(h)){owner="";exception="";synchronized(sources){sources.clear();}}
    host=h==null?"":h;if(current==Tab.this)refresh();
   }
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    String dest=r.getUrl().getHost();
    if(scripted&&r.isForMainFrame()&&!Popup.blank(r.getUrl().toString())){
     String target=r.getUrl().toString();
     if(disposed||rejected||Popup.blocked(target,gate.filter,Store.init(getApplicationContext()))){
      frame.post(()->{if(pending)reject(dest);});
      return Gate.empty();
     }
    }
    if(r.isForMainFrame()&&testPage&&"https://test.invalid/".equals(r.getUrl().toString()))
     return new WebResourceResponse("text/html","UTF-8",new java.io.ByteArrayInputStream(Store.asset(Browse.this,"test.html").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    if(r.isForMainFrame()&&scripted&&"https://visit.invalid/adserver/click".equals(r.getUrl().toString()))
     return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream("Path filtering is disabled".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    if(r.isForMainFrame()&&scripted&&"https://visit.invalid/sentinel-test".equals(r.getUrl().toString()))
     return new WebResourceResponse("text/html","UTF-8",new java.io.ByteArrayInputStream(Store.asset(Browse.this,"visited.html").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    if(!r.isForMainFrame()&&"https".equals(r.getUrl().getScheme())&&Lens.rescue(owner,host,exception,dest))return null;
    return gate.intercept(host,r,!paused,Tab.this::blocked);
   }
   @Override public void onPageCommitVisible(WebView v,String url){reveal(url);}
   @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError error){
    if(pending&&r.isForMainFrame()&&!rejected&&error.getErrorCode()!=ERROR_UNSUPPORTED_SCHEME){
     String failed=r.getUrl().toString();
     frame.post(()->{
      if(pending&&!disposed&&!rejected&&Objects.equals(failed,v.getUrl())){
       drop();note(t("تعذّر تحميل الرابط","Could not load link"));
      }
     });
    }
   }
   public void onPageFinished(WebView v,String url){
    reveal(url);
    if(rejected||pending)return;
    if(disposed||url==null||!url.equals(v.getUrl()))return;
    v.evaluateJavascript(popup,null);
    if(!paused){
     if(prefs.getBoolean("cosmetic",true))v.evaluateJavascript(js,null);
     if(Filter.watch(host))v.evaluateJavascript(watch,null);
    }
    if(current==Tab.this)refresh();
   }
  });
  }
 }
 void demo(){
  if(tabs.size()>=8){note(t("أغلق تبويباً أولاً","Close a tab first"));return;}
  open(null);current.home.setVisibility(View.GONE);current.setup();
  current.web.loadDataWithBaseURL("https://lens.invalid/demo",Store.asset(this,"demo.html"),"text/html","UTF-8","https://lens.invalid/demo");
 }
 void findText(){
  final Tab tab=current;
  if(tab.web==null)return;
  EditText input=new EditText(this);input.setSingleLine();input.setHint(t("نص البحث","Text to find"));
  AlertDialog dlg=new AlertDialog.Builder(this).setView(input).setNegativeButton(t("إغلاق","Close"),null)
   .setNeutralButton(t("السابق","Previous"),null).setPositiveButton(t("التالي","Next"),null).create();
  dlg.setOnDismissListener(d->{if(!tab.disposed){tab.web.clearMatches();tab.web.setFindListener(null);}});
  dlg.show();
  tab.web.setFindListener((active,n,done)->{if(done&&dlg.isShowing())input.setHint(n==0?"0":(active+1)+" / "+n);});
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence q,int s,int b,int c){}
   public void afterTextChanged(android.text.Editable q){}
   public void onTextChanged(CharSequence q,int s,int b,int c){if(!tab.disposed)tab.web.findAllAsync(q.toString());}
  });
  dlg.getButton(-1).setOnClickListener(v->tab.web.findNext(true));
  dlg.getButton(-3).setOnClickListener(v->tab.web.findNext(false));
  input.requestFocus();
 }
 void links(){
  Tab tab=current;
  if(tab.web==null){note(t("افتح موقع أولاً","Open a site first"));return;}
  String source=tab.web.getUrl();
  tab.web.evaluateJavascript(Store.asset(this,"links.js"),data->{
   if(isDestroyed()||tab.disposed||current!=tab||!Objects.equals(source,tab.web.getUrl()))return;
   ArrayList<String> labels=new ArrayList<>(),urls=new ArrayList<>();
   try{
    JSONArray a=new JSONArray(data);
    for(int i=0;i<Math.min(120,a.length());i++){
     JSONArray item=a.getJSONArray(i);String url=item.getString(1);
     if(!Address.safe(url)||Popup.denied(Uri.parse(url).getHost()))continue;
     String host=Uri.parse(url).getHost();
     String reason=gate.filter.decide("",host,null,false,true,Store.base==null?new Rules(""):Store.base);
     if(Filter.blocked(reason))continue;
     String clean=prefs.getBoolean("clean",true)?Filter.cleaned(url):url;
     labels.add(item.getString(0).replaceAll("[\\u202a-\\u202e\\u2066-\\u2069]","")+"\n"+host);
     urls.add(clean);
    }
   }catch(Exception ignored){}
   if(labels.isEmpty()){note(t("ماكو روابط نصية متاحة","No eligible links"));return;}
   new AlertDialog.Builder(this).setTitle(t("روابط بدون ضغط على الموقع","Links without page clicks"))
    .setItems(labels.toArray(new String[0]),(d,i)->{
     String u=urls.get(i);
     new AlertDialog.Builder(this).setTitle(Uri.parse(u).getHost()).setMessage(u)
      .setPositiveButton(t("تبويب جديد","New tab"),(x,k)->open(u))
      .setNeutralButton(t("نسخ","Copy"),(x,k)->getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("URL",u)))
      .setNegativeButton(android.R.string.cancel,null).show();
    }).show();
  });
 }
 void repair(){
  Tab tab=current;
  if(tab.web==null){note(t("افتح صفحة أولاً","Open a page first"));return;}
  List<String> names=new ArrayList<>(),labels=new ArrayList<>();
  synchronized(tab.sources){
   for(Map.Entry<String,Integer> e:tab.sources.entrySet()){
    if(Popup.denied(e.getKey()))continue;
    names.add(e.getKey());labels.add(e.getKey()+"  × "+e.getValue());
   }
  }
  if(!tab.exception.isEmpty())labels.add(t("إلغاء السماح • ","Undo • ")+tab.exception);
  if(labels.isEmpty()){note(t("لا توجد مصادر قابلة للاستثناء","No eligible blocked sources"));return;}
  new AlertDialog.Builder(this).setTitle(t("إنقاذ الصفحة • اختر مصدراً","Repair • choose a source"))
   .setItems(labels.toArray(new String[0]),(d,k)->{
    if(k==names.size()){tab.exception="";tab.web.reload();return;}
    String h=names.get(k),owner=tab.host;
    new AlertDialog.Builder(this).setTitle(h).setMessage(t("السماح بموارد هذا المصدر على ","Allow resources here on ")+owner+t(" فقط؟ قد يُفعّل التتبع. ينتهي عند تغيير الموقع. فلتر الجهاز مستقل وقد يستمر بالحجب.","? May allow tracking. Expires on host change. Device DNS may still block it."))
     .setPositiveButton(t("جرّب","Try"),(x,i)->{if(!tab.disposed&&owner.equals(tab.host)){tab.owner=owner;tab.exception=h;tab.web.reload();}})
     .setNegativeButton(android.R.string.cancel,null).show();
   }).show();
 }
 void wipe(){
  new AlertDialog.Builder(this).setMessage(t("إغلاق التبويبات ومسح الكوكيز وذاكرة الويب وبيانات WebStorage؟ تبقى المفضلة والمكتبة.","Close tabs and clear cookies, cache and WebStorage? Keeps bookmarks and library."))
   .setPositiveButton(t("مسح","Clear"),(d,i)->{
    cancelWaiting();leaveFull();current=null;
    for(Tab tab:tabs){if(tab.web!=null)tab.web.clearCache(true);tab.dispose();}tabs.clear();
    WebStorage.getInstance().deleteAllData();CookieManager.getInstance().removeAllCookies(null);open(null);
   }).setNegativeButton(android.R.string.cancel,null).show();
 }
 void leaveFull(){
  if(full==null)return;
  if(full.getParent() instanceof ViewGroup)((ViewGroup)full.getParent()).removeView(full);
  WebChromeClient.CustomViewCallback old=hide;hide=null;full=null;
  if(old!=null)old.onCustomViewHidden();
 }
 @Override public void onPause(){if(current!=null&&current.web!=null)current.web.onPause();super.onPause();}
 @Override public void onResume(){super.onResume();if(current!=null&&current.web!=null)current.web.onResume();}
 @Override public void onBackPressed(){
  if(full!=null){leaveFull();return;}
  if(waitingTab!=null){cancelWaiting();return;}
  if(current.web!=null&&current.web.canGoBack()){current.web.goBack();return;}
  if(tabs.size()>1||current.web!=null)close();else finish();
 }
 @Override public void onDestroy(){cancelWaiting();leaveFull();current=null;for(Tab a:tabs)a.dispose();super.onDestroy();}
}
