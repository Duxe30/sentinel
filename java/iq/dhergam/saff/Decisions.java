package iq.dhergam.saff;
import java.util.*;
/** Cache classifications only, never raw DNS answers, IPs or TTLs. */
final class Decisions {
 private Filter filter;
 private Rules rules;
 private final LinkedHashMap<String,String> map=new LinkedHashMap<String,String>(256,.75f,true){
  protected boolean removeEldestEntry(Map.Entry<String,String> e){return size()>4096;}
 };
 synchronized String get(Filter f, Rules r,String host){
  if(f!=filter||r!=rules){map.clear();filter=f;rules=r;}
  String value=map.get(host);
  if(value==null){value=f.decide("",host,null,false,true,r);map.put(host,value);}
  return value;
 }
 String blockedAlias(Filter f,Rules r,String host,List<String> chain){
  if(Filter.ALLOW.equals(get(f,r,host)))return null;
  for(String h:chain)if(Filter.blocked(get(f,r,h)))return h;
  return null;
 }
}
