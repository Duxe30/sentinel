package iq.dhergam.saff;
import java.io.*;
import java.util.*;
import static iq.dhergam.saff.DnsFrame.put;
public class AliasCheck {
 static void alias(DataOutputStream d,int owner,String label,int suffix)throws Exception{
  d.writeShort(0xc000|owner);d.writeShort(5);d.writeShort(1);d.writeInt(90);
  d.writeShort(label.length()+3);d.writeByte(label.length());d.writeBytes(label);d.writeShort(0xc000|suffix);
 }
 static void bad(DnsFrame q,byte[] b){
  try{Answer.chain(q,b);throw new AssertionError("accepted invalid answer");}catch(IllegalArgumentException ok){}
 }
 public static void main(String[] args)throws Exception{
  byte[] packet=DnsCheck.ask("news.test",1);
  DnsFrame q=new DnsFrame(packet,packet.length);
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  DataOutputStream d=new DataOutputStream(buf);
  d.write(q.query);int start=buf.size();
  alias(d,12,"cdn",17);alias(d,start+12,"Ads",17);
  byte[] b=buf.toByteArray();put(b,2,0x8180);put(b,6,2);
  List<String> chain=Answer.chain(q,b);
  assert chain.equals(Arrays.asList("cdn.test","ads.test"));
  Decisions cache=new Decisions();
  Filter f=new Filter("","","",false);
  Rules db=new Rules("ads.test");
  assert "ads.test".equals(cache.blockedAlias(f,db,q.host,chain));
  assert cache.blockedAlias(new Filter("news.test","","",false),db,q.host,chain)==null;
  assert cache.blockedAlias(new Filter("ads.test","","",false),db,q.host,chain)==null;
  assert cache.blockedAlias(f,new Rules("other.test"),q.host,chain)==null;
  assert cache.blockedAlias(f,db,q.host,chain)!=null;
  for(int i=0;i<b.length;i++)bad(q,Arrays.copyOf(b,i));
  byte[] x=b.clone();x[13]='x';bad(q,x);
  x=b.clone();x[q.end-3]=28;bad(q,x);
  x=b.clone();put(x,start,0xc000|start);bad(q,x);
  x=b.clone();put(x,start+10,1);bad(q,x);
  x=b.clone();put(x,start+18,0xc000|17);assert Answer.chain(q,x).equals(Arrays.asList("cdn.test"));
  x=b.clone();put(x,6,1);put(x,10,1);assert Answer.chain(q,x).size()==1;
  buf.reset();d.write(q.query);alias(d,12,"news",17);x=buf.toByteArray();put(x,2,0x8180);put(x,6,1);bad(q,x);
  Random random=new Random(42);
  for(int i=0;i<20000;i++){x=b.clone();x[random.nextInt(x.length)]=(byte)random.nextInt();try{Answer.chain(q,x);}catch(IllegalArgumentException expected){}}
  System.out.println("Alias chains, exceptions, policy reload, malformed packets and 20000 mutations passed.");
 }
}
