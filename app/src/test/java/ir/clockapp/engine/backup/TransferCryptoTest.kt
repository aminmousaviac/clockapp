package ir.clockapp.engine.backup

import org.junit.Assert.*
import org.junit.Test

class TransferCryptoTest{
    @Test fun encryptedRoundTripAndRandomness(){
        val p="example-password".toCharArray();val data="Persian سپیده".toByteArray()
        val a=TransferCrypto.seal(data,p);val b=TransferCrypto.seal(data,p)
        assertTrue(TransferCrypto.encrypted(a));assertFalse(a.contentEquals(b))
        assertArrayEquals(data,TransferCrypto.open(a,p))
    }
    @Test fun wrongPasswordAndTamperingFailClosed(){
        val p="example-password".toCharArray();val a=TransferCrypto.seal("payload".toByteArray(),p)
        assertTrue(runCatching{TransferCrypto.open(a,"wrong-password".toCharArray())}.isFailure)
        a[a.lastIndex]=(a.last().toInt() xor 1).toByte()
        assertTrue(runCatching{TransferCrypto.open(a,p)}.isFailure)
        assertTrue(runCatching{TransferCrypto.open(a.copyOf(20),p)}.isFailure)
    }
    @Test fun invalidPasswordsRejected(){
        assertTrue(runCatching{TransferCrypto.seal(byteArrayOf(1),"short".toCharArray())}.isFailure)
    }
}
