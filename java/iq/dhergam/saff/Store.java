package iq.dhergam.saff;
import android.content.*;
import android.net.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.text.SimpleDateFormat;

final class Store {
 static final String DNS="dns.adguard-dns.com";
 static final String SECONDARY="adblock.dns.mullvad.net";
 static String profile(Context c){return prefs(c).getBoolean("strict",false)?"pro":"light";}
 static String loaded="";
 static volatile boolean switching;
 static volatile String probe="";
 static volatile boolean probing;
 static volatile Rules base;
 static volatile boolean updating;
 static String asset(Context c,String name){
  try(InputStream in=c.getAssets().open(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] b=new byte[8192];int n;
   while((n=in.read(b))!=-1)out.write(b,0,n);
   return out.toString("UTF-8");
  }catch(Exception e){throw new IllegalStateException(e);}
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("shield",0);}
 static synchronized Rules init(Context c){
  String name=profile(c);
  if(base!=null&&name.equals(loaded))return base;
  loaded=name;base=null;
  try {
   File f=new File(c.getFilesDir(),name);
   if(f.exists())try{
    Rules custom=new Rules(new InputStreamReader(new FileInputStream(f),"UTF-8"));
    if(custom.size()>30000)return base=custom;
   }catch(IOException ignored){}
   return base=new Rules(new InputStreamReader(c.getAssets().open(name+".txt"),"UTF-8"));
  }catch(IOException e){throw new IllegalStateException(e);}
 }
 static void update(Context c)throws Exception{
  String name=profile(c);
  String LIST="https://raw.githubusercontent.com/hagezi/dns-blocklists/main/wildcard/"+name+"-onlydomains.txt";
  File dst=new File(c.getFilesDir(),name),tmp=new File(c.getFilesDir(),"next");
  java.net.HttpURLConnection h=(java.net.HttpURLConnection)new java.net.URL(LIST).openConnection();
  h.setConnectTimeout(12000);h.setReadTimeout(20000);h.setInstanceFollowRedirects(false);
  try{
   if(h.getResponseCode()!=200)throw new IOException();
   try(InputStream in=h.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
    int n,total=0;byte[] b=new byte[16384];
    while((n=in.read(b))!=-1){
     if((total+=n)>6000000)throw new IOException();out.write(b,0,n);
    }
   }
   Rules next=new Rules(new InputStreamReader(new FileInputStream(tmp),"UTF-8"));
   if(next.size()<(name.equals("pro")?120000:45000)||next.size()>385000||!next.blocks("googlesyndication.com")||next.blocks("youtube.com")||next.blocks("google.com")||!tmp.renameTo(dst))throw new IOException();
   synchronized(Store.class){if(loaded.equals(name))base=next;}prefs(c).edit().putLong("updated"+name,System.currentTimeMillis()).apply();
  }finally{h.disconnect();tmp.delete();}
 }
 static final Object monitor=new Object();
 static String day(long t){return new SimpleDateFormat("yyyyMMdd",Locale.US).format(new Date(t));}
 static void hit(Context c,String host,String reason){
  synchronized(monitor){
   try{
    SharedPreferences p=prefs(c);
    long now=System.currentTimeMillis();String today=day(now);
    JSONObject days=new JSONObject(p.getString("days","{}"));
    days.put(today,days.optInt(today)+1);
    if(days.length()>31){List<String> names=new ArrayList<>();Iterator<String> it=days.keys();while(it.hasNext())names.add(it.next());days.remove(Collections.min(names));}
    SharedPreferences.Editor e=p.edit().putString("days",days.toString()).putLong("total",p.getLong("total",0)+1);
    if("cname".equals(reason))e.putLong("aliases",p.getLong("aliases",0)+1);
    if(p.getBoolean("logging",false)){
     JSONArray log=new JSONArray(p.getString("log","[]"));
     if(log.length()>=60)log.remove(0);
     log.put(new JSONArray().put(now).put(host).put(reason));e.putString("log",log.toString());
    }
    e.apply();
   }catch(JSONException ignored){}
  }
 }
 static JSONObject state(Context c)throws Exception{
  SharedPreferences p=prefs(c);JSONObject j=new JSONObject();
  for(String key:new String[]{"enabled","cosmetic","logging","paths","clean"})j.put(key,p.getBoolean(key,true));
  j.put("logging",p.getBoolean("logging",false));j.put("doh",p.getBoolean("doh",false));
  long[] statsNow=Shield.meter.stats();
  j.put("samples",statsNow[0]);j.put("errors",statsNow[1]);j.put("mid",statsNow[2]);j.put("tail",statsNow[3]);
  j.put("saved",c.getSharedPreferences("library",0).getInt("count",0));
  j.put("strict",p.getBoolean("strict",false));j.put("probing",probing);j.put("probe",probe);j.put("switching",switching);j.put("en",p.getBoolean("en",false));j.put("updated",p.getLong("updated"+profile(c),0));
  for(String key:new String[]{"deny","allow"})j.put(key,p.getString(key,""));
  Rules snapshot=base;j.put("count",snapshot==null||switching?0:snapshot.size());j.put("busy",updating);
  j.put("log",new JSONArray(p.getString("log","[]")));j.put("total",p.getLong("total",0));
  JSONObject d=new JSONObject(p.getString("days","{}"));JSONArray stats=new JSONArray();
  Calendar cal=Calendar.getInstance();cal.add(Calendar.DAY_OF_YEAR,-6);
  for(int i=0;i<7;i++){stats.put(d.optInt(day(cal.getTimeInMillis())));cal.add(Calendar.DAY_OF_YEAR,1);}
  j.put("aliases",p.getLong("aliases",0));j.put("shield",Shield.state);j.put("up",Shield.up);j.put("seen",Shield.seen);j.put("stats",stats);j.put("dns","offline");
  ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
  Network net=cm.getActiveNetwork();LinkProperties lp=net==null?null:cm.getLinkProperties(net);
  if(lp!=null){
   String n=lp.getPrivateDnsServerName();
   j.put("dns",lp.isPrivateDnsActive()&&DNS.equalsIgnoreCase(n)?"active":lp.isPrivateDnsActive()&&SECONDARY.equalsIgnoreCase(n)?"mull":n==null?"default":"other");
   j.put("host",n==null?"":n);
  }
  return j;
 }
}
