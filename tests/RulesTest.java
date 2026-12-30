package iq.dhergam.saff;
import java.io.*;
public class RulesTest{
 public static void main(String[] args)throws Exception{
  Rules rules=new Rules("  ads.test,EXAMPLE.ORG\nمثال.العراق");
  assert rules.size()==3;
  assert rules.blocks("ADs.test.");
  assert rules.blocks("track.ads.TEST");
  assert rules.blocks("www.example.org");
  assert !rules.blocks("safeads.test");
  assert !rules.blocks("ads.test.evil.org");
  assert !rules.blocks(null);
  assert rules.blocks(Rules.valid("مثال.العراق"));
  assert Rules.valid("https://evil.test/a")==null;
  assert Rules.valid("127.0.0.1")==null;
  assert Rules.valid("com")==null;
  assert Rules.valid("bad..ads.test")==null;
  Rules bundle=new Rules(new InputStreamReader(new FileInputStream("assets/light.txt"),"UTF-8"));
  assert bundle.size()==91535;
  assert bundle.blocks("pagead2.googlesyndication.com");
  assert !bundle.blocks("www.youtube.com");
  assert !bundle.blocks("www.tiktok.com");
  assert !bundle.blocks("example.org");
  System.out.println("All 17 rule checks passed. "+bundle.size()+" unique bundled domains.");
 }
}
