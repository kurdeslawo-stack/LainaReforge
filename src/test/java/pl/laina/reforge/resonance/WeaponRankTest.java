package pl.laina.reforge.resonance;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static pl.laina.reforge.resonance.WeaponRank.*;

class WeaponRankTest {
    @Test void allFiveMissionsMustBeCompletedAndPurchasedSeparately(){
        WeaponRank w=NEW;
        int cost=0;
        for(int i=1;i<=5;i++){
            int goal=w.goal();
            assertEquals(i,w.level());
            assertEquals(0,w.points());
            assertSame(w,w.credit(Task.COMPLETE));
            WeaponRank locked=w;
            assertThrows(IllegalStateException.class,()->locked.advance(Path.NONE));
            for(int j=0;j<goal;j++)w=w.credit(w.task());
            assertTrue(w.ready());
            assertSame(w,w.credit(w.task()));
            cost+=w.price();
            w=w.advance(i==5?Path.HUNTER:Path.NONE);
        }
        assertEquals(992,cost);
        assertFalse(w.ready());
        assertSame(w,w.credit(Task.COMPLETE));
    }
    @Test void requireOnePermanentSpecializationOnlyOnLastStep(){
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(1,8,Path.NONE).advance(Path.HUNTER));
        var last=new WeaponRank(5,3,Path.NONE);
        assertThrows(IllegalArgumentException.class,()->last.advance(Path.NONE));
        var hunter=last.advance(Path.HUNTER);
        var reaper=last.advance(Path.REAPER);
        assertEquals(110,hunter.ultimate(88,true));
        assertEquals(88,hunter.ultimate(88,false));
        assertEquals(88,reaper.ultimate(88,true));
        assertEquals(101.2,reaper.ultimate(88,false),.001);
        assertThrows(IllegalStateException.class,()->hunter.advance(Path.REAPER));
    }
    @Test void rejectCorruptRecords(){
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(0,0,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(7,0,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(1,9,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(5,-1,Path.NONE));
    }
    @Test void existingWeaponsKeepUltimateButDoNotSkipTheFinalMission(){
        assertEquals(5,LEGACY.level());
        assertEquals(Task.ULTIMATE,LEGACY.task());
        assertFalse(LEGACY.ready());
        assertEquals(512,LEGACY.price());
    }
}
