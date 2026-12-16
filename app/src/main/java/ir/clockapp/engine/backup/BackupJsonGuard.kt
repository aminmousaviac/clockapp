package ir.clockapp.engine.backup

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Bound nesting before any recursive JSON parser; invalid UTF-8 is not silently replaced. */
object BackupJsonGuard{
    fun utf8(bytes:ByteArray):String=Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
        .decode(ByteBuffer.wrap(bytes)).toString().removePrefix("\uFEFF")
    fun checkDepth(raw:String){
        val stack=CharArray(64);var depth=0;var inString=false;var escaped=false
        for(c in raw){
            if(inString){
                require(c>=' ')
                if(escaped){require(c in "\"\\/bfnrtu");escaped=false} else if(c=='\\')escaped=true else if(c=='"')inString=false
            }else when(c){
                '"'->inString=true
                '{','['->{require(depth<stack.size);stack[depth++]=c}
                '}',']'->{require(depth>0);val opened=stack[--depth];require(opened=='{'&&c=='}'||opened=='['&&c==']')}
                // Android JSONTokener accepts single-quoted strings and comments; reject those before parsing.
                '\'', '/', '#', '\\', ';', '=' -> error("Non-standard JSON token")
                else->require(c>=' '||c in "\t\r\n")
            }
        }
        require(depth==0&&!inString&&!escaped)
    }
}
