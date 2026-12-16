# الگوهای مشترک تعامل
مرجع UX03/04/21/22 و NAVIGATION_MAP. 
|الگو|رفتار الزامی|
|---|---|
|فرم کوتاه|فیلد ضروری بالا، label ثابت، یک CTA، helper/error نزدیک، draft و validation واقعی|
|تنظیم تخصصی|ردیف مقصد با summary، صفحه اختصاصی، apply draft، back origin؛ disclosure تنها توضیح کم‌اهمیت|
|فوری|label اعمال فوری، busy/error و read-back مقدار ذخیره، بدون Save جعلی|
|عمل مستقل کتابخانه|Save جدا با توضیح اثر، cancel فرم میزبان آن را پاک نمی‌کند|
|عمل مخرب|تأیید مفعول/اثر/دامنه، cancel پیش‌فرض امن، نتیجه واقعی|
|عمل گروهی|selection stable IDs، preview تعداد/اثر، تأیید، receipt واقعی، no fake rollback|
|مجوز|pre-explanation و Android settings/request، recheck onResume، رد مجوز no coercion|
|preview|native/model واقعی و برچسب sample/actual، no side effects؛ failure صریح|
|empty/error/loading|هرکدام جدا؛ no reset, retry، partial vs zero و stale label|
|تایمر/زنگ|elapsed/deadline/engine source، no fake ticks/dispatch delay، alarm preemption|
|نمودار/گالری|واحد و متن جایگزین، check/selected غیررنگی، detail واقعی، no fake rewards|
|ناوبری|۵ root، contextual return، state stable key، external entry once، guide view-only|
|بازخورد|موفقیت پس از write؛ بدون auto dismiss حساس، no duplicate tap، motion UX21|
|دسترسی|48dp، font200، TalkBack، RTL/Bidi، alternative به drag/graph، safe footer|
تمام مراحل ابتدا در UX03 primitives و سپس pilot Today/Alarm آزموده شوند؛ exceptions موجود (مانند immediate setting) در سند مالک صریح؛ هیچ بازنویسی موتور لازم نیست.
