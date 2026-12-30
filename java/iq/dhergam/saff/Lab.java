package iq.dhergam.saff;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.widget.*;
import android.graphics.Color;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Fully local integration test. Every intercepted request gets a synthetic response.
 * Runs with fixed test overrides without touching user counters or browsing history. */
public class Lab extends Activity{
 WebView web;
 final Map<String,String> seen=new ConcurrentHashMap<>();
 static final String BASE="https://check.invalid/";
 final String[][] checks={
  {"https://delivery.doubleclick.net/banner.js","list","شبكة إعلانات","Ad network"},
  {"https://pagead2.googlesyndication.com/pagead/x.js","list","نطاق فرعي","Subdomain"},
  {"https://check.invalid/ads/prebid.js","path","إعلان من نفس الموقع","Same-site ad script"},
  {"https://www.youtube.com/api/stats/ads","path","طلب قياس إعلاني","Ad measurement"},
  {"https://www.tiktok.com/api/ads/request","path","مسار ترويجي","Promotion path"},
  {"https://a.deny.invalid/probe.js","custom","قاعدة مخصّصة","Custom block"},
  {"https://ok.deny.invalid/probe.js","allow","أولوية الاستثناء","Allow override"},
  {"https://safecheck.invalid/site.js","","محتوى عادي","Normal content"},
  {"https://www.youtube.com/youtubei/v1/player","","طلب مشغّل الفيديو","Video player call"},
  {"https://scripts.invalid/assets/popunder.min.js","script","نافذة إعلانية","Popunder loader"},
  {"https://witanime.site/episode/player.js","","سكربت محلي للمشغّل","First-party player"},
  {"https://notdoubleclick.net.invalid/load.js","","تشابه أسماء النطاقات","Domain boundary"}
 };
 boolean en;
 protected void onCreate(Bundle state){
  super.onCreate(state);en=Store.prefs(this).getBoolean("en",false);
  FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(0xff09141e);
  web=new WebView(this);web.setBackgroundColor(0xff09141e);frame.addView(web);
  Main.fit(this,frame);
  WebSettings prefs=web.getSettings();prefs.setJavaScriptEnabled(true);prefs.setCacheMode(WebSettings.LOAD_NO_CACHE);
  prefs.setAllowContentAccess(false);prefs.setAllowFileAccess(false);prefs.setDomStorageEnabled(false);prefs.setLoadsImagesAutomatically(false);
  final Gate gate=new Gate(this,new Filter("ok.deny.invalid","deny.invalid",Store.asset(this,"domains.txt"),true));
  StringBuilder html=new StringBuilder(Store.asset(this,"lab.html").replace("%%LANG%%",en?"en":"ar").replace("%%DIR%%",en?"ltr":"rtl"));
  for(int i=0;i<checks.length;i++){
   html.append("<script src=\"").append(checks[i][0]).append("\"></script>");
  }
  html.append("</body></html>");
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){if("sentinel:close".equals(r.getUrl().toString()))finish();return true;}
   public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    String url=r.getUrl().toString();
    if(url.equals(BASE)&&r.isForMainFrame())return fake("text/html",html.toString());
    for(int i=0;i<checks.length;i++){
     if(url.equals(checks[i][0])){
      WebResourceResponse blocked=gate.intercept((i==9||i==10)?"witanime.site":"check.invalid",r,true,(h,why)->seen.put(url,why));
      if(blocked!=null)return blocked;
      seen.put(url,"open");
      return fake("application/javascript","window.ran["+i+"]=true;");
     }
    }
    return fake("text/plain","");
   }
   public void onPageFinished(WebView w,String url){
    if(!BASE.equals(url))return;
    org.json.JSONArray rows=new org.json.JSONArray();
    for(String[] q:checks){
     boolean shouldBlock=Filter.blocked(q[1]);
     rows.put(new org.json.JSONArray().put(q[en?3:2]).put(shouldBlock).put((shouldBlock?q[1]:"open").equals(seen.get(q[0]))));
    }
    w.evaluateJavascript(Store.asset(Lab.this,"filter.js")+"\nwindow.report("+rows+");",null);
   }
  });
  web.loadUrl(BASE);
 }
 WebResourceResponse fake(String mime,String body){
  return new WebResourceResponse(mime,"UTF-8",200,"OK",Collections.singletonMap("Cache-Control","no-store"),new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
 }
 protected void onDestroy(){if(web!=null){web.stopLoading();web.destroy();}super.onDestroy();}
}
