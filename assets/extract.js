(function(){
 const main=document.querySelector('article')||document.querySelector('main,[role=main]')||document.body;
 if(!main)return '';
 const lines=[];
 let count=0;
 for(const el of Array.from(main.querySelectorAll('h1,h2,h3,h4,p,li,pre,blockquote,tr,figcaption,[itemprop="price"]')).slice(0,1500)){
  if(el.closest('nav,header,footer,form,aside,[hidden],[aria-hidden=true],[contenteditable],dialog')||!el.getClientRects().length)continue;
  if(el.querySelector('p,li,tr,pre'))continue;
  const t=el.innerText.replace(/\s+/g,' ').trim();
  if(!t)continue;
  lines.push(t); count+=t.length+1;
  if(count>=40000)break;
 }
 return lines.join('\n').slice(0,40000);
})()
