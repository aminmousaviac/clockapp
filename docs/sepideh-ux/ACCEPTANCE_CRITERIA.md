# معیارهای پذیرش — رجیستر مادر
وضعیت همه آزمون‌ها NOT RUN / OPEN. طراحی ۲۴ پارت مساوی تایید اجرا نیست. IDهای زیر در اسناد پارت تعریف شده‌اند؛ در فاز code برای هر ID نتیجه، SHA، محیط، command/run link و evidence ثبت شود. P01–P37 در ماتریس و UX01، هیچ قابلیت حذف نشود.
|پارت|شناسه معیار|
|---|---|
|01|A01–A33 evidence و P01–P37 preservation|
|02|N01–N15|
|03|DS01–DS12|
|04|PL01–PL15|
|05|T01–T10|
|06|A06-01–12|
|07|SW01–12|
|08|CH01–13|
|09|CT01–12|
|10|CA01–12|
|11|TP01–13|
|12|HG01–12|
|13|FO01–14|
|14|PR01–14|
|15|RP01–12|
|16|PT01–13|
|17|WG01–15|
|18|ST01–14|
|19|BK01–15|
|20|ON01–12|
|21|MO01–08|
|22|AC01–12|
|23|IN01–09|
|24|QA01–12|
## cross-module smoke
S1 ساخت alarm ساده از Today و ring locked، back draft/health/schedule؛ S2 smart/challenge/QR/music missing fallback و emergency و wake check؛ S3 task recurring→occurrence→habit/XP/report بدون duplicate و edit/delete؛ S4 focus→alarm preempt→resume/finish→habit/ledger/report؛ S5 calendar date→prayer→dated alarm و time correction؛ S6 widget gallery/template/install/edit/resize و private/active focus click؛ S7 backup encrypted→new device review/partial receipt→QR/relink/disabled alarms/health؛ S8 upgrade 1.4.1/2.0 با owner cert، FA/EN/theme/IDs/guide/back/intent و بدون حذف.
## gates
G0 design signoff و scope exceptions؛ G1 baseline actual tests و CI branch؛ G2 per slice tests و P coverage؛ G3 cumulative unit/lint/build/emulator، no P0/P1؛ G4 physical QA و 5 novice tests و upgrade، compare performance؛ G5 owner-local sign exact APK/verify cert/hash/no INTERNET/package/version؛ G6 explicit release approval. هر gate باز است. P0 امنیت/داده/زنگ/امضا، P1 core/accessibility blocker، P2 edge visual با exception کتبی، P3 polish. الگوی evidence: ID | PASS/FAIL/BLOCKED/NOT RUN | SHA | device/API/locale/font | command/run | expected/actual | artifact | owner exception. 
