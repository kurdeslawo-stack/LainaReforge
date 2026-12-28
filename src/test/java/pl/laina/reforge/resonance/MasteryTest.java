package pl.laina.reforge.resonance;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static pl.laina.reforge.resonance.WeaponRank.*;
import static pl.laina.reforge.resonance.Mastery.*;
import static pl.laina.reforge.resonance.Mastery.EnemyTier.*;

class MasteryTest {
    @Test void oneRewardPerTierAndNoOverflow(){
        assertEquals(1,classify(false,false,false,false).xp);
        assertEquals(3,classify(false,true,false,false).xp);
        assertEquals(15,classify(true,true,false,false).xp);
        assertEquals(25,classify(true,true,true,false).xp);
        assertEquals(40,classify(true,true,true,true).xp);
        assertFalse(ELITE.boss());
        assertTrue(RAID.boss());
        assertTrue(EVENT.boss());
        assertEquals(1000,add(990,EVENT.xp));
        assertEquals(1000,add(999,Integer.MAX_VALUE));
        assertEquals(0,level(-5));
        assertEquals(1,level(19));
        assertEquals(100,level(1001));
    }
    @Test void dailyCardsPayOnlyOnceEvenAfterReloadOrTrade(){
        for(var style:Style.values()){
            var cards=Daily.read(100,null,style);
            int paid=0;
            for(int i=0;i<100;i++){
                var move=switch(style){
                    case OSTRZE -> i%2==0?Move.cut(true):Move.wave(3,true);
                    case KUSZA -> Move.bolt(true,144,true);
                    case KOSTUR -> i%2==0?Move.implosion(42,3):Move.RETURN;
                };
                var next=cards.apply(style,move);
                paid+=next.earned(style)-cards.earned(style);
                cards=Daily.read(100,next.save(),style);
                assertEquals(next,cards);
                assertTrue(paid<=50);
            }
            assertEquals(50,paid);
            assertEquals(50,Daily.read(99,cards.save(),style).earned(style));
            assertEquals(0,Daily.read(101,cards.save(),style).earned(style));
            assertEquals(0,Daily.read(100,null,style).earned(style));
        }
    }
    @Test void killsOrUltimatesCannotFarmTechniqueBonuses(){
        for(var style:Style.values()){
            var cards=Daily.read(51,new int[]{51,0,0,0},style);
            for(var move:new Move[]{Move.BASIC,Move.SECONDARY,Move.FINISH})assertEquals(cards,cards.apply(style,move));
        }
    }
    @Test void thresholdsAreOrderedAndNeverMoreThanTenLevelsApart(){
        int previous=0;
        for(var reward:Reward.values()){
            assertTrue(reward.level>previous&&reward.level<=previous+10);
            assertEquals(reward.label(),Reward.next(previous));
            previous=reward.level;
        }
        assertEquals(100,previous);
        assertEquals(14,Reward.values().length);
    }
}
