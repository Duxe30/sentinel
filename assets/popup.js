(function(){
 if(window.__sentinelClickGuard)return;
 window.__sentinelClickGuard=true;
 function denied(raw){
  try{
   const h=new URL(raw,document.baseURI).hostname.toLowerCase().replace(/\.$/,'');
   return h==='trffk.g2afse.com'||h.endsWith('.trffk.g2afse.com');
  }catch(_){return false}
 }
 function block(e){
  let url;
  if(e.type==='submit')url=(e.submitter&&e.submitter.getAttribute('formaction'))||e.target.action;
  else {
   const link=e.composedPath().find(x=>x.matches&&x.matches('a[href],area[href]'));
   if(link)url=link.getAttribute('href');
  }
  if(url&&denied(url)){e.preventDefault();e.stopImmediatePropagation();}
 }
 for(const name of ['click','auxclick','submit'])window.addEventListener(name,block,true);
})();
