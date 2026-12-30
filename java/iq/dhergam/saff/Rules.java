package iq.dhergam.saff;
import java.io.*;
import java.util.*;
import java.net.IDN;
public final class Rules {
 private final Set<String> hosts=new HashSet<>();
 public Rules(String data){for(String h:data.split("[,\\s]+")){String v=valid(h);if(v!=null)hosts.add(v);}}
 public Rules(Reader data)throws IOException{
  try(BufferedReader r=new BufferedReader(data)){
   String h;
   while((h=r.readLine())!=null)if(!h.isEmpty()&&h.charAt(0)!='#'&&h.indexOf('.')>0)hosts.add(h.trim().toLowerCase(Locale.ROOT));
  }
 }
 public static String valid(String h){
  try{
   String v=IDN.toASCII(h.trim(),IDN.USE_STD3_ASCII_RULES).toLowerCase(Locale.ROOT);
   if(v.length()>253||v.indexOf('.')<1||v.endsWith(".")||v.matches("[0-9.]+"))return null;
   return v;
  }catch(Exception e){return null;}
 }
 public int size(){return hosts.size();}
 public boolean blocks(String host){
  if(host==null)return false;
  String h=host.toLowerCase(Locale.ROOT);
  if(h.endsWith("."))h=h.substring(0,h.length()-1);
  for(;;){
   if(hosts.contains(h))return true;
   int i=h.indexOf('.');
   if(i<0)return false;
   h=h.substring(i+1);
  }
 }
}
