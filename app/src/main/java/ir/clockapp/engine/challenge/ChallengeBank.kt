package ir.clockapp.engine.challenge

import kotlin.random.Random

/** All content is generated locally. Integer division is exact by construction. */
object ChallengeBank {
    fun math(level:Int,r:Random=Random.Default):MathQuestion{
        require(level in 1..4)
        fun n(a:Int,b:Int)=r.nextInt(a,b+1)
        return when(level){
            1->{
                val a=n(2,30);val b=n(2,20)
                when(n(0,2)){
                    0->MathQuestion("$a + $b",a+b)
                    1->MathQuestion("${a+b} − $b",a)
                    else->{val x=n(2,9);val y=n(2,5);MathQuestion("$x × $y",x*y)}
                }
            }
            2->{
                val a=n(6,30);val b=n(2,12);val c=n(3,30)
                when(n(0,4)){
                    0->MathQuestion("$a × $b",a*b)
                    1->MathQuestion("${a*b} ÷ $b",a)
                    2->MathQuestion("$a + $b − $c",a+b-c)
                    3->MathQuestion("$a × $b + $c",a*b+c)
                    else->MathQuestion("($a + $b) × 2",(a+b)*2)
                }
            }
            3->{
                val a=n(12,65);val b=n(3,16);val c=n(5,40);val d=n(2,9)
                when(n(0,4)){
                    0->MathQuestion("$a × $b − $c",a*b-c)
                    1->MathQuestion("(${a*b} ÷ $b) + $c",a+c)
                    2->MathQuestion("($a + $c) × $d − $b",(a+c)*d-b)
                    3->MathQuestion("$a − $b × $d",a-b*d)
                    else->MathQuestion("$a + $d² − $c",a+d*d-c)
                }
            }
            else->{
                val a=n(20,99);val b=n(6,24);val c=n(8,80);val d=n(3,12)
                when(n(0,4)){
                    0->MathQuestion("($a × $b + $c) − $d²",a*b+c-d*d)
                    1->MathQuestion("(${a*d} ÷ $d + $c) × $b",(a+c)*b)
                    2->MathQuestion("($a × $b) − ($c × $d)",a*b-c*d)
                    3->MathQuestion("($a + $b) × $d − $c²",(a+b)*d-c*c)
                    else->MathQuestion("($a × $b − ${c*d}) + $c²",a*b-c*d+c*c)
                }
            }
        }
    }

    private fun combine(prefix:List<String>,suffix:List<String>):List<String> =
        prefix.flatMap{a->suffix.map{b->"$a $b"}}.distinct()

    private val faSubjects=listOf("صبح امروز","هوای بهاری","نور خورشید","صدای باران","نسیم صبحگاهی","آسمان آبی","عطر گل ها","آغاز روز","طلوع خورشید","قدم های کوچک")
    private val faPredicates=listOf("دلنشین است","زیباست","امیدبخش است","دیدنی است","آرامش بخش است","تازه و زیباست","حس خوبی دارد","انگیزه بخش است")
    private val faStarts=listOf("امروز تصمیم دارم","این صبح تلاش می کنم","از همین حالا می خواهم","با شروع روز تصمیم دارم","پس از بیداری می خواهم","با انرژی تازه تلاش می کنم","امروز با آرامش می خواهم","این بار تصمیم دارم","با تمرکز بیشتر می خواهم","در آغاز روز تلاش می کنم")
    private val faActions=listOf("کارهایم را مرتب کنم","برای روزم برنامه بریزم","با دقت مطالعه کنم","زمانم را بهتر مدیریت کنم","به هدف هایم نزدیک شوم","با آرامش قدم بزنم","به کارهای مهم برسم","یک عادت خوب بسازم")
    private val faLongStarts=listOf("وقتی صبح از خواب بیدار می شوم","پیش از شروع کارهای روزانه","در نخستین دقایق پس از بیداری","هر بار که روز تازه ای آغاز می شود","وقتی فرصت تازه ای پیدا می کنم","پس از آنکه آماده شروع روز می شوم","وقتی نور صبح از پنجره می تابد","پیش از آنکه سراغ کارهای دیگر بروم","در آغاز یک روز پرمشغله","هر صبح پس از مرتب کردن اتاق")
    private val faLongActions=listOf("برای انجام کارهای مهم روز برنامه ریزی می کنم","با حوصله هدف های کوچک و بزرگ خود را مرور می کنم","چند دقیقه برای نظم دادن به فکرهایم وقت می گذارم","سعی می کنم با تمرکز و آرامش کارها را آغاز کنم","به خودم یادآوری می کنم که هر قدم کوچک ارزشمند است","تلاش می کنم زمانم را برای کارهای مفید کنار بگذارم","با دقت کارهای ضروری خود را به ترتیب می نویسم","به جای عجله کردن با برنامه جلو می روم")
    private val faHardStarts=listOf("اگرچه گاهی شروع روز دشوار به نظر می رسد","حتی زمانی که برنامه روزانه ام شلوغ است","وقتی برای رسیدن به هدفی مهم تلاش می کنم","اگر بخواهم عادت های روزانه ام را تغییر دهم","زمانی که با کارهای متعدد روبه رو می شوم","وقتی لازم است بین چند کار انتخاب کنم","اگر در مسیر یادگیری با اشتباهی مواجه شوم","هرچند نتیجه تلاش همیشه فوری دیده نمی شود","وقتی به اهمیت زمان و نظم فکر می کنم","اگر فرصت داشته باشم برنامه روزم را بازبینی کنم")
    private val faHardActions=listOf("با اولویت بندی کارها و برداشتن قدم های پیوسته می توانم به نتیجه بهتری برسم","ترجیح می دهم با آرامش و تمرکز تصمیم بگیرم و برای هر کار زمان مناسبی در نظر بگیرم","به یاد می آورم که پیشرفت پایدار حاصل تمرین منظم و توجه به جزئیات است","سعی می کنم کارهای پیچیده را به بخش های کوچک تقسیم کنم و یکی یکی انجام دهم","برای حفظ انرژی و تمرکز به استراحت کافی و برنامه ریزی واقع بینانه اهمیت می دهم","با بررسی تجربه های قبلی تلاش می کنم از اشتباهاتم درس بگیرم و روش بهتری پیدا کنم","می دانم که صبر و استمرار در انجام کارها می تواند به بهبود کیفیت زندگی کمک کند","به جای نگرانی درباره همه کارها توجه خود را به نخستین قدم قابل انجام معطوف می کنم")
    private val enSubjects=listOf("The morning sky","A gentle breeze","The warm sunlight","A fresh start","The quiet garden","The soft rain","The bright horizon","A peaceful morning","The sound of birds","A small step")
    private val enPredicates=listOf("feels refreshing","brings new hope","is a welcome sight","makes me smile","feels peaceful","is worth noticing","brings a little joy","inspires me today")
    private val enStarts=listOf("Today I want to","This morning I plan to","I will try to","At the start of today I want to","After waking up I intend to","With a little patience I will","Before breakfast I hope to","With a clear mind I want to","Today I am ready to","This time I plan to")
    private val enActions=listOf("organize my daily tasks","read a few pages","make a simple plan","manage my time wisely","practice a useful skill","take a quiet walk","focus on important work","build a helpful habit")
    private val enLongStarts=listOf("When I wake up in the morning","Before I begin my daily routine","During the first few minutes of the day","Whenever a new day begins","When I have a fresh opportunity","After I get ready for the day","When sunlight reaches my window","Before I move on to other tasks","At the start of a busy day","After I tidy my room")
    private val enLongActions=listOf("I take a moment to plan my most important tasks","I review my goals with patience and a clear mind","I give myself some time to organize my thoughts","I try to begin my work with calm attention","I remind myself that every small step matters","I set aside time for the things that are useful","I write down the tasks that deserve my attention","I move forward with a plan instead of rushing")
    private val enHardStarts=listOf("Although the beginning of a day can sometimes feel difficult","Even when my schedule is filled with many different tasks","When I am working toward a goal that matters to me","If I want to improve the habits that shape my daily life","Whenever I face several responsibilities at the same time","When I need to choose between competing priorities","If I make a mistake while learning something unfamiliar","Although the results of hard work are not always immediate","When I think about the importance of time and consistency","If I have an opportunity to review my plans for the day")
    private val enHardActions=listOf("I can make steady progress by setting priorities and taking manageable steps","I prefer to make thoughtful decisions and allow enough time for each important task","I remember that lasting improvement comes from regular practice and careful attention","I try to divide complicated tasks into smaller parts and complete them one by one","I value realistic planning and enough rest to maintain my energy and concentration","I reflect on previous experiences so that I can learn from mistakes and improve my approach","I understand that patience and consistency can make a meaningful difference over time","I focus my attention on the first achievable step instead of worrying about every remaining task")
    private val faBanks by lazy{listOf(combine(faSubjects,faPredicates),combine(faStarts,faActions),combine(faLongStarts,faLongActions),combine(faHardStarts,faHardActions))}
    private val enBanks by lazy{listOf(combine(enSubjects,enPredicates),combine(enStarts,enActions),combine(enLongStarts,enLongActions),combine(enHardStarts,enHardActions))}
    fun phrases(fa:Boolean,level:Int):List<String>{
        require(level in 1..4)
        return (if(fa)faBanks else enBanks)[level-1]
    }
}
