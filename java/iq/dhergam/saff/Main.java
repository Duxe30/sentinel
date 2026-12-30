package iq.dhergam.saff;
import android.app.*;
import android.os.*;
import android.content.*;
import android.net.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.regex.*;
import java.net.InetAddress;

public class Main extends Activity {
 WebView ui;
 SharedPreferences prefs;
 static final String ORIGIN="https://ui.invalid/";
 static void fit(Activity a, View v){
  a.getWindow().setStatusBarColor(0xff09141e);a.getWindow().setNavigationBarColor(0xff0d1925);
  if(Build.VERSION.SDK_INT>=30){
   a.getWindow().setDecorFitsSystemWindows(false);
   v.setOnApplyWindowInsetsListener((view,w)->{
    android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
    view.setPadding(i.left,i.top,i.right,i.bottom);return WindowInsets.CONSUMED;
   });
  }
  a.setContentView(v);
 }
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  prefs=Store.prefs(this);
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(0xff09141e);
  ui=new WebView(this);ui.setBackgroundColor(0xff09141e);root.addView(ui);fit(this,root);
  WebSettings s=ui.getSettings();s.setJavaScriptEnabled(true);s.setAllowContentAccess(false);s.setAllowFileAccess(false);s.setBlockNetworkLoads(true);
  ui.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
   public void onPageFinished(WebView v,String u){refresh();}
  });
  // Only the immutable, network-disabled dashboard receives this bridge.
  ui.addJavascriptInterface(new Object(){
   @JavascriptInterface public void dispatch(String msg){
    if(msg==null||msg.length()>262144)return;
    try{
     JSONObject q=new JSONObject(msg);
     ui.post(()->{if(!isDestroyed()&&!isFinishing())handle(q);});
    }catch(JSONException ignored){}
   }
  },"LocalPanel");
  ui.loadDataWithBaseURL(ORIGIN,Store.asset(this,"panel.html"),"text/html","UTF-8",null);
  new Thread(()->{Store.init(getApplicationContext());runOnUiThread(this::refresh);}).start();
  if(b==null&&"iq.dhergam.sentinelplus3.CHECK".equals(getIntent().getAction()))startActivity(new Intent(this,Lab.class));
  if(b==null&&Intent.ACTION_VIEW.equals(getIntent().getAction())&&getIntent().getData()!=null){
   String input=getIntent().getDataString().replaceFirst("(?i)^http://","https://");
   if(Address.safe(input))browse(input);
  }
  if(b==null&&Intent.ACTION_SEND.equals(getIntent().getAction())){
   String text=getIntent().getStringExtra(Intent.EXTRA_TEXT);
   if(text!=null){Matcher m=Pattern.compile("https://[^\\s<>]+").matcher(text);if(m.find()){
    String target=m.group();
    new AlertDialog.Builder(this).setTitle(prefs.getBoolean("en",false)?"Open shared link?":"فتح الرابط في المتصفح؟").setMessage(target).setPositiveButton(android.R.string.ok,(d,k)->browse(target)).setNegativeButton(android.R.string.cancel,null).show();
   }}
  }
 }
 void refresh(){if(!isFinishing()&&!isDestroyed())try{ui.evaluateJavascript("window.render&&render("+JSONObject.quote(Store.state(this).toString())+")",null);}catch(Exception e){note("error");}}
 void note(String m){if(!isFinishing()&&!isDestroyed())ui.evaluateJavascript("window.tip&&tip("+JSONObject.quote(m)+")",null);}
 void browse(String q){
  q=q.trim();
  if(q.isEmpty())return;
  if(!q.contains("://"))q=q.contains(".")&&!q.contains(" ")?"https://"+q:"https://duckduckgo.com/?q="+Uri.encode(q);
  if(!Address.safe(q)){note("https");return;}
  startActivity(new Intent(this,Browse.class).putExtra("url",q));
 }
 boolean dnsBlocked(String host)throws Exception{
  try{
   InetAddress[] addrs=InetAddress.getAllByName(host);
   for(InetAddress a:addrs)if(!a.isLoopbackAddress()&&!a.isAnyLocalAddress())return false;
   return true;
  }catch(java.net.UnknownHostException e){return true;}
 }

 private boolean waiting;
 private final Runnable tick=new Runnable(){
  public void run(){
   if(isDestroyed()||isFinishing())return;
   String status=Shield.state;
   if(Shield.up||!status.equals(lastState)){lastState=status;refresh();}
   ui.postDelayed(this,1450);
  }
 };
 private String lastState="";
 @Override protected void onPause(){ui.removeCallbacks(tick);super.onPause();}
 @Override protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==91){
   waiting=false;
   if(result==RESULT_OK)launch();else note("denied");
  }
 }
 void launch(){
  try{
   if(VpnService.prepare(this)!=null){note("denied");return;}
   prefs.edit().putBoolean("resumeShield",true).apply();
   startForegroundService(new Intent(this,Shield.class));
   ui.postDelayed(this::refresh,300);
  }catch(Exception e){prefs.edit().putBoolean("resumeShield",false).apply();note("vpnError");}
 }
 void handle(JSONObject q){
  String op=q.optString("op"),v=q.optString("v");
  SharedPreferences.Editor ed=prefs.edit();
  switch(op){
   case "start": startActivity(new Intent(this,Browse.class));return;
   case "demo": startActivity(new Intent(this,Browse.class).putExtra("demo",true));return;
   case "shelf": startActivity(new Intent(this,Browse.class).putExtra("shelf",true));return;
   case "device":
    // An off command must stay off, even if a second tap arrives after teardown.
    if("off".equals(v)){
     prefs.edit().putBoolean("resumeShield",false).apply();
     if(Shield.up||"starting".equals(Shield.state)){
      try{
       if(startService(new Intent(this,Shield.class).setAction(Shield.STOP))==null)note("stopError");
      }catch(RuntimeException ex){note("stopError");}
     }
     refresh();
     ui.postDelayed(this::refresh,150);
     ui.postDelayed(this::refresh,650);
     return;
    }
    if(!"on".equals(v)||waiting||Shield.up||"starting".equals(Shield.state)){refresh();return;}
    try{
     Intent approval=VpnService.prepare(this);
     if(approval==null)launch();
     else{waiting=true;startActivityForResult(approval,91);}
    }catch(Exception e){waiting=false;note("vpnError");}
    return;
   case "lab": startActivity(new Intent(this,Lab.class));return;
   case "profile":
    if(Store.switching||Store.updating)return;
    Store.switching=true;
    ed.putBoolean("strict",!prefs.getBoolean("strict",false)).apply();
    new Thread(()->{
     try{Store.init(getApplicationContext());}finally{Store.switching=false;runOnUiThread(this::refresh);}
    }).start();break;
   case "toggle":
    if(!Arrays.asList("enabled","logging","cosmetic","paths","clean","en","doh").contains(v))return;
    boolean on=!prefs.getBoolean(v,!Arrays.asList("en","doh","logging").contains(v));ed.putBoolean(v,on);
    if(v.equals("logging")&&!on)ed.remove("log");
    ed.apply();break;
   case "save":
    if(!v.equals("allow")&&!v.equals("deny"))return;
    Set<String> hosts=new LinkedHashSet<>();
    for(String value:q.optString("data").split("[,\\s]+")){
     if(value.isEmpty())continue;
     String host=Rules.valid(value);
     if(host==null||hosts.size()>=1000){note("invalid");return;}hosts.add(host);
    }
    ed.putString(v,String.join("\n",hosts)).apply();note("saved");break;
   case "clear":synchronized(Store.monitor){ed.remove("log").remove("aliases").remove("total").remove("days").apply();}note("cleared");break;
   case "open":browse(v);return;
   case "browser":
    try{
     if(Build.VERSION.SDK_INT>=29){
      android.app.role.RoleManager roles=getSystemService(android.app.role.RoleManager.class);
      if(roles.isRoleAvailable(android.app.role.RoleManager.ROLE_BROWSER)&&!roles.isRoleHeld(android.app.role.RoleManager.ROLE_BROWSER)){
       startActivity(roles.createRequestRoleIntent(android.app.role.RoleManager.ROLE_BROWSER));return;
      }
     }
     startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
    }catch(Exception ignored){note("defaultBrowser");}return;
   case "samsung":
    try{startActivity(new Intent("com.samsung.android.sbrowser.contentBlocker.ACTION_SETTING").setPackage("com.sec.android.app.sbrowser"));}
    catch(Exception ignored){note("samsung");}return;
   case "copy":
    getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Private DNS",v.equals("mull")?Store.SECONDARY:Store.DNS));note("copied");return;
   case "settings":
    for(String action:new String[]{"android.settings.PRIVATE_DNS_SETTINGS",android.provider.Settings.ACTION_WIRELESS_SETTINGS,android.provider.Settings.ACTION_SETTINGS}){
     try{startActivity(new Intent(action));return;}catch(Exception ignored){}
    }note("manual");return;
   case "probe":
    if(Store.probing)return;
    Store.probing=true;Store.probe="";
    new Thread(()->{
     StringBuilder codes=new StringBuilder();
     for(String h:new String[]{"example.com","doubleclick.net","pagead2.googlesyndication.com","ads.unity3d.com","ads.tiktok.com"}){
      try{codes.append(dnsBlocked(h)?"0":"1");}catch(Exception e){codes.append("?");}
     }
     Store.probe=codes.toString();Store.probing=false;
     runOnUiThread(this::refresh);
    }).start();break;
   case "update":
    if(Store.updating||Store.switching)return;Store.updating=true;
    new Thread(()->{
     boolean ok=false;
     try{Store.update(getApplicationContext());ok=true;}catch(Exception ignored){}
     Store.updating=false;final boolean done=ok;
     runOnUiThread(()->{refresh();note(done?"updated":"failed");});
    }).start();break;
  }
  refresh();
 }
 @Override public void onResume(){super.onResume();if(!Store.probing)Store.probe="";if(ui!=null){refresh();ui.postDelayed(tick,1000);}}
 @Override public void onBackPressed(){ui.evaluateJavascript("window.backPanel&&backPanel()",r->{if(!"true".equals(r))finish();});}
 @Override public void onDestroy(){ui.destroy();super.onDestroy();}
}
