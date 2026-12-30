package iq.dhergam.saff;
import java.util.*;
import java.net.URI;

final class Lens {
 static String key(String url) {
  if(!Address.safe(url))return "";
  String clean=Filter.cleaned(url);
  return clean.split("#",2)[0];
 }
 static boolean sensitive(String url){
  if(!Address.safe(url))return true;
  String query=URI.create(url).getQuery();
  if(query!=null)for(String part:query.split("&"))
   if(Filter.SIGNED.matcher(part.split("=",2)[0]).matches())return true;
  return false;
 }
 // Multiset difference ignores reordering but preserves repeat counts.
 static List<String> minus(String next,String before){
  Map<String,Integer> old=new HashMap<>();
  for(String line:before.split("\n"))old.put(line,old.getOrDefault(line,0)+1);
  List<String> diff=new ArrayList<>();
  for(String line:next.split("\n")){
   int n=old.getOrDefault(line,0);
   if(n>0)old.put(line,n-1);
   else if(!line.trim().isEmpty())diff.add(line);
  }
  return diff;
 }
 static boolean crosses(String from,String to){
  return from!=null&&!from.isEmpty()&&to!=null&&!from.equalsIgnoreCase(to);
 }
 static boolean rescue(String owner,String current,String exception,String target){
  return !owner.isEmpty()&&owner.equalsIgnoreCase(current)&&!exception.isEmpty()
    &&exception.equalsIgnoreCase(target)&&!Popup.denied(target);
 }
}
