package ir.clockapp.feature.challenges

import ir.clockapp.core.designsystem.*
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Camera
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

internal fun ct(fa:Boolean,en:String,ps:String)=if(fa)ps else en

@Composable
fun QrScanner(fa:Boolean,onScan:(String)->Unit,onUnavailable:(()->Unit)?,onCameraActive:(Boolean)->Unit={}){
    val c=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val scan by rememberUpdatedState(onScan)
    val fail by rememberUpdatedState(onUnavailable)
    val cameraActive by rememberUpdatedState(onCameraActive)
    var granted by remember{mutableStateOf(ContextCompat.checkSelfPermission(c,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)}
    var error by remember{mutableStateOf(false)}
    var retry by remember{mutableIntStateOf(0)}
    var camera by remember{mutableStateOf<Camera?>(null)}
    var torch by remember{mutableStateOf(false)}
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted=it;if(!it)error=true}
    val revision=rememberResumeRevision()
    LaunchedEffect(revision){granted=ContextCompat.checkSelfPermission(c,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED}
    if(!granted){
        Text(ct(fa,"Camera permission is needed for QR scanning.","برای اسکن QR مجوز دوربین لازم است."))
        NeoButton(onClick={launcher.launch(Manifest.permission.CAMERA)}){Text(ct(fa,"Allow camera","مجوز دوربین"))}
        if(error&&fail!=null)TextButton(onClick={fail?.invoke()}){Text(ct(fa,"Use alternative / close","جایگزین / بستن"))}
        return
    }
    val view=remember{PreviewView(c).apply{implementationMode=PreviewView.ImplementationMode.COMPATIBLE}}
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(max=260.dp).aspectRatio(1.3f),contentAlignment=Alignment.Center){
        AndroidView(factory={view},modifier=Modifier.fillMaxSize())
        Canvas(Modifier.size(minOf(180.dp,maxWidth*.72f,maxHeight*.72f))){drawRect(Color.White,style=Stroke(width=2.dp.toPx()))}
    }
    Row(verticalAlignment=Alignment.CenterVertically){
        Text(ct(fa,"Align the QR inside the frame","QR را درون کادر قرار بده"),Modifier.weight(1f),style=MaterialTheme.typography.bodySmall)
        TextButton(enabled=camera?.cameraInfo?.hasFlashUnit()==true,onClick={val next=!torch;camera?.cameraControl?.enableTorch(next);torch=next}){Text(if(torch)ct(fa,"Light off","خاموش کردن نور")else ct(fa,"Light on","چراغ"))}
    }
    if(error){Text(ct(fa,"Camera unavailable.","دوربین در دسترس نیست."),color=MaterialTheme.colorScheme.error);Row{TextButton(onClick={error=false;retry++}){Text(ct(fa,"Retry camera","تلاش مجدد"))};if(fail!=null)TextButton(onClick={fail?.invoke()}){Text(ct(fa,"Alternative / close","جایگزین / بستن"))}}}
    DisposableEffect(owner,camera,error){
        val ready=camera!=null&&!error
        val observer=LifecycleEventObserver{_,event->
            when(event){
                Lifecycle.Event.ON_RESUME->if(ready)cameraActive(true)
                Lifecycle.Event.ON_PAUSE,Lifecycle.Event.ON_STOP->if(ready)cameraActive(false)
                else->Unit
            }
        }
        if(ready)owner.lifecycle.addObserver(observer)
        onDispose{if(ready){owner.lifecycle.removeObserver(observer);cameraActive(false)}}
    }
    DisposableEffect(owner,view,retry){
        val executor=Executors.newSingleThreadExecutor()
        val main=ContextCompat.getMainExecutor(c)
        val future=ProcessCameraProvider.getInstance(c)
        var disposed=false
        var provider:ProcessCameraProvider?=null
        var preview:Preview?=null
        var analysis:ImageAnalysis?=null
        val reader=MultiFormatReader().apply{setHints(mapOf(com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(com.google.zxing.BarcodeFormat.QR_CODE)))}
        var lastText="";var lastAt=0L
        future.addListener({
            if(!disposed)try{
                val p=future.get();provider=p
                val pr=Preview.Builder().build();preview=pr;pr.setSurfaceProvider(view.surfaceProvider)
                val a=ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();analysis=a
                a.setAnalyzer(executor){image->
                    try{
                        val plane=image.planes[0];val buffer=plane.buffer
                        val w=image.width;val h=image.height;val data=ByteArray(w*h)
                        val base=buffer.position()
                        for(y in 0 until h)for(x in 0 until w)data[y*w+x]=buffer.get(base+y*plane.rowStride+x*plane.pixelStride)
                        val source=PlanarYUVLuminanceSource(data,w,h,0,0,w,h,false)
                        val result=reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
                        val now=android.os.SystemClock.elapsedRealtime()
                        if(result!=lastText||now-lastAt>1200){
                            lastText=result;lastAt=now;main.execute{if(!disposed)scan(result)}
                        }
                    }catch(_:Exception){}finally{reader.reset();image.close()}
                }
                camera=p.bindToLifecycle(owner,CameraSelector.DEFAULT_BACK_CAMERA,pr,a)
                torch=false
            }catch(_:Exception){error=true}
        },main)
        onDispose{
            disposed=true
            runCatching{camera?.cameraControl?.enableTorch(false)}
            camera=null;torch=false
            analysis?.clearAnalyzer()
            val uses=listOfNotNull<androidx.camera.core.UseCase>(preview,analysis).toTypedArray()
            if(uses.isNotEmpty())runCatching{provider?.unbind(*uses)}
            executor.shutdown()
        }
    }
}
