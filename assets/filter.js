(function(){
 if(window.__sentinelPlus)return;
 window.__sentinelPlus=true;
 const host=location.hostname;
 const yt=/(^|\.)youtube\.com$/.test(host), tt=/(^|\.)tiktok\.com$/.test(host);
 const style=document.createElement('style');
 let css='ins.adsbygoogle,iframe[src*="doubleclick.net/"],[id^="div-gpt-ad-"],[data-ad-slot],.ad-banner,.advertisement,.ad-container[data-ad-unit],.outbrain_widget,.OUTBRAIN,[id^="taboola-"],[data-ad-client^="ca-pub-"]';
 if(yt)css+=',ytd-ad-slot-renderer,ytm-promoted-sparkles-web-renderer,ytm-ad-slot-renderer,ytd-promoted-video-renderer,ytd-display-ad-renderer,.ytp-ad-overlay-container,#masthead-ad,ytd-in-feed-ad-layout-renderer,ytm-promoted-video-renderer,ytd-companion-slot-renderer,ytm-companion-slot-renderer,ytd-action-companion-ad-renderer';
 if(tt)css+=',[data-e2e="ad-container"],[data-e2e="feed-ad"]';
 style.textContent=css+'{display:none!important}';
 document.documentElement.appendChild(style);
 if(!yt&&!tt)return;
 let pending=0;
 const hidden=new WeakMap();
 function check(){
  pending=0;if(document.hidden)return;
  if(yt){
   const player=document.querySelector('.html5-video-player.ad-showing,.html5-video-player.ad-interrupting');
   if(!player)return;
   const b=player.querySelector('button.ytp-ad-skip-button-modern,button.ytp-skip-ad-button,button.ytp-ad-skip-button,.ytp-skip-ad-button button,button.ytp-skip-ad-button-modern');
   if(b&&b.offsetWidth&&b.offsetHeight&&!b.disabled&&b.getAttribute('aria-disabled')!=='true'&&getComputedStyle(b).visibility==='visible'&&Date.now()-(hidden.get(b)||0)>1200){hidden.set(b,Date.now());b.click()}
  } else {
   for(const tag of document.querySelectorAll('[data-e2e="video-sponsor"],[data-e2e="ad-label"]')){
    const item=tag.closest('article,[data-e2e="recommend-list-item-container"]');
    if(item){
     const v=item.querySelector('video'); if(v&&!v.paused)v.pause();
     if(item.style.display!=='none'){hidden.set(item,item.style.display);item.setAttribute('data-sentinel-ad','');item.style.display='none'}
    }
   }
   for(const item of document.querySelectorAll('[data-sentinel-ad]')){
    if(hidden.has(item)&&!item.querySelector('[data-e2e="video-sponsor"],[data-e2e="ad-label"]')){
     item.style.display=hidden.get(item);hidden.delete(item);item.removeAttribute('data-sentinel-ad')
    }
   }
  }
 }
 function schedule(){if(!pending&&!document.hidden)pending=setTimeout(check,260)}
 new MutationObserver(schedule).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class','disabled','aria-disabled','data-e2e']});
 document.addEventListener('visibilitychange',schedule);document.addEventListener('playing',schedule,true);schedule()
})();
