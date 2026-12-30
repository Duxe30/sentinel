package iq.dhergam.saff;
import java.util.*;
import java.io.*;
import static iq.dhergam.saff.DnsFrame.*;
public class DnsCheck {
 static byte[] ask(String name,int type)throws Exception{
  ByteArrayOutputStream s=new ByteArrayOutputStream();
  byte[] base=new byte[40];base[0]=0x45;base[9]=17;put(base,12,0xc000);put(base,14,0x0201);
  put(base,16,0xc000);put(base,18,0x0235);put(base,20,52341);put(base,22,53);
  put(base,28,0x2052);put(base,30,0x0100);put(base,32,1);s.write(base);
  for(String part:name.split("\\.")){s.write(part.length());s.write(part.getBytes("US-ASCII"));}
  s.write(new byte[]{0,0,(byte)type,0,1});byte[] a=s.toByteArray();
  put(a,2,a.length);put(a,24,a.length-20);return a;
 }
 static void checksum(byte[] r){
  assert sum(r,0,20,0)==0;
  assert sum(r,12,r.length-12,17+r.length-20)==0;
  assert read(r,22)==52341&&read(r,20)==53&&read(r,28)==0x2052;
  assert read(r,12)==0xc000&&read(r,14)==0x0235&&read(r,18)==0x0201;
 }
 public static void main(String[] args)throws Exception{
  for(String n:new String[]{"ads.test","cdn.video.test","www.DOUBLECLICK.net","_https._tcp.example.org"}){
   for(int type:new int[]{1,28,65,16}){
    byte[] packet=ask(n,type);
    DnsFrame f=new DnsFrame(packet,packet.length);
    assert f.host.equals(n.toLowerCase(Locale.ROOT));
    byte[] blocked=f.error(3);
    checksum(blocked);assert read(blocked,30)==0x8183;
    byte[] ok=Arrays.copyOf(f.query,f.query.length+16);put(ok,2,0x8180);put(ok,6,1);
    put(ok,0,0x4321);byte[] out=f.reply(ok);checksum(out);
    assert read(out,30)==0x8180&&read(out,34)==1;
    for(int i=0;i<packet.length;i++){
     try{new DnsFrame(packet,i);throw new AssertionError();}catch(IllegalArgumentException good){}
    }
    for(int i:new int[]{0,6,9,17,22,25,30,32,40}){
     byte[] broken=packet.clone();broken[i]=(byte)0xff;
     try{new DnsFrame(broken,broken.length);throw new AssertionError("bad byte accepted "+i);}catch(IllegalArgumentException good){}
    }
   }
  }
  Random rand=new Random(879);
  for(int i=0;i<100000;i++){
   byte[] a=ask("dns.ad.example.com",1);int k=rand.nextInt(a.length);a[k]=(byte)rand.nextInt(256);
   try{checksum(new DnsFrame(a,a.length).error(3));}catch(IllegalArgumentException expected){}catch(AssertionError address){if(k<12||k>21||k==16||k==17||k==18||k==19){if(k!=28&&k!=29)throw address;}}
  }
  System.out.println("DNS address swap, ID, checksums, errors, lengths, malformed input and 100k mutations passed");
 }
}
