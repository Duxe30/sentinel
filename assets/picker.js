(function(){
 if(window.__removeMode)window.__removeMode();
 const sheet=document.createElement('style');
 sheet.textContent='iframe,object,embed{pointer-events:none!important}';
 document.documentElement.appendChild(sheet);
 const events=['pointerdown','pointerup','mousedown','mouseup','click'];
 const cover=document.createElement('div');
 cover.style.cssText='position:fixed;inset:0;top:0;bottom:0;left:0;right:0;z-index:2147483647;background:#12223620;cursor:crosshair';
 document.documentElement.appendChild(cover);
 function clear(){
  for(const e of events)window.removeEventListener(e,choose,true);
  sheet.remove();cover.remove();window.__removeMode=null;clearTimeout(timer)
 }
 function choose(e){
  e.stopImmediatePropagation();e.preventDefault();
  if(e.type!=='click')return;
  clear();
  let el=document.elementFromPoint(e.clientX,e.clientY);
  if(!el||el===document.body||el===document.documentElement)return;
  el=el.closest('a,iframe,[data-ad-slot],.ads,.ad-banner')||el;
  if(el.matches('video,main,article,form,header,nav')||el.querySelector('video,form'))return;
  const display=el.style.getPropertyValue('display'),priority=el.style.getPropertyPriority('display');
  el.style.setProperty('display','none','important');
  const undo=document.createElement('button');undo.textContent='↶  Undo  ·  تراجع';
  undo.style.cssText='position:fixed;bottom:25px;left:20px;z-index:2147483647;padding:13px 25px;border:none;border-radius:25px;color:#082429;background:#66efd1;font-size:16px';
  undo.onclick=function(e){e.preventDefault();e.stopPropagation();el.style.setProperty('display',display,priority);undo.remove()};
  document.documentElement.appendChild(undo);setTimeout(()=>undo.remove(),7000)
 }
 for(const e of events)window.addEventListener(e,choose,true);
 const timer=setTimeout(clear,12000);
 window.__removeMode=clear
})()
