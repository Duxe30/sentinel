from playwright.sync_api import sync_playwright
from pathlib import Path
import os
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 def route(r):
  urls={'https://test.invalid/':'test.html','https://visit.invalid/sentinel-test':'visited.html'}
  if r.request.url not in urls:return r.abort()
  r.fulfill(status=200,content_type='text/html;charset=utf-8',body=Path('assets/'+urls[r.request.url]).read_text())
 p.context.route('**/*',route)
 p.goto('https://test.invalid/')
 p.evaluate(Path('assets/popup.js').read_text())
 for target in ['#visit','#script']:
  with p.expect_popup(timeout=3000) as created:p.click(target)
  child=created.value
  assert child.locator('h1').inner_text()=='انفتح التبويب الجديد'
  child.close()
  assert p.url=='https://test.invalid/'
 p.evaluate('window.open=u=>window.candidate=u')
 p.click('#ad')
 assert p.evaluate('window.candidate')=='https://visit.invalid/adserver/click'
 p.click('#same')
 assert p.url.endswith('#inside') and len(p.context.pages)==1
 print('Offline fixture generated separate target=_blank and window.open visits, mock ad URL and same-page anchor.')
