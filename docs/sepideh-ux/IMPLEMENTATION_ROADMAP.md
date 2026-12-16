# نقشه راه اجرای سپیده ۲.۱
فقط پس از تصویب صریح طراحی. گروه‌بندی درشت طبق درخواست مالک، checkpoint کوچک در هر گروه. شاخه پیشنهادی اجرای sepideh/v2.1.0 از HEAD طراحی تاییدشده (نه main و نه signed branch)، حفظ شاخه طراحی؛ بدون force push. 
|گروه|کار و محدوده|خروجی و gate|
|---|---|---|
|I0 آماده‌سازی|read AGENTS/status/master و exact tree، baseline 2.0 tests، CI 2.1 branch/emulator gate محدود، تعیین scope open gaps و اختلاف اعداد/paths سند|baseline evidence، branch verified، G0/G1؛ no official workflow changes|
|I1 شالوده و pilot|UX02/03/04/21/22/23 مشترک، adapter tokens/format/routes/state/insets، Today UX05 و alarm editor UX06 pilot|N/DS/PL/T/A06/MO/AC relevant tests؛ بدون engine rewrite؛ UX24 novice smoke|
|I2 بیدارباش و زمان|UX07/08/09، smart, challenge, ring, clock/tools و music subset UX18|SW/CH/CT و alarm physical smoke؛ no bypass|
|I3 برنامه‌ریزی|UX10–13 calendar/tasks/habits/focus و linkage|CA/TP/HG/FO، S3/S4/S5؛ actual regression|
|I4 پیشرفت و ابزارها|UX14–17 medals/reports/prayer/widgets|PR/RP/PT/WG، S5/S6؛ native launcher checks|
|I5 تنظیم و انتقال|UX18–20 باقی settings/music/backup/guide، polish UX21/22 همه صفحات|ST/BK/ON و cross-module S1–8؛ complete bilingual copy|
|I6 یکپارچه و پذیرش|UX23/24، full cumulative QA، owner sign candidate و device upgrade، fix blockers|G3–G5، release G6 فقط با تایید جدا|
## نحوه اجرا
در هر گروه ابتدا actual source/model/test و P-ID، کنترل و handler mapping، اصلاح اختلاف سند قبل code، سپس vertical slice و tests. save draft/state/route/data compatibility. no speculative libraries/accounts/cloud. UI-only تغییر پایه، هر تغییر engine/schema/permissions نیاز تایید مستقل. تست‌های حساس همان slice، full suite در checkpoint و final؛ اگر CI pending/blocked گزارش دقیق و فقط بخش مستقل امن ادامه؛ fail critical توقف. STATUS update same commit when practical، exact SHA از git history، test results، remaining and next. 
نسخه فعلی 2.0.0/24 در design؛ نام 2.1.0 و code>24 در candidate فقط بعد تایید و بررسی آخرین distributed code؛ پیشنهاد25 نه قطعی. owner-local signing original key، no secrets، no automatic publish. زمان یا درصد توسعه بر اساس شمار پارت طراحی تخمین نشود. 
