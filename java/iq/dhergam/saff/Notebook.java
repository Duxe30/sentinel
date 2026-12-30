package iq.dhergam.saff;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.text.DateFormat;

final class Notebook {
 final Browse a;
 final SharedPreferences shelf;
 Notebook(Browse owner){a=owner;shelf=owner.getSharedPreferences("library",0);}
 String t(String ar,String en){return a.t(ar,en);}
 JSONArray all(){
  try{return new JSONArray(shelf.getString("snapshots","[]"));}catch(Exception e){return new JSONArray();}
 }
 int find(JSONArray list,String key){
  for(int i=0;i<list.length();i++)if(key.equals(list.optJSONObject(i).optString("url")))return i;
  return -1;
 }
 void save(String url,String title,String body){
  if(Lens.sensitive(url)){a.note(t("الرابط يتضمن رمز وصول، لن يُحفظ","Sensitive URL excluded"));return;}
  JSONArray entries=all();int old=find(entries,url);
  if(old<0&&entries.length()>=25){a.note(t("احذف نسخة أولاً، الحد ٢٥","Remove a snapshot first · limit 25"));return;}
  try{
   if(old>=0)entries.remove(old);
   entries.put(new JSONObject().put("url",url).put("title",title).put("text",body).put("time",System.currentTimeMillis()));
   shelf.edit().putString("snapshots",entries.toString()).putInt("count",entries.length()).apply();
   a.note(t("انحفظت نسخة نصية على الجهاز","Text saved on this device"));
  }catch(Exception ignored){a.note(t("تعذر الحفظ","Save failed"));}
 }
 String when(JSONObject item){return DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(item.optLong("time")));}
 void shelf(){
  JSONArray entries=all();
  if(entries.length()==0){a.note(t("افتح مقالة واضغط ◈ ثم احفظ النص","Open an article and tap ◈ to save text"));return;}
  String[] names=new String[entries.length()];
  for(int k=0;k<names.length;k++){
   JSONObject item=entries.optJSONObject(names.length-1-k);
   names[k]=item.optString("title")+"\n"+when(item);
  }
  new AlertDialog.Builder(a).setTitle(t("مكتبتي دون إنترنت","Offline library")).setItems(names,(d,i)->{
   int index=names.length-1-i;JSONObject item=entries.optJSONObject(index);
   String url=item.optString("url");
   AlertDialog.Builder view=reader(item.optString("title"),item.optString("text"),when(item));
   view.setPositiveButton(t("فتح المصدر","Open source"),(x,k)->a.open(url))
    .setNegativeButton(t("حذف","Delete"),(x,k)->new AlertDialog.Builder(a).setMessage(t("حذف النسخة المحلية؟","Delete local copy?"))
      .setPositiveButton(android.R.string.ok,(y,j)->{entries.remove(index);shelf.edit().putString("snapshots",entries.toString()).putInt("count",entries.length()).apply();}).setNegativeButton(android.R.string.cancel,null).show())
    .setNeutralButton(t("إغلاق","Close"),null).show();
  }).show();
 }
 AlertDialog.Builder reader(String title,String body,String meta){
  ScrollView scroll=new ScrollView(a);scroll.setBackgroundColor(a.bg);
  LinearLayout col=new LinearLayout(a);col.setOrientation(LinearLayout.VERTICAL);int p=a.dp(21);
  col.setPadding(p,p,p,p);scroll.addView(col);
  TextView label=a.text(meta,13,a.mint);label.setGravity(Gravity.START);col.addView(label);
  TextView h=a.text(title,22,Color.WHITE);h.setTypeface(Typeface.DEFAULT_BOLD);h.setGravity(Gravity.START);h.setPadding(0,p,0,p);col.addView(h);
  TextView text=a.text(body,18,0xffe1e9f3);text.setTextIsSelectable(true);text.setGravity(Gravity.START);
  text.setLineSpacing(a.dp(5),1.08f);col.addView(text);
  return new AlertDialog.Builder(a).setView(scroll);
 }
 void capture(){
  Browse.Tab tab=a.current;
  if(tab.web==null){shelf();return;}
  String raw=tab.web.getUrl();if(!Address.safe(raw))return;
  String url=Lens.key(raw);
  tab.web.evaluateJavascript(Store.asset(a,"extract.js"),result->{
   if(a.isDestroyed()||tab.disposed||a.current!=tab||!raw.equals(tab.web.getUrl()))return;
   String body="";
   try{Object value=new JSONTokener(result).nextValue();if(value instanceof String)body=(String)value;}catch(Exception ignored){}
   if(body.trim().isEmpty()){a.note(t("ما لقيت نص قابل للقراءة","No readable paragraphs here"));return;}
   String title=tab.web.getTitle();if(title==null||title.isEmpty())title=tab.host;
   present(url,title.substring(0,Math.min(120,title.length())),body.substring(0,Math.min(40000,body.length())),tab.host);
  });
 }
 void present(String url,String title,String body,String host){
  JSONArray list=all();int index=find(list,url);
  String meta=host+"   ·   "+body.length()+t(" حرف"," characters")+(body.length()==40000?t(" • نص مقطوع"," • clipped"):"");
  AlertDialog.Builder dialog=reader(title,body,meta);
  dialog.setPositiveButton(index<0?t("حفظ دون نت","Save offline"):t("تحديث النسخة","Replace"),(d,k)->confirm(url,title,body));
  if(index>=0){
   JSONObject old=list.optJSONObject(index);
   dialog.setNeutralButton(t("شنو تغيّر؟","Changes"),(d,k)->{
    List<String> added=Lens.minus(body,old.optString("text")),removed=Lens.minus(old.optString("text"),body);
    String diff=added.isEmpty()&&removed.isEmpty()?t("الفقرات نفسها، بغض النظر عن ترتيبها.","Same paragraphs, ignoring order."):
     t("جديد أو معدّل","New or changed")+"  +"+added.size()+"\n\n"+String.join("\n\n",added)+"\n\n"+t("اختفى أو تبدّل","Removed or replaced")+"  −"+removed.size()+"\n\n"+String.join("\n\n",removed);
    reader(title,diff,t("مقارنة بنسخة ","Compared to ")+when(old)).setPositiveButton(t("تحديث النسخة","Replace"),(x,j)->confirm(url,title,body)).setNegativeButton(t("احتفظ بالقديمة","Keep old"),null).show();
   });
  }
  dialog.setNegativeButton(t("إغلاق","Close"),null).show();
 }
 void confirm(String url,String title,String body){
  new AlertDialog.Builder(a).setMessage(t("ينحفظ النص والرابط محلياً بدل أي نسخة سابقة. تجنب الصفحات الخاصة.\n","Store text and URL locally, replacing any earlier copy. Avoid private pages.\n")+url)
   .setPositiveButton(t("حفظ","Save"),(d,k)->save(url,title,body)).setNegativeButton(android.R.string.cancel,null).show();
 }
}
