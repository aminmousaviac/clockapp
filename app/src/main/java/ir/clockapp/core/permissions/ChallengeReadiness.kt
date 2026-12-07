package ir.clockapp.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import ir.clockapp.engine.challenge.*

enum class ChallengeIssue{MOTION_SENSOR,MOTION_PERMISSION,CAMERA_HARDWARE,CAMERA_PERMISSION,QR_TARGETS}
object ChallengeReadiness{
    fun issues(config:ChallengeConfig,stepsSupported:Boolean,motionGranted:Boolean,cameraSupported:Boolean,cameraGranted:Boolean,activeIds:Set<String>):Set<ChallengeIssue>{
        val cfg=ChallengeEditing.normalized(config)
        return buildSet{
            if(ChallengeKind.STEPS in cfg.kinds){
                if(!stepsSupported)add(ChallengeIssue.MOTION_SENSOR)
                else if(!motionGranted)add(ChallengeIssue.MOTION_PERMISSION)
            }
            if(ChallengeKind.QR in cfg.kinds){
                if(!cameraSupported)add(ChallengeIssue.CAMERA_HARDWARE)
                else if(!cameraGranted)add(ChallengeIssue.CAMERA_PERMISSION)
                if(!ChallengeEditing.valid(cfg,activeIds))add(ChallengeIssue.QR_TARGETS)
            }
        }
    }
    fun read(c:Context,cfg:ChallengeConfig):Set<ChallengeIssue>{
        val sm=c.getSystemService(SensorManager::class.java)
        val steps=runCatching{sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)!=null||sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)!=null}.getOrDefault(false)
        val motion=Build.VERSION.SDK_INT<29||ContextCompat.checkSelfPermission(c,Manifest.permission.ACTIVITY_RECOGNITION)==PackageManager.PERMISSION_GRANTED
        val camera=c.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA)
        val cameraGranted=ContextCompat.checkSelfPermission(c,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED
        val active=runCatching{ChallengeStore.targets(c).filter{it.active}.map{it.id}.toSet()}.getOrDefault(emptySet())
        return issues(cfg,steps,motion,camera,cameraGranted,active)
    }
}
