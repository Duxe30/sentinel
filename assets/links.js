(function(){
 const out=[],seen=new Set();
 for(let i=0;i<Math.min(1500,document.links.length);i++){
  const a=document.links[i];
  if(!a.getClientRects().length||a.closest('[hidden],[aria-hidden=true]'))continue;
  const u=a.href;
  if(typeof u!=='string'||!u.startsWith('https://')||u.length>2048||seen.has(u)||u===location.href)continue;
  const label=(a.innerText||a.getAttribute('aria-label')||a.title||(a.querySelector('img')||{}).alt||'').replace(/\s+/g,' ').trim().slice(0,90);
  if(!label)continue;
  seen.add(u);out.push([label,u]);
  if(out.length>=120)break;
 }
 return out;
})()
