package iq.dhergam.saff;
import java.util.Locale;
import java.util.regex.Pattern;
import java.net.URI;

/** Pure decision function shared by the browser and the offline verification runner. */
final class Filter {
 static final String OK="", ALLOW="allow", USER="custom", BASE="list", PATH="path";
 final Rules allow,deny,extra;
 final boolean paths;
 Filter(String allow,String deny,String extra,boolean paths){
  this.allow=new Rules(allow);this.deny=new Rules(deny);this.extra=new Rules(extra);this.paths=paths;
 }
 private static boolean at(String h,String domain){return h.equals(domain)||h.endsWith("."+domain);}
 private static final Pattern AD=Pattern.compile("^/(?:pagead/(?:ads|js/adsbygoogle\\.js)|gampad/ads|ads/(?:prebid|adsbygoogle|ads)\\.js|adsystem/adserver|adserver/(?:serve|delivery)|advertising/prebid\\.js)(?:/.*)?$");
 private static final Pattern YT=Pattern.compile("^/(?:api/stats/ads|youtubei/v1/player/ad_break|pagead/.*|ptracking|api/stats/atr)(?:/.*)?$");
 private static final Pattern TT=Pattern.compile("^/(?:i18n/pixel/.*|api/ads/.*|api/ad/.*|business_api/.*|api/marketing/ads/.*)$");
 String decide(String page,String host,String path,boolean main,boolean active,Rules db){
  if(!active||main||host==null)return OK;
  if(allow.blocks(page)||allow.blocks(host))return ALLOW;
  if(deny.blocks(host))return USER;
  if(extra.blocks(host)||db.blocks(host))return BASE;
  if(!paths||path==null||path.length()>2048)return OK;
  String h=host.toLowerCase(Locale.ROOT);
  if(AD.matcher(path).matches()||(at(h,"youtube.com")&&YT.matcher(path).matches())||(at(h,"tiktok.com")&&TT.matcher(path).matches()))return PATH;
  return OK;
 }
 static boolean blocked(String reason){return !(OK.equals(reason)||ALLOW.equals(reason));}
 static final Pattern TRACK=Pattern.compile("(?i)(?:utm_[a-z0-9_]+|gclid|fbclid|dclid|twclid|ttclid|msclkid|igshid|mc_eid|mc_cid|gbraid|wbraid|_ga|_gl)");
 static final Pattern SIGNED=Pattern.compile("(?i)(?:signature|sig|s|token|access_token|auth|policy|code|state|oauth_.*|x-amz-.*|x-goog-.*|expires|key-pair-id)");
 static boolean watch(String page){
  return page!=null&&at(page.toLowerCase(Locale.ROOT),"witanime.site");
 }
 static boolean redirect(String from,String target,boolean gesture,boolean redirected){
  if(!watch(from)||watch(target)||target==null)return false;
  return !(at(target,"challenges.cloudflare.com")&&redirected);
 }
 static boolean riskyResource(String from,String target,String path,String referer,boolean script){
  if(!watch(from)||target==null||path==null)return false;
  if(path.matches("(?i).*/(?:popunder|popup-ads|popads|popcash|ad-loader|adsterra|onclickads|vast-ads|banner-ads|clickunder)(?:[._-][a-z0-9-]+)*\\.js"))return true;
  if(watch(target)||!script||!watch(referer))return false;
  for(String cdn:new String[]{"cdnjs.cloudflare.com","cdn.jsdelivr.net","code.jquery.com","fonts.googleapis.com","www.gstatic.com","challenges.cloudflare.com","ajax.googleapis.com","www.youtube.com","www.google.com","player.vimeo.com","cdn.plyr.io","cdn.jwplayer.com","content.jwplatform.com","unpkg.com"})
   if(at(target,cdn))return false;
  return true;
 }
 static String cleaned(String url){
  try{
   URI u=new URI(url);String q=u.getRawQuery(),h=u.getHost();
   if(q==null||h==null||!"https".equalsIgnoreCase(u.getScheme())||u.getRawUserInfo()!=null)return url;
   StringBuilder kept=new StringBuilder();
   boolean changed=false;
   for(String part:q.split("&",-1)){
    String k=part.split("=",2)[0];
    if(SIGNED.matcher(k).matches())return url;
    if(TRACK.matcher(k).matches()||("si".equals(k)&&(at(h,"youtube.com")||at(h,"youtu.be")))){
      changed=true;continue;
    }
    if(kept.length()>0)kept.append('&');kept.append(part);
   }
   if(!changed)return url;
   int start=url.indexOf('?'),end=start+q.length()+1;
   return url.substring(0,start)+(kept.length()==0?"":"?"+kept)+url.substring(end);
  }catch(Exception ex){return url;}
 }
}
