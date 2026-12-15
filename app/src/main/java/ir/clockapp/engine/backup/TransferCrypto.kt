package ir.clockapp.engine.backup

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Fixed v1 envelope. Header is authenticated, salt and nonce generated separately on each export. */
object TransferCrypto{
    const val MAX_PLAIN=24*1024*1024
    const val MAX_FILE=MAX_PLAIN+128
    private val MAGIC="SEPIDEH4".toByteArray(Charsets.US_ASCII)
    private const val VERSION:Byte=1
    private const val ITERATIONS=600_000
    private const val HEADER=8+1+16+12
    fun encrypted(bytes:ByteArray)=bytes.size>=MAGIC.size&&MAGIC.indices.all{bytes[it]==MAGIC[it]}
    private fun key(password:CharArray,salt:ByteArray):ByteArray{
        require(password.size in 8..128){"Password must have 8–128 characters"}
        val spec=PBEKeySpec(password,salt,ITERATIONS,256)
        return try{SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded}
        finally{spec.clearPassword()}
    }
    fun seal(plain:ByteArray,password:CharArray):ByteArray{
        require(plain.size in 1..MAX_PLAIN)
        val random=SecureRandom()
        val salt=ByteArray(16).also{random.nextBytes(it)}
        val nonce=ByteArray(12).also{random.nextBytes(it)}
        val header=ByteBuffer.allocate(HEADER).put(MAGIC).put(VERSION).put(salt).put(nonce).array()
        val k=key(password,salt)
        return try{
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(k,"AES"),GCMParameterSpec(128,nonce))
            cipher.updateAAD(header)
            header+cipher.doFinal(plain)
        }finally{k.fill(0)}
    }
    fun open(bytes:ByteArray,password:CharArray):ByteArray{
        require(bytes.size in HEADER+17..MAX_FILE&&encrypted(bytes)&&bytes[8]==VERSION)
        val salt=bytes.copyOfRange(9,25);val nonce=bytes.copyOfRange(25,37);val k=key(password,salt)
        return try{
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(k,"AES"),GCMParameterSpec(128,nonce))
            cipher.updateAAD(bytes,0,HEADER)
            cipher.doFinal(bytes,HEADER,bytes.size-HEADER).also{require(it.size<=MAX_PLAIN)}
        }finally{k.fill(0)}
    }
}
