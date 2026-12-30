from playwright.sync_api import sync_playwright
import json,os,pathlib
with sync_playwright() as pw:
 b=pw.chromium.launch(headless=True,executable_path=os.getenv("CHROMIUM"))
 p=b.new_page(viewport={'width':360,'height':800},is_mobile=True,has_touch=True)
 p.goto(pathlib.Path("assets/panel.html").resolve().as_uri())
 p.evaluate("window.sent=[];window.LocalPanel={dispatch:m=>sent.push(JSON.parse(m).v)}")
 for en in (False,True):
  for name in ('starting','check','on','offline','unverified'):
   state=dict(en=en,up=name!='starting',shield=name,count=91535,stats=[0]*7)
   p.evaluate("v=>render(v)",json.dumps(state))
   power=p.locator(".power")
   assert power.get_attribute('aria-checked')=='true'
   p.evaluate("window.held=document.querySelector('.power')")
   box=power.bounding_box()
   p.mouse.move(box['x']+box['width']/2,box['y']+box['height']/2)
   p.mouse.down()
   state['stats'][6]=83
   p.evaluate("v=>render(v)",json.dumps(state))
   assert p.evaluate("held===document.querySelector('.power')")
   assert p.locator('.metrics .num').first.inner_text()=='83'
   p.mouse.up()
   assert p.evaluate("sent.pop()")=='off'
   p.locator(".hero h1 button").tap()
   assert p.evaluate("sent.pop()")=='off'
   state.update(up=False,shield='off')
   p.evaluate("v=>render(v)",json.dumps(state))
   assert power.get_attribute('aria-checked')=='false'
   power.tap()
   assert p.evaluate('sent.pop()')=='on'
 print('Panel passed in Arabic and English: 5 running states, held tap during repaint, label tap, off and re-enable control')
