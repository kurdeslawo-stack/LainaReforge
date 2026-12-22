package pl.laina.reforge.resonance;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BalanceTest {
    @Test void cappedBonus(){assertEquals(0,Balance.bonus(-1));assertEquals(4.8,Balance.bonus(8),.001);assertEquals(9,Balance.bonus(16));assertEquals(9,Balance.bonus(50));}
    @Test void shieldCapacity(){assertEquals(6,Balance.capacity(false));assertEquals(10,Balance.capacity(true));}
    @Test void shieldCannotHealOrOverdraw(){assertEquals(0,Balance.block(6,-2));assertEquals(0,Balance.block(-1,4));assertEquals(1.8,Balance.block(6,3),1e-8);assertEquals(6,Balance.block(6,20));}
    @Test void scaling(){assertEquals(1200,Balance.hp(1));assertEquals(1920,Balance.hp(2));assertEquals(3360,Balance.hp(4));assertEquals(3360,Balance.hp(5));}
    @Test void plates(){assertTrue(Balance.onMark(-1.5,1.5));assertFalse(Balance.onMark(1.501,0));}
    @Test void matrix(){assertEquals(1.1,Balance.multiplier(0,1),.0001);assertEquals(1,Balance.multiplier(0,.3));assertEquals(1.4,Balance.multiplier(1,.32),.0001);assertEquals(1,Balance.multiplier(1,.81));}
    @Test void batchWork(){
        assertEquals(160,Balance.workDelay(160,3));
        assertEquals(80,Balance.workDelay(160,4));
        assertEquals(30,Balance.workDelay(60,9));
    }
    @Test void vortex(){
        assertEquals(14,Balance.implosion(-1,-1));
        assertEquals(28,Balance.implosion(42,0));
        assertEquals(42,Balance.implosion(300,50));
        assertEquals(160,Balance.vortexCooldown(-2));
        assertEquals(112,Balance.vortexCooldown(40));
    }
    @Test void artefactStats(){
        assertEquals(24,Balance.vortexRange(-2));
        assertEquals(36,Balance.vortexRange(12));
        assertEquals(35,Balance.implosion(42,10));
        assertEquals(136,Balance.vortexCooldown(5));
    }
    @Test void boltBonuses(){
        assertEquals(11,Balance.bolt(1,false,false,1));
        assertEquals(13,Balance.bolt(5,false,false,1));
        assertEquals(21,Balance.bolt(5,true,false,1));
        assertEquals(34.25,Balance.bolt(6,true,true,1.25));
    }
    @Test void bossLimits(){
        assertEquals(12.5,Balance.allowance(false,true,250,1));
        assertEquals(44,Balance.allowance(false,true,1000,1));
        assertEquals(55,Balance.allowance(false,true,1000,1.25));
        assertEquals(60,Balance.allowance(false,true,250000,1.25*1.5));
        assertEquals(10,Balance.allowance(true,false,250,1.5));
        assertEquals(80,Balance.allowance(false,false,20,1));
    }
    @Test void magic(){assertEquals(4.6,Balance.width(3),.0001);assertEquals(6,Balance.width(10));assertEquals(420,Balance.cooldown(10));assertEquals(546,Balance.cooldown(3));assertEquals(160,Balance.duration(20));assertEquals(112,Balance.duration(2));}
}
