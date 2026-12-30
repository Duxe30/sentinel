from playwright.sync_api import sync_playwright
from pathlib import Path
import os
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv('CHROMIUM'))
 p=b.new_page()
 p.context.route('**/*',lambda r:r.abort())
 p.set_content('<a href="https://trffk.g2afse.com/click?pid=8887&offer_id=10530" target="_blank"><span>test</span></a><form action="https://trffk.g2afse.com/click" method="post"><button>send</button></form><a href="#ok">safe</a>')
 p.evaluate(Path('assets/popup.js').read_text())
 p.evaluate('window.seen=0;document.addEventListener("click",()=>seen++);document.addEventListener("submit",()=>seen++)')
 p.click('span')
 assert p.evaluate('seen')==0 and len(p.context.pages)==1
 p.click('button')
 assert p.evaluate('seen')==1 and p.url=='about:blank'
 p.click('a:last-child')
 assert p.url.endswith('#ok') and p.evaluate('seen')==2
 print('blocked click and POST form, safe link preserved')
