package iq.dhergam.saff;
import java.net.URI;
public class PopupCheck {
 public static void main(String[] args) throws Exception{
  for(String h:new String[]{"trffk.g2afse.com","TRFFK.G2AFSE.COM.","x.trffk.g2afse.com"})
   for(String path:new String[]{"/click?pid=8887&offer_id=10530","/click?pid=123","/other"})
    assert Popup.denied(new URI("https://"+h+path).getHost());
  for(String h:new String[]{"nottrffk.g2afse.com","trffk.g2afse.com.example.org","example.com",null})assert !Popup.denied(h);
  assert Popup.requested(true,true,false,7);
  assert !Popup.requested(false,true,false,2);
  assert !Popup.requested(true,false,false,2);
  assert !Popup.requested(true,true,true,2);
  assert !Popup.requested(true,true,false,8);
  assert Popup.blank("about:blank");
  Filter f=new Filter("trusted.example","custom.example","doubleclick.net",true);
  Rules rules=new Rules("tracker.example trusted.example");
  for(String url:new String[]{"https://visit.invalid/sentinel-test","https://example.org/visit?utm_medium=web",
     "https://example.org/click?id=222","https://trusted.example/","https://notdoubleclick.net/",
     "https://test.invalid/ads-information","https://example.com/مرحبا"})
   assert !Popup.blocked(url,f,rules):url;
  for(String url:new String[]{"https://trffk.g2afse.com/click?pid=8887","https://a.doubleclick.net/visit",
     "https://tracker.example/","https://custom.example/","https://visit.invalid/adserver/click",
     "https://visit.invalid/%61dserver/click","https://test.invalid/pagead/ads","https://google.com/aclk?test=1",
     "javascript:alert(1)","intent://bad","file:///secret","data:text/html,evil","https://test.com@bad.org/",
     "about:blank","https://ad.tracker.example./"})assert Popup.blocked(url,f,rules):url;
  for(String file:new String[]{"light","pro"}){
   Rules list=new Rules(new java.io.FileReader("assets/"+file+".txt"));
   assert !Popup.blocked("https://visit.invalid/sentinel-test",f,list);
   assert Popup.blocked("https://pagead2.googlesyndication.com/pagead/x",f,list);
   assert !Popup.blocked("https://example.org/visit",f,list);
  }
  System.out.println("Window gesture, foreground, tab limit, HTTPS, blocked hosts, paths, allow rules, LIGHT and PRO passed.");
 }
}
