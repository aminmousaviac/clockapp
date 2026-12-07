package ir.clockapp.feature.onboarding

import ir.clockapp.core.navigation.GuideTopic
import org.junit.Assert.*
import org.junit.Test

class GuideCopyTest{
    @Test fun allTopicsHaveBilingualDescriptionsAndPaths(){
        GuideTopic.entries.forEach{topic->
            val fa=guideCopy(topic,true);val en=guideCopy(topic,false)
            assertTrue(fa.title.isNotBlank()&&fa.path.isNotBlank()&&fa.description.isNotBlank())
            assertTrue(en.title.isNotBlank()&&en.path.isNotBlank()&&en.description.isNotBlank())
            assertNotEquals(fa.title,en.title)
        }
    }
    @Test fun searchHandlesPersianKeyboardAndHalfSpace(){
        val copy=GuideCopy("شخصی‌سازی","بیشتر ← تنظیمات","رنگ و پوسته")
        assertTrue(guideMatches(copy,"شخصي سازي"))
        assertTrue(guideMatches(copy,"  "))
        assertTrue(guideMatches(copy,"پوسته"))
        assertFalse(guideMatches(copy,"موسیقی"))
    }
}
