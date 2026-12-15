package ir.clockapp.core.navigation

import org.junit.Assert.*
import org.junit.Test

class FeatureSearchTest {
    @Test fun normalizesPersianArabicAndLatinVariants(){
        assertEquals("یک 123",FeatureSearch.normalize("يَك ۱۲٣"))
        assertEquals("پشتیبان گیری",FeatureSearch.normalize("پشتیبان‌گیری"))
        assertEquals("world clock",FeatureSearch.normalize("  WORLD-clock  "))
    }
    @Test fun exactTitlesAndBilingualAliasesFindRealDestinations(){
        assertEquals("timer",FeatureSearch.find("تايمر",true).first().id)
        assertEquals("world",FeatureSearch.find("World clock",true).first{it.id=="world"}.id)
        assertEquals("new_alarm",FeatureSearch.find("زنگ جدید",true).first().id)
        assertTrue(FeatureSearch.find("مجوز زنگ دقیق",true).any{it.id=="health"})
        assertTrue(FeatureSearch.find("بکاپ",false).any{it.id=="backup"})
        assertTrue(FeatureSearch.find("xyznotafeature",true).isEmpty())
        assertEquals(ClockRoute.FOCUS,FeatureSearch.find("مرکز تمرکز",true).first().route)
    }
    @Test fun noFuturePlaceholderResults(){
        assertEquals(ClockRoute.MISSIONS,FeatureSearch.find("مأموریت‌ها",true).first().route)
        assertEquals(FeatureSearch.entries.size,FeatureSearch.entries.map{it.id}.distinct().size)
        assertTrue(FeatureSearch.find("",true).isNotEmpty())
    }
}
