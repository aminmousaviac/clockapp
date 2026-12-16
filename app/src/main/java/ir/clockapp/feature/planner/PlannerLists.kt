package ir.clockapp.feature.planner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.clockapp.core.designsystem.*
import ir.clockapp.engine.planner.*
import ir.clockapp.feature.music.ChoiceMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

@Composable internal fun ListPicker(fa:Boolean,selected:String?,onClose:()->Unit,allLists:Boolean=false,onChoose:(String?)->Unit){
    val c=LocalContext.current
    val revision by PlannerRepository.revision.collectAsState()
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<PlannerPage<PlannerList>?>(null)}
    var error by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    LaunchedEffect(offset,revision,retry){
        page=null;error=false
        try{page=PlannerRepository.listPage(c,offset)}
        catch(e:CancellationException){throw e}
        catch(_:Exception){error=true}
    }
    AlertDialog(onDismissRequest=onClose,title={Text(local(fa,"Choose list or project","انتخاب فهرست یا پروژه"))},text={
        Column(Modifier.heightIn(max=450.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
            GoalChoice(if(allLists)local(fa,"All lists","همه فهرست‌ها")else local(fa,"Inbox","صندوق ورودی"),if(allLists)local(fa,"No list filter","بدون فیلتر فهرست")else local(fa,"No list assigned","بدون فهرست"),selected==null,{onChoose(null)})
            if(error)StatusNotice(NoticeKind.ERROR,local(fa,"Could not read lists","خواندن فهرست‌ها ناموفق بود"),local(fa,"Retry to read saved data.","برای خواندن دوباره تلاش کن."),local(fa,"Retry","تلاش مجدد"),{retry++})
            else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            page?.let{p->
                p.items.forEach{item->
                    GoalChoice(item.title,(if(item.kind==ListKind.PROJECT)local(fa,"Project","پروژه")else local(fa,"List","فهرست"))+
                        if(item.archivedAt!=null)local(fa," · Archived"," · آرشیوشده")else "",selected==item.id,{onChoose(item.id)},enabled=item.archivedAt==null||selected==item.id)
                }
                ListPagination(fa,p,{offset=it})
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text(local(fa,"Close","بستن"))}})
}
@Composable private fun ListPagination(fa:Boolean,p:PlannerPage<PlannerList>,onOffset:(Int)->Unit){
    Text(local(fa,"${p.offset+p.items.size} of ${p.total}","${p.offset+p.items.size} از ${p.total}"),style=MaterialTheme.typography.bodySmall)
    ActionPair(local(fa,"Next page","صفحه بعد"),{onOffset(p.offset+PlannerLimits.PAGE_SIZE)},local(fa,"Previous page","صفحه قبل"),
        {onOffset((p.offset-PlannerLimits.PAGE_SIZE).coerceAtLeast(0))},p.hasMore,p.offset>0)
}
@Composable internal fun ListDirectory(fa:Boolean,onClose:()->Unit,onOpen:(PlannerList)->Unit){
    val c=LocalContext.current;val scope=rememberCoroutineScope()
    val revision by PlannerRepository.revision.collectAsState()
    var offset by rememberSaveable{mutableIntStateOf(0)}
    var page by remember{mutableStateOf<PlannerPage<PlannerList>?>(null)}
    var failed by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var editing by remember{mutableStateOf<PlannerList?>(null)}
    var deleting by remember{mutableStateOf<PlannerList?>(null)}
    var busy by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    LaunchedEffect(offset,revision,retry){
        page=null;failed=false
        try{page=PlannerRepository.listPage(c,offset)}
        catch(e:CancellationException){throw e}
        catch(_:Exception){failed=true}
    }
    fun mutate(block:suspend ()->Unit,onSuccess:()->Unit={}){
        if(busy)return;busy=true;message=""
        scope.launch{
            try{block();onSuccess()}
            catch(e:CancellationException){throw e}
            catch(_:Exception){message=local(fa,"Could not save list changes.","ذخیره تغییرات فهرست ناموفق بود.")}
            finally{busy=false}
        }
    }
    ir.clockapp.feature.challenges.ChallengeFullPage(local(fa,"Lists & projects","فهرست‌ها و پروژه‌ها"),fa,{if(!busy)onClose()}){
        ScrollActionPage(Modifier.weight(1f),actions={
            Button(enabled=!busy,onClick={editing=PlannerList(UUID.randomUUID().toString(),local(fa,"New list","فهرست جدید"));message=""},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){
                Text(local(fa,"New list or project","فهرست یا پروژه جدید"))
            }
            if(message.isNotBlank())Text(message,color=MaterialTheme.colorScheme.error)
        }){
            Text(local(fa,"Group related tasks. Deleting a list moves its tasks to Inbox.","کارهای مرتبط را دسته‌بندی کن؛ حذف فهرست، کارهای آن را به صندوق ورودی منتقل می‌کند."))
            if(failed)StatusNotice(NoticeKind.ERROR,local(fa,"Lists unavailable","فهرست‌ها در دسترس نیستند"),local(fa,"Stored data was not reset.","داده‌های ذخیره‌شده بازنشانی نشده‌اند."),local(fa,"Retry","تلاش مجدد"),{retry++})
            else if(page==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            page?.let{p->
                if(p.items.isEmpty())StatusNotice(NoticeKind.INFO,local(fa,"No lists or projects yet","هنوز فهرست یا پروژه‌ای نیست"),local(fa,"Create a list to group related tasks.","برای دسته‌بندی کارهای مرتبط یک فهرست بساز."))
                p.items.forEach{item->key(item.id){
                    OutlinedCard(Modifier.fillMaxWidth()){
                        Column(Modifier.padding(12.dp)){
                            Text(item.title,style=MaterialTheme.typography.titleMedium)
                            Text((if(item.kind==ListKind.PROJECT)local(fa,"Project","پروژه")else local(fa,"List","فهرست"))+
                                if(item.archivedAt!=null)local(fa," · Archived"," · آرشیوشده")else "",style=MaterialTheme.typography.bodySmall)
                            TextButton(enabled=!busy,onClick={onOpen(item)}){Text(local(fa,"View tasks","مشاهده کارها"))}
                            Row{
                                TextButton(enabled=!busy,onClick={editing=item;message=""}){Text(local(fa,"Edit","ویرایش"))}
                                TextButton(enabled=!busy,onClick={deleting=item;message=""}){Text(local(fa,"Delete","حذف"))}
                            }
                        }
                    }
                }}
                ListPagination(fa,p){offset=it}
            }
        }
    }
    editing?.let{item->key(item.id){
        var title by rememberSaveable{mutableStateOf(item.title)}
        var kind by rememberSaveable{mutableStateOf(item.kind.name)}
        var archived by rememberSaveable{mutableStateOf(item.archivedAt!=null)}
        var color by rememberSaveable{mutableIntStateOf(item.color)}
        AlertDialog(onDismissRequest={if(!busy)editing=null},title={Text(local(fa,"List or project details","مشخصات فهرست یا پروژه"))},text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){
                OutlinedTextField(title,{title=it.take(150)},label={Text(local(fa,"Title","عنوان"))},singleLine=true,modifier=Modifier.fillMaxWidth())
                ChoiceMenu(ListKind.valueOf(kind),ListKind.entries,{if(it==ListKind.PROJECT)local(fa,"Project","پروژه")else local(fa,"List","فهرست")}){kind=it.name}
                SharedColorField(fa,local(fa,"Color","رنگ"),PaletteCatalog.opaque(color),0xff7861c7L,{it?.let{color=it.toInt()}})
                CheckOption(local(fa,"Archive list","آرشیو فهرست"),archived,{archived=it},detail=local(fa,"Does not archive its tasks.","کارهای آن آرشیو نمی‌شوند."))
                if(message.isNotBlank())Text(message,color=MaterialTheme.colorScheme.error)
            }
        },confirmButton={TextButton(enabled=title.isNotBlank()&&!busy,onClick={
            mutate({PlannerRepository.saveList(c,item.copy(title=title.trim(),kind=ListKind.valueOf(kind),color=color,
                archivedAt=if(archived)item.archivedAt?:System.currentTimeMillis()else null))}){editing=null}
        }){Text(local(fa,"Save","ذخیره"))}},dismissButton={TextButton(enabled=!busy,onClick={editing=null}){Text(local(fa,"Cancel","انصراف"))}})
    }}
    deleting?.let{item->
        AlertDialog(onDismissRequest={if(!busy)deleting=null},title={Text(local(fa,"Delete list?","حذف فهرست؟"))},
            text={Column{Text(item.title);Text(local(fa,"Tasks are kept in Inbox.","کارها در صندوق ورودی حفظ می‌شوند."));if(message.isNotBlank())Text(message)}},
            confirmButton={TextButton(enabled=!busy,onClick={mutate({PlannerRepository.deleteList(c,item.id)}){deleting=null}}){Text(local(fa,"Delete","حذف"))}},
            dismissButton={TextButton(enabled=!busy,onClick={deleting=null}){Text(local(fa,"Cancel","انصراف"))}})
    }
}
