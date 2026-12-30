package iq.dhergam.saff;
import android.content.*;
import android.webkit.*;
import android.net.Uri;
import java.util.*;
import java.io.*;
class Gate{
 final Context context;final Filter filter;
 Gate(Context context,Filter filter){this.context=context.getApplicationContext();this.filter=filter;}
 static Filter user(Context c){
  SharedPreferences p=Store.prefs(c);
  return new Filter(p.getString("allow",""),p.getString("deny",""),Store.asset(c,"domains.txt"),p.getBoolean("paths",true));
 }
 static WebResourceResponse empty(){
  return new WebResourceResponse("text/plain","UTF-8",204,"No Content",Collections.singletonMap("Cache-Control","no-store"),new ByteArrayInputStream(new byte[0]));
 }
 interface Report{void blocked(String host,String reason);}
 WebResourceResponse intercept(String page,WebResourceRequest req,boolean enabled,Report report){
  Uri u=req.getUrl();
  if(Popup.denied(u.getHost())){
   report.blocked(u.getHost(),"popup");
   return empty();
  }
  if(!enabled||!"https".equals(u.getScheme()))return null;
  if(req.isForMainFrame()){
   if(!Filter.blocked(filter.decide("",u.getHost(),null,false,true,Store.init(context))))return null;
   report.blocked(u.getHost(),"navigation");
   return empty();
  }
  String reason=filter.decide(page,u.getHost(),u.getEncodedPath(),false,true,Store.init(context));
  if(reason.isEmpty()&&filter.paths&&Filter.watch(page)){
   String ref=null;boolean script=false;
   for(Map.Entry<String,String> entry:req.getRequestHeaders().entrySet()){
    if("Referer".equalsIgnoreCase(entry.getKey()))ref=Uri.parse(entry.getValue()).getHost();
    if("Sec-Fetch-Dest".equalsIgnoreCase(entry.getKey()))script="script".equalsIgnoreCase(entry.getValue());
   }
   String path=u.getPath();
   if(path!=null&&path.length()<2048&&Filter.riskyResource(page,u.getHost(),path,ref,script||path.endsWith(".js")||path.endsWith(".mjs")))reason="script";
  }
  if(!Filter.blocked(reason))return null;
  report.blocked(u.getHost(),reason);
  return new WebResourceResponse("text/plain","UTF-8",403,"Blocked",Collections.singletonMap("Cache-Control","no-store"),new ByteArrayInputStream(new byte[0]));
 }
}
