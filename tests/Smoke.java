package iq.dhergam.saff;
import java.io.*;
class Smoke{
 public static void main(String[]args)throws Exception{
  Rules r=new Rules(new FileReader("assets/pro.txt"));
  Filter f=new Filter("allowed.invalid","","doubleclick.net",true);
  int count=0;
  String[] names={"video.example.com","a.doubleclick.net","media.example.com","pagead2.googlesyndication.com"};
  byte[][] fixtures=new byte[4][];
  for(int i=0;i<4;i++)fixtures[i]=DnsCheck.ask(names[i],1);
  long t=System.nanoTime();
  for(int i=0;i<100000;i++){
   byte[] fixture=fixtures[i%4];
   DnsFrame frame=new DnsFrame(fixture,fixture.length);
   String reason=f.decide("",frame.host,null,false,true,r);
   boolean deny=Filter.blocked(reason);
   if(deny!=(i%2==1))throw new AssertionError(frame.host);
   if(deny){DnsCheck.checksum(frame.error(3));count++;}
  }
  System.out.println("Mixed packets: "+count+" blocked and "+(100000-count)+" allowed by decision layer, desktop JVM time in ms "+(System.nanoTime()-t)/1000000);
 }
}
