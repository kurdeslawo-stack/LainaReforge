package pl.laina.reforge.resonance;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static pl.laina.reforge.resonance.WeaponRank.*;
import static pl.laina.reforge.resonance.WeaponRank.Style.*;

class WeaponRankTest {
    @Test void allThreePathsFromPurchaseToSpecialization(){
        for(Style style:Style.values()){
            WeaponRank rank=start(style);
            int price=PURCHASE;
            Move combo=switch(style){
                case OSTRZE -> Move.cut(true);
                case KUSZA -> Move.bolt(true,144,false);
                case KOSTUR -> Move.implosion(15,1);
            };
            Move technique=switch(style){
                case OSTRZE -> Move.wave(3,false);
                case KUSZA -> Move.bolt(false,144,false);
                case KOSTUR -> Move.implosion(42,3);
            };
            Move special=switch(style){
                case OSTRZE -> Move.wave(2,true);
                case KUSZA -> Move.bolt(false,25,true);
                case KOSTUR -> Move.RETURN;
            };
            for(int i=1;i<=5;i++){
                assertEquals(i,rank.level());
                assertEquals(0,rank.points());
                var locked=rank;
                assertThrows(IllegalStateException.class,()->locked.advance(Path.NONE));
                assertSame(rank,rank.perform(Move.SECONDARY,true));
                assertSame(rank,rank.kill(true,false));
                for(int n=0;n<rank.goal();n++){
                    rank=switch(i){
                        case 1 -> rank.kill(false,true);
                        case 2 -> rank.perform(combo,false);
                        case 3 -> rank.perform(style==KUSZA&&n>=5?special:technique,false);
                        case 4 -> rank.kill(true,true);
                        default -> rank.perform(n==0?combo:n==1?special:Move.FINISH,true);
                    };
                    assertEquals(n+1,rank.points());
                }
                assertTrue(rank.ready());
                assertSame(rank,rank.kill(true,true));
                assertSame(rank,rank.perform(Move.FINISH,true));
                price+=rank.price();
                rank=rank.advance(i==5?Path.HUNTER:Path.NONE);
            }
            assertEquals(1280,price);
            assertEquals(6,rank.level());
            assertFalse(rank.ready());
            assertSame(rank,rank.perform(combo,true));
            assertSame(rank,rank.kill(true,true));
        }
    }
    @Test void stagesAreOrderedAndDoNotDoubleCredit(){
        var v=legacy(KOSTUR);
        var full=Move.implosion(42,3);
        assertSame(v,v.perform(full,false));
        assertSame(v,v.perform(Move.FINISH,true));
        var one=v.perform(full,true);
        assertEquals(1,one.points());
        assertSame(one,one.perform(Move.implosion(41,8),true));
        var two=one.perform(full,true);
        assertSame(two,two.perform(Move.FINISH,false));
        assertTrue(two.perform(Move.FINISH,true).ready());
        var bow=new WeaponRank(KUSZA,3,4,Path.NONE);
        assertSame(bow,bow.perform(Move.bolt(false,143.99,true),false));
        var five=bow.perform(Move.bolt(true,144,true),false);
        assertEquals(5,five.points());
        assertSame(five,five.perform(Move.bolt(true,625,false),false));
        assertEquals(6,five.perform(Move.bolt(false,9,true),false).points());
    }
    @Test void requireCorrectMoveAndEnemy(){
        assertFalse(Move.bolt(true,63.9,false).opening());
        assertTrue(Move.bolt(false,64,false).opening());
        assertTrue(Move.bolt(false,25,true).hunt());
        assertFalse(Move.bolt(true,143,false).hunt());
        assertFalse(Move.cut(false).hunt());
        assertTrue(Move.cut(true).hunt());
        assertTrue(Move.implosion(42,1).hunt());
        assertFalse(Move.implosion(41,5).hunt());
        assertFalse(Move.implosion(42,2).technique());
        assertTrue(Move.wave(3,false).technique());
        assertFalse(Move.wave(3,false).special());
        assertTrue(Move.wave(2,true).special());
        var rank=new WeaponRank(OSTRZE,4,0,Path.NONE);
        assertSame(rank,rank.kill(false,true));
        assertSame(rank,rank.kill(true,false));
        assertEquals(1,rank.kill(true,true).points());
    }
    @Test void migrateEveryV1AndV2ValueWithoutFreeAdvances(){
        int[][] goals={{8,4,6,10,3,0},{25,30,10,3,3,0}};
        for(var style:Style.values())for(int version=1;version<=2;version++)for(int i=1;i<=6;i++){
            int old=goals[version-1][i-1],last=-1;
            for(int n=0;n<=old;n++){
                var w=restore(style,version,i,n,i==6?Path.REAPER:Path.NONE);
                assertEquals(i<6&&n==old,w.ready());
                assertTrue(w.points()>=last);
                assertEquals(w,restore(style,SCHEMA,i,w.points(),w.path()));
                last=w.points();
            }
        }
        assertEquals(0,legacy(KUSZA).points());
        assertEquals(5,legacy(KUSZA).level());
        assertEquals(416,legacy(OSTRZE).price());
    }
    @Test void allowExactlyOneEarlyChange(){
        var last=new WeaponRank(KUSZA,5,3,Path.NONE);
        assertThrows(IllegalArgumentException.class,()->last.advance(Path.NONE));
        assertFalse(last.canSwitch(0,false));
        var hunter=last.advance(Path.HUNTER);
        var reaper=hunter.switchPath(99,false);
        assertEquals(Path.REAPER,reaper.path());
        assertEquals(KUSZA,reaper.style());
        assertThrows(IllegalStateException.class,()->hunter.switchPath(100,false));
        assertThrows(IllegalStateException.class,()->reaper.switchPath(0,true));
        assertEquals(125,hunter.ultimate(100,true,true));
        assertEquals(110,hunter.ultimate(100,false,true),.001);
        assertEquals(100,hunter.ultimate(100,false,false));
        assertEquals(100,reaper.ultimate(100,true,false));
        assertEquals(100,reaper.ultimate(100,false,true));
        assertEquals(115,reaper.ultimate(100,false,false),.001);
        assertThrows(IllegalStateException.class,()->hunter.advance(Path.REAPER));
    }
    @Test void rejectCorruptRecordsAndPreserveSockets(){
        assertEquals(0,sockets(2));assertEquals(1,sockets(3));assertEquals(2,sockets(4));
        assertThrows(IllegalArgumentException.class,()->restore(OSTRZE,4,1,0,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->restore(KOSTUR,1,4,11,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->restore(OSTRZE,2,6,1,Path.REAPER));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(KUSZA,0,0,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(KUSZA,1,21,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(KUSZA,2,-1,Path.NONE));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(KUSZA,5,0,Path.HUNTER));
        assertThrows(IllegalArgumentException.class,()->new WeaponRank(KUSZA,6,0,Path.NONE));
    }
}
