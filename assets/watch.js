(function(){
 if(window.__sentinelWatch)return;
 window.__sentinelWatch=true;
 const own=h=>h==='witanime.site'||h.endsWith('.witanime.site');
 if(!own(location.hostname))return;
 const css=document.createElement('style');
 css.textContent=[
  '.adsbygoogle','.adsbox','.adbox','.ad-unit','.ads-container','.ads-wrapper','.ad-wrapper',
  '.ad-slot','.ads-banner','.top-ads','.ad-placement','.banner-ad','.popunder',
  '#floating-ads','#sticky-ad','[id^="adsterra-"]','[data-ad-format]','[data-ad-unit]',
  '[id^="container-ad-"]','iframe[src*="popads."]','[class*="adsbygoogle"]','[id^="div-gpt-"]',
  'a[rel~="sponsored"]','a[href*="adsterra."]','a[href*="highperformanceformat."]',
  'a[href*="profitableratecpm."]','a[href*="onclicka."]','iframe[src*="effectivegatecpm."]',
  '[data-sentinel-removed]'
 ].join(',')+'{display:none!important;visibility:hidden!important;pointer-events:none!important}';
 document.documentElement.appendChild(css);
 function guard(){
  for(const a of document.querySelectorAll('a[href]')){
   let u;try{u=new URL(a.href,location.href)}catch(_){continue}
   if(own(u.hostname))continue;
   if(!/^https?:$/.test(u.protocol)||a.hasAttribute('data-sentinel-removed'))continue;
   if(a.querySelector('video,iframe,button,source')||a.closest('nav,header,footer'))continue;
   const image=a.querySelector('img');
   const r=a.getBoundingClientRect();
   const style=getComputedStyle(a);
   const overlay=(style.position==='fixed'||style.position==='absolute')&&
    (parseInt(style.zIndex,10)>49||Number(style.opacity)<0.1)&&
    r.width>=innerWidth*.48&&r.height>60&&!a.textContent.trim();
   const w=image&&(image.naturalWidth||image.width),h=image&&(image.naturalHeight||image.height);
   const banner=image&&w>=200&&h>=35&&(w/h>2.65||(w===300&&h===250)||(w===336&&h===280)||(w===160&&h===600));
   if(overlay||banner)a.setAttribute('data-sentinel-removed','');
  }
 }
 let token=0;
 function schedule(){if(!token)token=setTimeout(()=>{token=0;guard()},170)}
 new MutationObserver(schedule).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['href','target','src']});
 document.addEventListener('load',schedule,true);guard();
})();
