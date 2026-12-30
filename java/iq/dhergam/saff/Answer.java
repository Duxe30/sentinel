package iq.dhergam.saff;
import java.util.*;
import static iq.dhergam.saff.DnsFrame.read;

/** Parse only owner names and IN CNAME data. Ignore unrelated records for policy. */
final class Answer {
 private final byte[] b;
 private int pos=12;
 private Answer(byte[] bytes){ b=bytes; }
 private void require(boolean valid){if(!valid)throw new IllegalArgumentException("Invalid DNS reply");}
 private int word(){require(pos+2<=b.length);pos+=2;return read(b,pos-2);}
 private String name(){
  int i=pos,back=-1,hops=0;
  StringBuilder out=new StringBuilder();
  while(true){
   require(i<b.length);
   int n=b[i++]&255;
   if(n==0)break;
   if((n&192)==192){
    require(i<b.length&&++hops<=32);
    int target=((n&63)<<8)|(b[i++]&255);
    require(target>=12&&target<i-2);
    if(back<0)back=i;
    i=target;continue;
   }
   require(n<=63&&i+n<=b.length);
   if(out.length()>0)out.append('.');
   require(out.length()+n<=253);
   while(n-->0){
    int c=b[i++]&255;
    require(c>32&&c<127&&c!=46);
    out.append((char)c);
   }
  }
  pos=back<0?i:back;
  return out.toString().toLowerCase(Locale.ROOT);
 }
 static List<String> chain(DnsFrame q,byte[] data){return new Answer(data).parse(q);}
 private List<String> parse(DnsFrame q){
  require(b.length>=12&&b.length<=65535&&(b[2]&0xf8)==128&&read(b,4)==1);
  require(name().equals(q.host)&&word()==read(q.query,q.end-4)&&word()==read(q.query,q.end-2));
  if((b[2]&2)!=0)return Collections.emptyList();
  int answers=read(b,6),count=answers+read(b,8)+read(b,10);
  require(count<=(b.length-pos)/11);
  Map<String,String> aliases=new HashMap<>();
  for(int j=0;j<count;j++){
   String owner=name();
   int type=word(),cl=word();
   pos+=4;
   int size=word(),end=pos+size;
   require(end<=b.length);
   if(j<answers&&type==5&&cl==1){
    String dest=name(),prev=aliases.put(owner,dest);
    require(pos==end&&(prev==null||prev.equals(dest)));
   }
   if(cl==1&&(type==1||type==28))require(size==(type==1?4:16));
   pos=end;
  }
  require(pos==b.length);
  List<String> path=new ArrayList<>();
  String h=q.host;
  while(aliases.containsKey(h)){
   h=aliases.get(h);
   require(path.size()<32&&!h.equals(q.host)&&!path.contains(h));
   path.add(h);
  }
  return path;
 }
}
