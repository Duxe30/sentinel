# Sentinel Lens 4.0.3 · Android

[Project overview](README.md) · [Copyright © 2026 duxe_1](COPYRIGHT.md)

## جرّبها خلال دقيقة

1. افتح «المتصفح» من شريط اللوحة ثم «جرّب مقارنة الأسعار محلياً». اضغط ◈ واحفظ النص. غيّر السعر واضغط ◈ مرة ثانية ثم «شنو تغيّر؟». ارجع للمكتبة لقراءة النسخة القديمة بدون إنترنت. المقارنة يدوية على نفس الرابط بعد التنظيف، ولا ترسل إشعارات في الخلفية.
2. من ⋮ اختر «روابط بدون ضغط». تظهر حتى 120 وجهة HTTPS معنونة من أول 1500 رابط. راجع المضيف والرابط قبل فتحه. القائمة لا تنفّذ أحداث الضغط الأصلية، لكن الوجهة قد تعيد توجيهك. اسم الرابط يكتبه الموقع ولا يثبت موثوقيته.
3. اختَر «تثبيت النطاق» للسؤال عن الانتقال لمضيف مختلف. هذه مساعدة تنقّل ضمن حدود WebView، وقد تعطل تسجيل الدخول. «إنقاذ الصفحة» يسمح بموارد مضيف واحد في التبويب لحين تغيير مضيف الصفحة أو التراجع. لا يعطل فلتر الجهاز. وضع توفير البيانات يوقف تحميل الصور في التبويب ولا يوقف الفيديو.
4. من الرئيسية فعّل حماية الجهاز إن أردت، ووافق على طلب VPN المحلي. يحل محل VPN آخر ضمن الملف. توقف الحماية من نفس الزر أو الإشعار. لا تستخدم حظر الاتصالات خارج VPN مع هذا التصميم. إذا صار التصفح بطيئاً بعد تفعيل DoH أطفئه من الإعدادات ثم قارن زمن الاستجابة. أوقف فلتر الجهاز عند تعذّر الاتصال.
5. الإعدادات تحتوي على فحص للمتصفح وقواعد مخصصة. «النشاط» يعرض وسيط وزمن المئين 95 لآخر 128 عينة من استعلامات المنبع في الخدمة، باستثناء الحجب المحلي. يتجدد القياس عند تغيير الشبكة أو المزوّد. لا يقيس سرعة التنزيل. سجل أسماء المحظورات اختياري ومتوقف افتراضياً في التثبيت النظيف.

## Scope and data

- A split route sends IPv4 UDP port 53 to the virtual resolver 192.0.2.53. Both A and AAAA can be requested on it. IPv6 transport is allowed outside the tunnel. No TCP listener on the virtual resolver. Truncated replies, strict Private DNS, apps using DoH, same-origin ads or cached lookups can limit coverage. No TLS interception. The dashboard shows receipt of queries, not proof of full coverage.
- By default Android 10+ uses the underlying network's DnsResolver. Android 9 uses the network DNS servers with UDP and upstream TCP retry unless a strict private provider is set. Optional Cloudflare DoH uses HTTPS POST with no automatic plaintext fallback. Provider hostname resolution uses the underlying network. Switching affects subsequent requests. No paid VPN gateway.
- Searches use DuckDuckGo. Manual rule updates use HTTPS to GitHub with size, count and sanity checks, not an independent signature. Bundled HaGeZi Multi LIGHT and PRO from https://github.com/hagezi/dns-blocklists retain headers and GPL-3.0 license in assets/COPYING.txt. Check redistribution obligations and retain the notices before distribution.
- WebView cookies, site storage and cache can persist. Tabs share a profile and close on exit. Site cleanup is separate from bookmarks, settings, activity logs and manually saved snapshots. Up to 25 text copies of up to 40,000 characters with URLs in app-private storage, not a password vault. Some token parameters are rejected but avoid sensitive pages. Changes are paragraph-based and ignore order. Reading mode does not extract every page. The default browser role is optional. No payment processing, analytics SDK or cloud account.
- Keep Android System WebView updated. This beta is not intended for banking, passwords or critical transactions. Permission prompts for camera, microphone, file uploads, downloads, and third-party popup logins are outside this build.

## Build and verification

Use JDK 17+, Android SDK platform 35 and Build Tools 35, Bash and zip. Set ANDROID_HOME and run bash build.sh. Optional ECJ points to the Eclipse compiler jar. Set KEY and KEYPASS for your own signing key or allow the script to prompt for a new local key. Private keys are never bundled. A different certificate cannot update an existing signed install. Use the debug variant for separate development. Gradle configuration included for Android Studio. The supplied binary was built using build.sh.

Run bash test.sh with a JDK or ECJ. For offline UI fixtures, install Python Playwright and Chromium, then run python tests/features.py and python tests/panel_test.py from this directory. CHROMIUM can specify a local executable. The original build reports are in checks.txt and signature.txt. SHA256.txt identifies the separately built APK. Desktop timings are not handset benchmarks.

## Release gate

Before any public launch, test fresh install and upgrade on Android hardware, VPN denial and revocation, reboot, screen off, IPv6-only, captive Wi-Fi and network handoff. Test encrypted resolver outage, compare transfer speed and battery with filtering off and on, verify exclusions with a second browser, and repeat the change demo in airplane mode. These checks remain open.

## 4.0.1 lifecycle fix

Browse now constructs Notebook after super.onCreate. Run bash tests/startup.sh with JAR set to android.jar to verify constructor isolation. This JVM guard reproduced premature library access in 4.0.0 and passed on 4.0.1. It does not run Android. On hardware, open Browser from the dashboard, open a second tab, test the offline library and the price demo, and reopen after force-stopping the app.

## 4.0.2 device switch

Both the dashboard and notification send Shield.STOP. The service clears automatic resume, closes the tunnel, cancels workers and removes the notification before reporting off. Browser filtering and Android Private DNS remain independent. The dashboard keeps the power button in place when only counters change. Run python tests/power.py from the app directory and bash tests/service-stop.sh with JAR set to android.jar. The tests exercise Chromium and JVM doubles. A physical phone is still needed to check Android VPN indicator removal, handoff, restart and battery use.

## 4.0.3 • نوافذ الزيارة

داخل المتصفح افتح ⋮ ثم «فحص النوافذ محلياً». جرّب «زيارة الموقع» و«زيارة عبر JavaScript». بكل حالة تظهر صفحة محلية جديدة، والرجوع يعيدك للفحص. مع تفعيل فلترة المسارات، زر «جرّب حجب الإعلان» يبقيك بصفحة الفحص. الرابط الداخلي يغيّر لون النص بنفس التبويب.

A gesture from the current tab may create one pending WebView, with a limit of eight open tabs. Automatic windows remain blocked. HTTPS destinations are checked against the selected domain list, local overrides and known ad paths. The child only becomes a visible tab after an allowed navigation commits or finishes. A blocked destination or a 25-second timeout disposes of the pending child. Back cancels a pending window. Popups are checked even when ordinary request filtering is paused. The browser checks navigations exposed by WebView and cannot classify every unknown ad or observe every redirect. Blank-only windows, non-HTTPS destinations and some login or script flows remain unsupported.

The Java policy cases run via bash test.sh. Use python tests/fixture.py and python tests/popup_test.py for the offline Chromium fixtures. The checks exercise policy and web content separately. Verify native WebView window handoff on Android using the in-app test and real sites before release.
