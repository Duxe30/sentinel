package iq.dhergam.saff;
import java.net.*;
final class Address {
 static boolean safe(String s){
  if(s==null||s.length()>8192)return false;
  try{
   URI u=new URI(s);
   return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getRawUserInfo()==null&&u.getPort()<=65535;
  }catch(Exception ex){return false;}
 }
 static String resolve(String raw,boolean search){
  if(raw==null)return null;
  String q=raw.trim();
  if(q.length()==0||q.length()>8192)return null;
  if(q.regionMatches(true,0,"http://",0,7))q="https://"+q.substring(7);
  if(safe(q))return q;
  if(!search||q.contains("://")||q.matches("(?is)^[a-z][a-z0-9+.-]*:.*"))return null;
  if(q.contains(".")&&!q.contains(" "))return safe("https://"+q)?"https://"+q:null;
  try{
   String s="https://duckduckgo.com/?q="+URLEncoder.encode(q,"UTF-8");
   return safe(s)?s:null;
  }catch(Exception e){return null;}
 }
}
