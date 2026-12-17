package ir.clockapp

import ir.clockapp.core.designsystem.*
import ir.clockapp.core.navigation.FeatureSearch
import ir.clockapp.engine.activity.*
import ir.clockapp.engine.alarm.*
import ir.clockapp.engine.habits.*
import ir.clockapp.feature.activity.MedalFilter
import ir.clockapp.feature.alarms.applyAlarmBatch
import ir.clockapp.feature.habits.habitTarget
import ir.clockapp.feature.today.*
import ir.clockapp.feature.tools.matchesCountdownDraft
import ir.clockapp.engine.tools.EventCountdown
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class RedesignContractTest {
    @Test fun dawnContrastAndCompatibility() {
        for (raw in listOf(Dawn.light,Dawn.night)) {
            assertEquals(raw,CustomPalette.decode(raw.encode()))
            val p=Dawn.palette(raw)
            for (surface in listOf(p.background,p.surface,Dawn.raised(raw,p.surface))) {
                for (text in listOf(p.primary,p.onSurface,p.muted,p.error))
                    assertTrue(ClockPalettes.contrast(text,surface)>=4.5)
                assertTrue(ClockPalettes.contrast(p.outline,surface)>=3.0)
            }
            assertTrue(ClockPalettes.contrast(p.primary,p.onPrimary)>=4.5)
        }
        assertEquals(CustomPalette().resolve(),Dawn.palette(CustomPalette()))
    }

    @Test fun journalSlotKindsRespectHiddenTimes() {
        val secondary=AlarmSpec(id=1,profileId="p",offsetMinutes=-5,nextAt=200)
        val primary=secondary.copy(id=2,offsetMinutes=0,nextAt=300)
        val check=secondary.copy(id=3,checkIndex=1,nextAt=250)
        val state=AlarmState(4,listOf(secondary,primary,check))
        assertEquals(RingKind.SECONDARY,TodayPolicy.alarms(state,emptySet(),100).next?.kind)
        assertEquals(RingKind.CHECK,TodayPolicy.alarms(state,setOf("p"),100).next?.kind)
        assertEquals(RingKind.TARGET,TodayPolicy.alarms(state,setOf("p"),260).next?.kind)
        assertEquals(RingKind.SNOOZE,TodayAlarmSlot(primary.copy(snoozeAt=180),180).kind)
    }

    @Test fun registrationWarningsAreNotFailedWrites() {
        val calls=mutableListOf<Int>()
        val r=applyAlarmBatch(listOf(1,2,3)) {
            calls.add(it)
            if(it==2)error("recovery pending")
            it==3
        }
        assertEquals(listOf(1,2,3),calls)
        assertEquals(2,r.saved)
        assertEquals(1,r.attention)
        assertEquals(1,r.uncertain)
    }

    @Test fun medalsPartitionActualCatalogWithoutChangingOrderOrIds() {
        val medals=AchievementMetric.entries.flatMap { metric ->
            AchievementCatalog.targets(metric).mapIndexed { i,target -> Medal(metric,i+1,target,if(i==0)target else 0L) }
        }
        val earned=MedalFilter.EARNED.select(medals)
        val remaining=MedalFilter.IN_PROGRESS.select(medals)
        assertEquals(6,earned.size)
        assertEquals(12,remaining.size)
        assertEquals(medals.filter{it.reached},earned)
        assertEquals(medals.map{it.id}.toSet(),(earned+remaining).map{it.id}.toSet())
        assertEquals(medals,MedalFilter.ALL.select(medals))
    }

    @Test fun editingHabitDoesNotTruncateOldSeconds() {
        val initial=Habit("goal","Read",HabitUnit.TIME,95,start=LocalDate.of(2026,1,1))
        assertEquals(95,habitTarget(initial,HabitUnit.TIME,"1"))
        assertEquals(35,habitTarget(initial.copy(target=35),HabitUnit.TIME,"0"))
        assertEquals(120,habitTarget(initial,HabitUnit.TIME,"2"))
        assertEquals(2,habitTarget(initial,HabitUnit.COUNT,"2"))
    }

    @Test fun numericLabelsUseTheAppLanguage() {
        assertEquals("۱۲۳",displayNumbers("1٢۳",true))
        assertEquals("123",displayNumbers("1٢۳",false))
    }

    @Test fun shortcutsAndLegacyAliasesResolveInBothLanguages(){
        for(key in listOf("tasks","ics","bedtime","guide")){
            val item=FeatureSearch.entries.single{it.id==key}
            for(fa in listOf(true,false))assertEquals(key,FeatureSearch.find(item.title(fa),fa).first().id)
        }
        assertEquals("missions",FeatureSearch.find("Missions",false).first().id)
    }

    @Test fun countdownDraftRefusesRemovedOrChangedTargets() {
        val old=EventCountdown("one","Read",LocalDate.of(2026,1,1),700)
        fun accepts(rows:List<EventCountdown>)=rows.matchesCountdownDraft(old.id,old.title,old.date.toString(),old.minute)
        assertTrue(accepts(listOf(old,old.copy(id="other"))))
        assertFalse(accepts(emptyList()))
        assertFalse(accepts(listOf(old.copy(minute=701))))
        assertFalse(accepts(listOf(old.copy(date=old.date.plusDays(1)))))
        assertFalse(accepts(listOf(old.copy(title="Write"))))
        assertTrue(emptyList<EventCountdown>().matchesCountdownDraft(null,"","",0))
    }
}
