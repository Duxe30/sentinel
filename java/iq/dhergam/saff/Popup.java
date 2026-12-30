package iq.dhergam.saff;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Admission is based on WebView's gesture flag, then on the destination.
 * Never apply an opener's allow-list exemption to a different host. */
final class Popup {
 private static final Rules hosts=new Rules("trffk.g2afse.com");
 private static final Pattern LANDING=Pattern.compile(
  "^/(?:popunder|popads|clickunder|adclick|adserver/(?:click|redirect)|pagead/aclk)(?:[./].*)?$");
 static boolean denied(String host){return hosts.blocks(host);}
 static boolean requested(boolean gesture,boolean foreground,boolean busy,int count){
  return gesture&&foreground&&!busy&&count<8;
 }
 static boolean blank(String url){
  return "about:blank".equalsIgnoreCase(url);
 }
 static boolean blocked(String url,Filter filter,Rules list){
  if(!Address.safe(url))return true;
  URI uri=URI.create(url);
  String h=uri.getHost().toLowerCase(Locale.ROOT);
  if(denied(h))return true;
  if(filter.allow.blocks(h))return false;
  if(filter.deny.blocks(h)||filter.extra.blocks(h)||(list!=null&&list.blocks(h)))return true;
  String path=uri.getPath();
  if(path==null||!filter.paths)return false;
  path=path.toLowerCase(Locale.ROOT);
  if(LANDING.matcher(path).matches())return true;
  if((h.equals("google.com")||h.endsWith(".google.com"))&&path.equals("/aclk"))return true;
  return Filter.blocked(filter.decide("",h,path,false,true,list==null?EMPTY:list));
 }
 private static final Rules EMPTY=new Rules("");
}
