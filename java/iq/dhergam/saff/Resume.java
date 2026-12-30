package iq.dhergam.saff;
import android.content.*;
import android.net.VpnService;

public final class Resume extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){
  if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())&&!Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()))return;
  if(!Store.prefs(c).getBoolean("resumeShield",false))return;
  try{
   if(VpnService.prepare(c)==null)c.startForegroundService(new Intent(c,Shield.class));
  }catch(RuntimeException ignored){}
 }
}
