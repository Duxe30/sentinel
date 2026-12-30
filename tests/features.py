from playwright.sync_api import sync_playwright
from pathlib import Path
import os,json
with sync_playwright() as pw:
 b=pw.chromium.launch(headless=True,executable_path=os.getenv('CHROMIUM'))
 p=b.new_page(viewport={'width':390,'height':844},is_mobile=True,device_scale_factor=2)
 err=[]
 p.on('pageerror',lambda e:err.append(str(e)))
 p.goto(Path('assets/panel.html').resolve().as_uri())
 state=dict(en=False,logging=False,enabled=True,cosmetic=True,clean=True,stats=[0]*7,strict=False,log=[],total=0,seen=0,count=91535,doh=False,shield='off',samples=0,saved=0,probe='',dns='default',allow='',deny='')
 p.evaluate('x=>{window.LocalPanel={dispatch:m=>window.called=m};render(x)}',json.dumps(state))
 p.locator('.quick').click()
 assert json.loads(p.evaluate('window.called'))['op']=='start'
 p.evaluate('page("web")')
 p.locator('.lenscard').click()
 assert json.loads(p.evaluate('window.called'))['op']=='shelf'
 p.locator('.alt').first.click()
 assert json.loads(p.evaluate('window.called'))['op']=='demo'
 p.evaluate('page("settings")')
 p.locator('.row[role=switch]').first.click()
 assert json.loads(p.evaluate('window.called'))['v']=='doh'
 p.evaluate('page("home")')
 p.screenshot(path="dashboard.png")
 p.route('https://lens.invalid/**',lambda r:r.fulfill(status=200,content_type='text/html',body=Path('assets/demo.html').read_text()))
 p.goto('https://lens.invalid/demo')
 read=lambda name:p.evaluate(Path('assets/'+name+'.js').read_text())
 orig=read('extract')
 p.locator('button').click()
 after=read('extract')
 assert len(set(after.splitlines())-set(orig.splitlines()))==2
 assert len(set(orig.splitlines())-set(after.splitlines()))==2
 assert '٤٠' in orig and '٣٢' in after
 assert read('links')[0][1]=='https://example.org/?utm_medium=lab'
 assert 'اشتغل حدث الضغط' not in p.locator('a').inner_text()
 p.evaluate("""document.body.insertAdjacentHTML('beforeend','<a href="javascript:void(0)">bad</a><a hidden href="https://example.com/">hidden</a><a href="https://example.org/?utm_medium=lab">duplicate</a>')""")
 assert len(read('links'))==1
 p.evaluate("""document.querySelector("article").innerHTML+='<input value="secret"><form><p>secret</p></form><p hidden>secret</p><p contenteditable>secret</p>'""")
 assert 'secret' not in read('extract')
 p.evaluate('''document.body.insertAdjacentHTML('beforeend','<a id="ad" href="https://trffk.g2afse.com/click?pid=8887">ad</a>')''')
 read('popup')
 assert p.evaluate("""()=>{let ev=new MouseEvent('click',{cancelable:true,bubbles:true});document.querySelector('#ad').dispatchEvent(ev);return ev.defaultPrevented}""")
 assert not err,err
 print("Dashboard actions, Arabic price change, extraction, links without click, popup guard passed.")
