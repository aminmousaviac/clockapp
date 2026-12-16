# جریان‌های کاربر — قرارداد مشترک
تمام جریان‌ها طراحی‌اند؛ مقصد دقیق و جزئیات فیلد در سند پارت. هر arrow یک action واقعی؛ هیچ ایجاد خودکار با مشاهده.
|ID|مسیر موفق|مسیر خطا/انصراف|مالک|
|---|---|---|---|
|F01|امروز/زنگ‌ها→زنگ جدید→ساعت/تکرار→ذخیره→نتیجه schedule و بعدی|invalid کنار فیلد، preview stale review مجدد، dirty discard/continue، schedule attention جدا|05/06|
|F02|editor→حالت بیدارباش→هدف/preset/custom→timeline→اعمال draft→save|infeasible retain، hidden policy، no future review|07|
|F03|editor→چالش→نوع/تنظیم→تمرین→اعمال→save|permission/QR inactive/fallback، تمرین بدون XP، library مستقل|08|
|F04|ring واقعی→مجاز: تعویق/قطع نوبت یا حل چالش→بیدارم→check اگر تنظیم|emergency 5s current only، timeout/escalation، alarm preempt|08|
|F05|ساعت→تایمر→مدت→start→مکث/ادامه/تکرار→حذف|slot cap، active state، reboot، preview not timer|09|
|F06|برنامه‌ها→تاریخ→رویداد→تکرار/یادآوری→save|series vs occurrence، invalid date، no false alert|10|
|F07|امروز/برنامه‌ها→کار جدید→عنوان→save→لیست→تکمیل رخداد|draft retained، recurrence selection، reminder unsupported|11|
|F08|عادت→هدف→ثبت دستی یا quick add→progress|rest/paused/unscheduled ممنوع، linked contribution مستقل|12|
|F09|تمرکز→preset→optional links→start→pause/resume→finish→history|alarm priority، early finish، sound foreground-only|13|
|F10|بیشتر→پیشرفت→اختیاری enable→مدال/مأموریت→detail|off/rest/decline، no fake reward|14|
|F11|گزارش→بازه→source→detail→CSV|no data vs partial/error، cancel no export|15|
|F12|شرعی→شهر/روش draft→preview→save→reminder/adhan مستقل|estimated/unavailable، exact/URI/alarm gates|16|
|F13|ویجت→gallery→native sample→template→pin request→launcher confirm→edit/apply/save|unsupported launcher manual path، pending not installed، cancel no mutation|17|
|F14|تنظیمات→پوسته فوری یا custom draft→save؛ سلامت inspect/repair جدا|invalid color، read error، no guarantee|18|
|F15|backup→sections→password→SAF→result؛ restore→decode→review→confirm→receipt→relink/QR/check|wrong password no write، partial no blind retry|19|
|F16|welcome→skip یا seven view-only steps→guide→مقصد|resume marker و absent anchor، active alarm preempt|20|
## قرارداد بازگشت
overlay اول، فرم dirty confirmation، contextual origin شامل route/tab/date/scroll/ID، external intent pending یک‌بار و alarm مستقل مقدم؛ cancel کتابخانه ذخیره‌شده را undo نمی‌کند. read-only در preview/guide و actual write only explicit action؛ exception board mission طبق مدل. 
