package ir.clockapp.engine.backup

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Bound nesting before any recursive JSON parser; invalid UTF-8 is not silently replaced. */
object BackupJsonGuard{
    fun utf8(bytes:ByteArray):String=Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
    fun checkDepth(raw:String){
        var depth=0;var inString=false;var escaped=false
        for(c in raw){
            if(inString){
                if(escaped)escaped=false else if(c=='\\')escaped=true else if(c=='"')inString=false
            }else when(c){
                '"'->inString=true
                '{','['->{depth++;require(depth<=64)}
                '}',']'->{depth--;require(depth>=0)}
            }
        }
        require(depth==0&&!inString&&!escaped)
    }
}
