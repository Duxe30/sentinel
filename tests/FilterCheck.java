package iq.dhergam.saff;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class FilterCheck {
 static int passed;
 static void is(Object got,Object want){
  if(!Objects.equals(got,want))throw new AssertionError("Wanted "+want+", got "+got);
  passed++;
 }
 static String decide(Filter f,Rules list,String site,String host,String path){
  return f.decide(site,host,path,false,true,list);
 }
 static void check(String source,int expected)throws Exception{
  Rules data=new Rules(new FileReader("assets/"+source+".txt"));
  is(data.size(),expected);
  String extra=new String(Files.readAllBytes(Paths.get("assets/domains.txt")),"UTF-8");
  Filter app=new Filter("ok.banned.invalid exempt.invalid","banned.invalid",extra,true);
  for(String h:Files.readAllLines(Paths.get("assets/"+source+".txt"))){
   if(h.startsWith("#")||h.isEmpty())continue;
   is(data.blocks(h),true);
   is(data.blocks("sub."+h.toUpperCase(Locale.ROOT)),true);
  }
  is(decide(app,data,"test","doubleclick.net","/banner.js"),Filter.BASE);
  is(decide(app,data,"test","pagead2.googlesyndication.com","/pagead/x.js"),Filter.BASE);
  is(decide(app,data,"test","safe.invalid","/ads/prebid.js"),Filter.PATH);
  is(decide(app,data,"test","www.youtube.com","/api/stats/ads"),Filter.PATH);
  is(decide(app,data,"test","www.tiktok.com","/api/ads/request"),Filter.PATH);
  is(decide(app,data,"test","a.banned.invalid","/video"),Filter.USER);
  is(decide(app,data,"test","ok.banned.invalid","/ads/prebid.js"),Filter.ALLOW);
  is(decide(app,data,"exempt.invalid","a.banned.invalid","/video"),Filter.ALLOW);
  is(decide(app,data,"test","www.youtube.com","/youtubei/v1/player"),Filter.OK);
  is(decide(app,data,"test","www.tiktok.com","/api/recommend/item_list/"),Filter.OK);
  is(decide(app,data,"test","notdoubleclick.net.invalid","/"),Filter.OK);
  is(decide(app,data,"test","check.invalid","/content/ads/prebid.js"),Filter.OK);
  is(decide(app,data,"test","youtube.com.other.invalid","/api/stats/ads"),Filter.OK);
  is(app.decide("test","doubleclick.net","/",true,true,data),Filter.OK);
  is(app.decide("test","doubleclick.net","/",false,false,data),Filter.OK);
  is(decide(new Filter("","","",false),data,"test","www.youtube.com","/api/stats/ads"),Filter.OK);
  System.out.println(source+" verified, "+data.size()+" unique domains");
 }
 public static void main(String[] args)throws Exception{
  String page="witanime.site";
  is(Filter.watch("WWW.WITANIME.SITE"),true);
  is(Filter.watch("notwitanime.site"),false);
  is(Filter.watch("witanime.site.other.test"),false);
  is(Filter.redirect(page,"go.invalid",false,true),true);
  is(Filter.redirect(page,"m.witanime.site",true,false),false);
  is(Filter.redirect(page,"challenges.cloudflare.com",false,true),false);
  is(Filter.redirect("good.test","other.test",false,true),false);
  is(Filter.riskyResource(page,page,"/assets/popunder.min.js",null,true),true);
  is(Filter.riskyResource(page,"random.invalid","/x.js",page,true),true);
  is(Filter.riskyResource(page,"cdn.jsdelivr.net","/x.js",page,true),false);
  is(Filter.riskyResource(page,"media.test","/play.mp4",page,false),false);
  is(Filter.riskyResource(page,"player.test","/x.js","player.test",true),false);
  is(Filter.riskyResource(page,page,"/episode/player.js",page,true),false);
  check("light",91535);
  check("pro",236646);
  is(Filter.cleaned("https://youtu.be/id?si=abc&t=42"),"https://youtu.be/id?t=42");
  is(Filter.cleaned("https://www.youtube.com/watch?v=abc&si=xyz#X"),"https://www.youtube.com/watch?v=abc#X");
  is(Filter.cleaned("https://example.org/?si=keep&utm_content=xx&fbclid=xxx&x=1%262#t=33"),"https://example.org/?si=keep&x=1%262#t=33");
  is(Filter.cleaned("https://x.test/?ttclid=abc#f"),"https://x.test/#f");
  for(String token:new String[]{"sig","token","X-Amz-Signature","expires","code","auth","state","signature"}){
   String s="https://example.org/img?gclid=keep&"+token+"=xx";is(Filter.cleaned(s),s);
  }
  for(String s:new String[]{"https://example.org/","http://example.org/?fbclid=x","https://other.invalid/?si=x","https://example.org/a#x?ttclid=ref"})is(Filter.cleaned(s),s);
  System.out.println(passed+" assertions passed");
 }
}
