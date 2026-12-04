package ir.clockapp.engine.challenge

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object QrFiles {
    fun bitmap(target:QrTarget,size:Int=480):Bitmap {
        val matrix=QRCodeWriter().encode(target.token,BarcodeFormat.QR_CODE,size,size,mapOf(
            EncodeHintType.MARGIN to 4,EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M))
        val pixels=IntArray(size*size){i->if(matrix[i%size,i/size])Color.BLACK else Color.WHITE}
        return Bitmap.createBitmap(pixels,size,size,Bitmap.Config.ARGB_8888)
    }
    suspend fun export(c:Context,target:QrTarget,uri:Uri,sideMm:Int)=withContext(Dispatchers.IO){
        require(sideMm in 30..150)
        val doc=PdfDocument()
        try{
            val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,1).create())
            val canvas=page.canvas
            val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=20f;textAlign=Paint.Align.CENTER}
            canvas.drawColor(Color.WHITE)
            canvas.drawText("Clock App — Wake-up QR",297.5f,76f,paint)
            paint.textSize=16f
            canvas.drawText(target.name.take(45),297.5f,104f,paint)
            val side=(sideMm*72/25.4).toInt()
            val x=(595-side)/2
            val b=bitmap(target,720)
            canvas.drawBitmap(b,null,Rect(x,140,x+side,140+side),Paint().apply{isFilterBitmap=false})
            b.recycle()
            paint.textSize=12f
            canvas.drawText("Print at actual size (100%). Scan in Clock App to activate.",297.5f,(160+side).toFloat(),paint)
            doc.finishPage(page)
            requireNotNull(c.contentResolver.openOutputStream(uri,"w")).use{doc.writeTo(it)}
        }finally{doc.close()}
    }
}
