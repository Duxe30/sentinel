package iq.dhergam.saff;
import java.util.*;
class LensTest {
 public static void main(String[] args){
  assert Lens.minus("سعر ٣\nمتوفر\nمتوفر","متوفر\nسعر ٢").equals(Arrays.asList("سعر ٣","متوفر"));
  assert Lens.minus("a\nb","b\na").isEmpty();
  assert Lens.key("https://test.org/x?utm_medium=y&p=2#top").equals("https://test.org/x?p=2");
  assert Lens.sensitive("https://test.org/?%74oken=abc");
  assert !Lens.sensitive("https://test.org/?id=1");
  assert Lens.crosses("x.com","other.x.com");
  assert !Lens.crosses("X.com","x.com");
  assert Lens.rescue("x.net","x.net","cdn.net","cdn.net");
  assert !Lens.rescue("x.net","y.net","cdn.net","cdn.net");
  assert !Lens.rescue("x.net","x.net","cdn.net","other.cdn.net");
  assert !Lens.rescue("x.net","x.net","trffk.g2afse.com","trffk.g2afse.com");
  Meter m=new Meter();assert m.stats()[0]==0;
  for(int i=1;i<=200;i++)m.add(i,true);m.add(1000,false);
  assert Arrays.equals(m.stats(),new long[]{128,1,136,194});
  System.out.println("Lens diff, sensitive queries, host scope, repair exceptions, meter passed");
 }
}
