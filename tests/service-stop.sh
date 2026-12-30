#!/bin/bash
# JVM regression test for explicit shutdown with mocked Android effects.
set -eu
cd "${1:-$(dirname "$0")/..}"
: "${JAR:=$ANDROID_HOME/platforms/android-35/android.jar}"
D=$(mktemp -d)
trap 'rm -rf "$D"' EXIT
mkdir -p "$D"/{api,classes,guard}
if [ -n "${ECJ:-}" ]; then compiler=(java -jar "$ECJ" -1.8 -nowarn); else compiler=(javac -source 8 -target 8); fi
"${compiler[@]}" -encoding UTF-8 -classpath "$JAR" -d "$D/classes" java/iq/dhergam/saff/*.java
# Use Android doubles for system effects. Load the actual Shield.onStartCommand and teardown code.
cat > "$D/api/Context.java" <<'JAVA'
package android.content;
import java.lang.reflect.Proxy;
public class Context {
 public boolean resume=true;
 public SharedPreferences getSharedPreferences(String name,int mode){
  ClassLoader l=getClass().getClassLoader();
  Object editor=Proxy.newProxyInstance(l,new Class[]{SharedPreferences.Editor.class},(p,m,a)->{
    if(m.getName().equals("putBoolean")&&a[0].equals("resumeShield"))resume=(boolean)a[1];
    return p;
  });
  return (SharedPreferences)Proxy.newProxyInstance(l,new Class[]{SharedPreferences.class},(p,m,a)->editor);
 }
}
JAVA
cat > "$D/api/Intent.java" <<'JAVA'
package android.content;
public class Intent {public String action; public String getAction(){return action;}}
JAVA
cat > "$D/api/VpnService.java" <<'JAVA'
package android.net;
public class VpnService extends android.content.Context {
 public boolean stopped,removed;
 public void stopSelf(){stopped=true;}
 public void stopForeground(boolean x){removed=x;}
 public void onDestroy(){}
}
JAVA
cat > "$D/api/ConnectivityManager.java" <<'JAVA'
package android.net;
public class ConnectivityManager {
 public static class NetworkCallback {}
 public void unregisterNetworkCallback(NetworkCallback cb){}
}
JAVA
cat > "$D/api/Looper.java" <<'JAVA'
package android.os;
public class Looper {public static Looper getMainLooper(){return null;}}
JAVA
cat > "$D/api/Handler.java" <<'JAVA'
package android.os;
public class Handler {
 public Handler(Looper l){}
 public void removeCallbacksAndMessages(Object unused){}
 public boolean post(Runnable r){r.run();return true;}
}
JAVA
cat > "$D/api/ParcelFileDescriptor.java" <<'JAVA'
package android.os;
public class ParcelFileDescriptor {public int closes; public void close() throws java.io.IOException {closes++;}}
JAVA
cat > "$D/api/Check.java" <<'JAVA'
package iq.dhergam.saff;
import android.os.ParcelFileDescriptor;
import android.content.Intent;
import java.lang.reflect.*;
public class Check {
 public static void main(String[] args) throws Exception{
  Field tun=Shield.class.getDeclaredField("tun"); tun.setAccessible(true);
  Method packet=Shield.class.getDeclaredMethod("markReceived");packet.setAccessible(true);
  for(String state:new String[]{"on","starting","offline","check","unverified"}){
   Shield service=new Shield();Shield.state=state;
   boolean opened=Shield.up=!state.equals("starting");
   ParcelFileDescriptor fd=new ParcelFileDescriptor();
   if(opened)tun.set(service,fd);
   Intent stop=new Intent();stop.action=Shield.STOP;
   for(int i=0;i<2;i++) {
    service.onStartCommand(stop,0,i);
    assert service.stopped && service.removed && !service.resume;
    assert fd.closes==(opened?1:0) && tun.get(service)==null;
    assert !(boolean)packet.invoke(service);
    assert !Shield.up && "off".equals(Shield.state);
   }
   service.onDestroy();
  }
  System.out.println("Shield STOP passed: 5 states, duplicate stop, late packet, tunnel close, resume disabled, notification removed (JVM Android doubles)");
 }
}
JAVA
"${compiler[@]}" -classpath "$D/classes:$JAR" -d "$D/guard" "$D"/api/*.java
java -ea -cp "$D/guard:$D/classes:$JAR" iq.dhergam.saff.Check
