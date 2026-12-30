package iq.dhergam.saff;
import java.util.Arrays;

final class Meter {
 private final long[] window=new long[128];
 private int slot,size,errors;
 synchronized void add(long ms,boolean ok){
  if(!ok){errors++;return;}
  window[slot]=ms;
  slot=(slot+1)%window.length;
  size=Math.min(size+1,window.length);
 }
 synchronized long[] stats(){
  long[] a=Arrays.copyOf(window,size);Arrays.sort(a);
  return new long[]{size,errors,size==0?0:a[(size-1)/2],size==0?0:a[(size*95-1)/100]};
 }
}
