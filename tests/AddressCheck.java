package iq.dhergam.saff;
public class AddressCheck {
 public static void main(String[] args){
  for(String s:new String[]{"javascript:alert(1)","file:///x","data:text/html,x","https://abc@target.test","intent://x","https://host:88888","https://host\\@bad","https://bad\n.test",""})assert Address.resolve(s,true)==null:s;
  assert Address.resolve("http://example.com/x",false).equals("https://example.com/x");
  assert Address.resolve("example.com",false)==null;
  assert Address.resolve("example.com",true).equals("https://example.com");
  assert Address.resolve("شبكات الحاسوب",true).startsWith("https://duckduckgo.com/?q=%");
  System.out.println("Address checks passed");
 }
}
