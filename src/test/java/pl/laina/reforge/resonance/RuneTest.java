package pl.laina.reforge.resonance;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuneTest {
    @Test void allPairsAreReversibleAndRejectAThirdSocket(){
        for(var first:Rune.values())for(var second:Rune.values()){
            if(first==second)continue;
            int both=Rune.toggle(Rune.toggle(0,first),second);
            assertEquals(2,Integer.bitCount(both));
            assertEquals(first.bit(),Rune.toggle(both,second));
            for(var third:Rune.values())if(third!=first&&third!=second)
                assertEquals(both,Rune.toggle(both,third));
        }
    }

    @Test void overloadIsCappedAndNeverReducesTheBaseUltimate(){
        assertEquals(1,Rune.scale(0));
        assertEquals(1.25,Rune.scale(125));
        assertEquals(1.5,Rune.scale(200));
    }

    @Test void persistedBitsAreStable(){
        assertEquals(1,Rune.ECHO.bit());
        assertEquals(2,Rune.REVENGE.bit());
        assertEquals(4,Rune.OVERLOAD.bit());
        assertEquals(8,Rune.OFFERING.bit());
        assertEquals(16,Rune.ETERNITY.bit());
    }
}
