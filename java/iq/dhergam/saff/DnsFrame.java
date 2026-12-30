package iq.dhergam.saff;
import java.util.Arrays;
import java.util.Locale;

/** IPv4 DNS-only route. No capture or forwarding of application traffic. */
final class DnsFrame {
 static final String ADDRESS="192.0.2.53";
 final byte[] ip,query;
 final String host;
 final int end;
 static int read(byte[] b,int i){return (b[i]&255)*256+(b[i+1]&255);}
 static void put(byte[] b,int i,int n){b[i]=(byte)(n>>>8);b[i+1]=(byte)n;}
 DnsFrame(byte[] packet,int n){
  if(n<45||n>packet.length||(packet[0]&255)!=69||packet[9]!=17||read(packet,2)!=n||
    (read(packet,6)&0x3fff)!=0||read(packet,16)!=0xc000||read(packet,18)!=0x0235||
    read(packet,22)!=53||read(packet,24)!=n-20)throw new IllegalArgumentException();
  ip=Arrays.copyOf(packet,28);query=Arrays.copyOfRange(packet,28,n);
  if((query[2]&0xf8)!=0||read(query,4)!=1||read(query,6)!=0||read(query,8)!=0)throw new IllegalArgumentException();
  StringBuilder name=new StringBuilder();
  int i=12;
  while(i<query.length&&query[i]!=0){
   int len=query[i++]&255;
   if(len>63||i+len>query.length||i+len>266)throw new IllegalArgumentException();
   if(name.length()>0)name.append('.');
   for(int j=0;j<len;j++){
    int c=query[i++]&255;
    if(c<=32||c>=127||c=='.')throw new IllegalArgumentException();
    name.append((char)c);
   }
  }
  end=i+5;
  if(end>query.length)throw new IllegalArgumentException();
  host=name.toString().toLowerCase(Locale.ROOT);
 }
 byte[] error(int code){
  byte[] out=Arrays.copyOf(query,end);
  put(out,2,0x8080|(read(query,2)&0x0110)|code);
  Arrays.fill(out,6,12,(byte)0);
  return reply(out);
 }
 static int sum(byte[] buf,int offset,int len,int total){
  for(int i=offset;i<offset+len;i+=2)total+=((buf[i]&255)<<8)+(i+1<offset+len?buf[i+1]&255:0);
  while((total>>>16)!=0)total=(total&65535)+(total>>>16);
  return total^65535;
 }
 byte[] reply(byte[] answer){
  if(answer.length<12||(answer[2]&128)==0)return error(2);
  if(answer.length>4068)return error(0x0200);
  int length=28+answer.length;
  byte[] out=new byte[length];
  out[0]=0x45;put(out,2,length);out[8]=64;out[9]=17;
  System.arraycopy(ip,16,out,12,4);System.arraycopy(ip,12,out,16,4);
  put(out,10,sum(out,0,20,0));
  put(out,20,53);put(out,22,read(ip,20));put(out,24,length-20);
  System.arraycopy(answer,0,out,28,answer.length);
  put(out,28,read(query,0));
  int udp=sum(out,12,length-12,17+length-20);
  put(out,26,udp==0?65535:udp);
  return out;
 }
}
