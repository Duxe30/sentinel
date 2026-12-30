package iq.dhergam.saff;
import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import android.system.*;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** A local split route to one virtual resolver. No VPN gateway or remote tunnel. */
public final class Shield extends VpnService {
 private final Decisions decisions=new Decisions();
 static volatile String state="off";
 static volatile long seen;
 static volatile Meter meter=new Meter();
 static volatile boolean up;
 static final String STOP="iq.dhergam.sentinelplus3.STOP";
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final ThreadPoolExecutor workers=new ThreadPoolExecutor(6,6,15,TimeUnit.SECONDS,new ArrayBlockingQueue<Runnable>(96));
 private volatile boolean closing;
 private volatile ParcelFileDescriptor tun;
 private volatile Network link;
 private volatile Filter local;
 private volatile String probe;
 private volatile boolean confirmed;
 private ConnectivityManager cm;
 private FileOutputStream output;
 private SharedPreferences prefs;
 private final SharedPreferences.OnSharedPreferenceChangeListener changed=(p,k)->{
  if("doh".equals(k))meter=new Meter();
  if("allow".equals(k)||"deny".equals(k))local=Gate.user(this);
 };
 private final ConnectivityManager.NetworkCallback netEvents=new ConnectivityManager.NetworkCallback(){
  public void onAvailable(Network n){select();}
  public void onLost(Network n){select();}
  public void onCapabilitiesChanged(Network n,NetworkCapabilities c){select();}
  public void onLinkPropertiesChanged(Network n,LinkProperties p){select();}
 };
 private void select(){
  if(closing)return;
  Network best=null;int score=-1;
  for(Network n:cm.getAllNetworks()){
   NetworkCapabilities c=cm.getNetworkCapabilities(n);
   if(c==null||!c.hasCapability(12)||!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)||c.hasTransport(NetworkCapabilities.TRANSPORT_VPN))continue;
   if(Build.VERSION.SDK_INT>=28&&!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_SUSPENDED))continue;
   int v=(c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)?8:0)+(c.hasTransport(3)?4:c.hasTransport(1)?2:1);
   if(v>score){best=n;score=v;}
  }
  if(!Objects.equals(link,best)){
   link=best;meter=new Meter();
   if(up)verify();
  }
 }
 private void verify(){
  if(closing||!up)return;
  confirmed=false;
  Network n=link;
  if(n==null){state="offline";return;}
  state="check";
  String h="sentinel-"+UUID.randomUUID()+".example.com";
  probe=h;
  handler.postDelayed(()->{
   if(closing||!h.equals(probe)||n!=link)return;
   new Thread(()->{try{InetAddress.getByName(h);}catch(Exception ignored){}}).start();
  },900);
  handler.postDelayed(()->{
   if(!closing&&h.equals(probe)&&n==link&&!confirmed)state="unverified";
  },6500);
 }
 public int onStartCommand(Intent intent,int flags,int id){
  if(intent!=null&&STOP.equals(intent.getAction())){disable();return START_NOT_STICKY;}
  prefs=Store.prefs(this);
  if(!prefs.getBoolean("resumeShield",false)||prepare(this)!=null){disable();return START_NOT_STICKY;}
  if(up||"starting".equals(state))return START_STICKY;
  state="starting";
  boolean en=prefs.getBoolean("en",false);
  try{
   getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("shield","Sentinel Plus",NotificationManager.IMPORTANCE_LOW));
   PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
   PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Shield.class).setAction(STOP),PendingIntent.FLAG_IMMUTABLE);
   Notification notification=new Notification.Builder(this,"shield")
    .setSmallIcon(getApplicationInfo().icon).setContentTitle("Sentinel Plus")
    .setContentText(en?"Local ad filter · tap to check status":"فلتر الجهاز المحلي · اضغط لعرض الحالة")
    .setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,en?"Stop":"إيقاف",stop).build()).build();
   startForeground(15,notification);
   cm=getSystemService(ConnectivityManager.class);
   local=Gate.user(this);prefs.registerOnSharedPreferenceChangeListener(changed);
   cm.registerNetworkCallback(new NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(),netEvents,handler);
   select();
   new Thread(()->{
    try{
     Store.init(this);
     handler.post(()->{
      if(closing)return;
      if(!prefs.getBoolean("resumeShield",false)){disable();return;}
      establishLocal(open);
     });
    }catch(Exception e){handler.post(this::fail);}
   }).start();
   return START_STICKY;
  }catch(Exception e){fail();return START_NOT_STICKY;}
 }
 private void establishLocal(PendingIntent open){
  try{
   Builder b=new Builder().setSession("Sentinel Plus").setMtu(4096).setConfigureIntent(open)
    .addAddress("192.0.2.1",32).addDnsServer(DnsFrame.ADDRESS).addRoute(DnsFrame.ADDRESS,32)
    .allowFamily(OsConstants.AF_INET6).setBlocking(false);
   if(Build.VERSION.SDK_INT>=29)b.setMetered(false);
   tun=b.establish();
   if(tun==null){fail();return;}
   output=new FileOutputStream(tun.getFileDescriptor());
   up=true;meter=new Meter();seen=0;verify();
   new Thread(this::readLoop,"shield-input").start();
  }catch(Exception e){fail();}
 }
 private void readLoop(){
  try{
   FileDescriptor fd=tun.getFileDescriptor();
   StructPollfd entry=new StructPollfd();entry.fd=fd;entry.events=(short)OsConstants.POLLIN;
   StructPollfd[] fds={entry};
   byte[] buf=new byte[4096];
   while(!closing){
    if(Os.poll(fds,1000)==0)continue;
    if(closing)return;
    if((entry.revents&OsConstants.POLLIN)==0)break;
    int size;
    try{size=Os.read(fd,buf,0,buf.length);}catch(ErrnoException e){if(e.errno==OsConstants.EAGAIN)continue;throw e;}
    if(size<=0)break;
    DnsFrame frame;
    try{frame=new DnsFrame(buf,size);}catch(IllegalArgumentException ignored){continue;}
    if(closing)return;
    if(!markReceived())return;
    if(frame.host.equals(probe)){write(frame.error(3));continue;}
    seen++;
    String reason=decisions.get(local,Store.init(this),frame.host);
    if(Filter.blocked(reason)){
     write(frame.error(3));Store.hit(this,frame.host,"device");continue;
    }
    Network target=link;
    if(target==null){write(frame.error(2));continue;}
    try{workers.execute(()->forward(frame,target));}catch(RejectedExecutionException busy){write(frame.error(2));}
   }
  }catch(Exception ignored){}
  if(!closing)handler.post(this::fail);
 }
 // Serialise the final packet with teardown so it cannot restore the "on" label.
 private synchronized boolean markReceived(){
  if(closing)return false;
  if(link!=null){confirmed=true;state="on";}
  return true;
 }
 private synchronized void write(byte[] reply){
  if(!closing)try{output.write(reply);}catch(IOException ignored){}
 }
 private void respond(DnsFrame frame,byte[] answer,Network network){
  if(closing)return;
  if(!network.equals(link)){write(frame.error(2));return;}
  List<String> chain=Answer.chain(frame,answer);
  if((answer[2]&2)!=0){write(frame.error(0x0200));return;}
  Rules rules=Store.init(this);
  Filter filter=local;
  if(Filter.blocked(decisions.get(filter,rules,frame.host))){
   write(frame.error(3));Store.hit(this,frame.host,"device");return;
  }
  String dest=decisions.blockedAlias(filter,rules,frame.host,chain);
  if(dest!=null){
   write(frame.error(3));Store.hit(this,frame.host+" → "+dest,"cname");return;
  }
  write(frame.reply(answer));
 }
 // Android 9 upstream retry only. The TUN itself accepts UDP DNS.
 private byte[] tcpRetry(Network n,InetAddress server,byte[] query)throws IOException{
  try(Socket s=new Socket()){
   if(!protect(s))throw new IOException();
   n.bindSocket(s);s.connect(new InetSocketAddress(server,53),2200);s.setSoTimeout(2200);
   DataOutputStream out=new DataOutputStream(s.getOutputStream());
   out.writeShort(query.length);out.write(query);out.flush();
   DataInputStream in=new DataInputStream(s.getInputStream());
   byte[] reply=new byte[in.readUnsignedShort()];in.readFully(reply);
   if(reply.length<12||DnsFrame.read(reply,0)!=DnsFrame.read(query,0))throw new IOException();
   return reply;
  }
 }
 private byte[] encrypted(Network n,byte[] query)throws IOException {
  // Explicit network binding keeps HTTPS outside the virtual resolver.
  java.net.HttpURLConnection c=(java.net.HttpURLConnection)n.openConnection(new URL("https://cloudflare-dns.com/dns-query"));
  try {
   c.setConnectTimeout(2500);c.setReadTimeout(3000);c.setInstanceFollowRedirects(false);
   c.setUseCaches(false);c.setRequestMethod("POST");c.setDoOutput(true);
   c.setRequestProperty("Accept","application/dns-message");
   c.setRequestProperty("Content-Type","application/dns-message");
   byte[] wire=query.clone();wire[0]=wire[1]=0;
   c.setFixedLengthStreamingMode(wire.length);
   try(OutputStream o=c.getOutputStream()){o.write(wire);}
   if(c.getResponseCode()!=200||c.getContentType()==null||!c.getContentType().startsWith("application/dns-message"))throw new IOException();
   try(InputStream in=c.getInputStream();ByteArrayOutputStream buf=new ByteArrayOutputStream()){
    int r;byte[] chunk=new byte[2048];
    while((r=in.read(chunk))!=-1){if(buf.size()+r>65535)throw new IOException();buf.write(chunk,0,r);}
    return buf.toByteArray();
   }
  }finally{c.disconnect();}
 }
 private void forward(DnsFrame frame,Network net){
  long start=SystemClock.elapsedRealtime();Meter sample=meter;
  boolean ok=false;
  try{ok=sendQuery(frame,net);}finally{sample.add(SystemClock.elapsedRealtime()-start,ok);}
 }
 private boolean sendQuery(DnsFrame frame,Network net){
  if(closing)return false;
  try{
   if(prefs.getBoolean("doh",false)){
    byte[] answer=encrypted(net,frame.query);
    respond(frame,answer,net);return (answer[3]&15)!=2;
   }
   if(Build.VERSION.SDK_INT>=29){
    byte[] answer=Modern.query(net,frame.query);
    respond(frame,answer,net);return (answer[3]&15)!=2;
   }
   LinkProperties lp=cm.getLinkProperties(net);
   if(lp==null||lp.getPrivateDnsServerName()!=null)throw new IOException();
   for(InetAddress server:lp.getDnsServers()){
    try(DatagramSocket sock=new DatagramSocket()){
     if(!protect(sock))continue;
     net.bindSocket(sock);sock.connect(server,53);sock.setSoTimeout(2300);
     sock.send(new DatagramPacket(frame.query,frame.query.length));
     DatagramPacket ans=new DatagramPacket(new byte[4096],4096);
     sock.receive(ans);
     if(ans.getLength()>=12&&DnsFrame.read(ans.getData(),0)==DnsFrame.read(frame.query,0)){
      byte[] reply=Arrays.copyOf(ans.getData(),ans.getLength());
      if((reply[2]&2)!=0)reply=tcpRetry(net,server,frame.query);
      respond(frame,reply,net);return (reply[3]&15)!=2;
     }
    }catch(IOException ignored){}
   }
  }catch(Exception ignored){}
  write(frame.error(2));return false;
 }
 static final class Modern {
  static byte[] query(Network n,byte[] question)throws Exception{
   CompletableFuture<byte[]> result=new CompletableFuture<>();
   CancellationSignal sig=new CancellationSignal();
   DnsResolver.getInstance().rawQuery(n,question,0,Runnable::run,sig,new DnsResolver.Callback<byte[]>(){
    public void onAnswer(byte[] data,int code){result.complete(data);}
    public void onError(DnsResolver.DnsException e){result.completeExceptionally(e);}
   });
   try{return result.get(4500,TimeUnit.MILLISECONDS);}finally{if(!result.isDone())sig.cancel();}
  }
 }
 private void fail(){if(!closing){disable();state="error";}}
 private void disable(){
  Store.prefs(this).edit().putBoolean("resumeShield",false).apply();
  closeTunnel();stopSelf();
 }
 public void onRevoke(){handler.post(()->{if(!closing)disable();});}
 private synchronized void closeTunnel(){
  if(closing)return;closing=true;
  handler.removeCallbacksAndMessages(null);
  if(prefs!=null)prefs.unregisterOnSharedPreferenceChangeListener(changed);
  try{cm.unregisterNetworkCallback(netEvents);}catch(Exception ignored){}
  ParcelFileDescriptor descriptor=tun;
  tun=null;output=null;
  if(descriptor!=null)try{descriptor.close();}catch(IOException ignored){}
  workers.shutdownNow();
  stopForeground(true);
  link=null;probe=null;confirmed=false;
  up=false;state="off";
 }
 public void onDestroy(){closeTunnel();super.onDestroy();}
}
