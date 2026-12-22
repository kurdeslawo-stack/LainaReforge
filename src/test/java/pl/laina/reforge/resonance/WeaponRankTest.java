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
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(1,25,Path.NONE).advance(Path.HUNTER));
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
    @Test void migrateWithoutSkippingOrLosingFinishedMissions(){
        int[] old={8,4,6,10,3};
        for(int i=1;i<=5;i++){
            int goal=new WeaponRank(i,0,Path.NONE).goal();
            assertEquals(goal,migrate(i,old[i-1]));
            for(int n=0;n<old[i-1];n++)assertTrue(migrate(i,n)<goal);
        }
        assertEquals(0,migrate(6,0));
        assertThrows(IllegalArgumentException.class,()->migrate(4,11));
    }
    @Test void cosmeticMasteryAndSockets(){
        assertEquals(0,sockets(2));assertEquals(1,sockets(3));assertEquals(2,sockets(4));
        assertEquals(10,mastery(reward(99,false)));
        assertEquals(1000,reward(997,true));
        assertEquals(100,mastery(1001));
        assertEquals(1,mastery(reward(0,true)));
    }
    @Test void rejectCorruptRecords(){
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(0,0,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(7,0,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(1,26,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(5,-1,Path.NONE));
    }
    @Test void existingWeaponsKeepUltimateButDoNotSkipTheFinalMission(){
        assertEquals(5,LEGACY.level());
        assertEquals(Task.ULTIMATE,LEGACY.task());
        assertFalse(LEGACY.ready());
        assertEquals(512,LEGACY.price());
    }
}
