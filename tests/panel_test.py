from playwright.sync_api import sync_playwright
import json, pathlib
s=dict(en=False,enabled=True,paths=True,clean=True,strict=False,probe='',busy=False,switching=False,probing=False,cosmetic=True,logging=True,stats=[0]*7,dns='default',log=[],total=0,count=91535,allow='',deny='')
with sync_playwright() as pw:
 b=pw.chromium.launch(headless=True,executable_path=__import__('os').getenv('CHROMIUM'))
 p=b.new_page(viewport=dict(width=396,height=810),is_mobile=True)
 errors=[]
 p.on('pageerror',lambda e:errors.append(str(e)))
 p.goto(pathlib.Path('assets/panel.html').resolve().as_uri())
 p.evaluate('x=>render(x)',json.dumps(s))
 for name in ('home','dns','web','settings','chart','allow','deny','clear'):
  p.evaluate('x=>page(x)',name)
  p.screenshot(path=name+'.png')
  print(name,p.evaluate('[document.body.scrollWidth,document.body.scrollHeight]'))
  assert p.evaluate('document.body.scrollWidth<=innerWidth')
 p.evaluate('page("home");window.LocalPanel={dispatch:m=>window.called=m}')
 p.locator('.choose button').nth(1).click()
 assert json.loads(p.evaluate('window.called'))['op']=='profile'
 p.evaluate('page("settings")')
 p.locator('.test').click()
 assert json.loads(p.evaluate('window.called'))['op']=='lab'
 p.evaluate('page("home")')
 p.locator('.power').click()
 assert json.loads(p.evaluate('window.called'))['op']=='device'
 p.locator('.test').click()
 p.locator('.go').click()
 assert json.loads(p.evaluate('window.called'))['op']=='settings'
 s.update(strict=True,count=236646,probe='10001',host="dns.adguard-dns.com",dns='active')
 p.evaluate('x=>render(x)',json.dumps(s))
 assert p.locator('.card .row bdi').count()==5
 p.evaluate('page("home")')
 assert '236,646' in p.locator('.metrics').inner_text()
 p.evaluate('page("web")')
 p.locator('input').fill('example.org')
 p.locator('.url button').click()
 assert json.loads(p.evaluate('window.called'))=={'op':'open','v':'example.org','data':''}
 p.evaluate('page("allow")')
 p.locator('textarea').fill('okay.invalid')
 p.locator('.go').click()
 assert json.loads(p.evaluate('window.called'))=={'op':'save','v':'allow','data':'okay.invalid'}
 s['en']=True;s['stats']=[1,2,3,0,22,1,0];s['log']=[[0,'test.invalid']]
 p.set_viewport_size(dict(width=335,height=700))
 p.evaluate('x=>render(x)',json.dumps(s))
 for name in ('home','dns','web','settings','chart','allow','deny','clear'):
  p.evaluate('x=>page(x)',name)
  assert p.evaluate('document.body.scrollWidth<=innerWidth')
 print(errors)
 assert not errors
 p.route('**/*',lambda r:r.fulfill(status=200,content_type='text/html',body='<html><body><div class="ad-banner"></div><div class="html5-video-player ad-showing"><button class="ytp-skip-ad-button" onclick="window.clicked=1">Skip</button></div><article><span data-e2e="ad-label">Ad</span></article><b>Clean</b></body></html>'))
 for host in ['m.youtube.com','www.tiktok.com']:
  p.goto('https://'+host)
  p.evaluate(pathlib.Path('assets/filter.js').read_text())
  p.wait_for_timeout(1400)
  assert p.locator('b').is_visible()
  assert not p.locator('.ad-banner').is_visible()
  if host.startswith('m.'):assert p.evaluate('window.clicked==1')
  else:assert not p.locator('article').is_visible()
 p.evaluate("document.querySelector('article').innerHTML='<a>Organic</a>'")
 p.wait_for_timeout(450)
 assert p.locator('article').is_visible()
 p.goto('https://example.org')
 p.evaluate(pathlib.Path('assets/filter.js').read_text())
 p.wait_for_timeout(400)
 assert p.evaluate('!window.clicked')
 assert p.locator('article').is_visible()
 print('Synthetic ad fixtures, card recycling, negative controls passed')
 p.unroute('**/*')
 p.route('**/*',lambda r:r.fulfill(status=200,content_type='text/html',body="""<html><head><meta name="viewport" content="width=device-width,initial-scale=1"></head><body>
 <a id=ad href="https://offers.test/"><img width=320 height=50></a>
 <a id=episode target="_blank" href="/watch"><img width=90 height=110></a>
 <a id=overlay style="position:fixed;inset:0;z-index:101" href="https://other.test/"></a>
 <div id=box style="position:fixed;left:10px;top:200px;width:100px;height:60px;z-index:80;background:red">ad</div>
 <video controls></video><div class=ads-wrapper>paid banner</div>
 </body></html>"""))
 p.goto("https://witanime.site/")
 p.evaluate(pathlib.Path('assets/watch.js').read_text())
 assert p.locator('#episode').is_visible() and p.locator('#episode').get_attribute('target')=='_blank'
 assert not p.locator('#ad').is_visible() and not p.locator('#overlay').is_visible()
 assert not p.locator('.ads-wrapper').is_visible() and p.locator('video').is_visible()
 p.evaluate("document.body.insertAdjacentHTML('beforeend','<a id=late href=https://ads.test><img width=300 height=250></a>')")
 p.wait_for_timeout(400)
 assert not p.locator('#late').is_visible()
 p.evaluate(pathlib.Path('assets/picker.js').read_text())
 p.mouse.click(30,230)
 assert not p.locator('#box').is_visible()
 p.get_by_text('Undo',exact=False).click()
 assert p.locator('#box').is_visible()
 assert not errors,errors
 print("Offline WitAnime simulation, late ad, overlay, player, hide and undo passed")
