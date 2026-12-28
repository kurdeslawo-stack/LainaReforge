package pl.laina.reforge.resonance;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static pl.laina.reforge.resonance.WeaponRank.Style.*;
import static pl.laina.reforge.resonance.Duet.Reaction.*;

class ForgeExpansionTest {
    private final UUID a=UUID.randomUUID(), b=UUID.randomUUID(), c=UUID.randomUUID();
    private final UUID target=UUID.randomUUID(), other=UUID.randomUUID();

    @Test void noHealthChargeWithoutBonus(){
        assertFalse(Curse.BLOOD.plan(1,4,false).allowed());
        assertFalse(Curse.BLOOD.plan(1,20,true).allowed());
        assertEquals(0,Curse.BLOOD.plan(1,1,false).hp());
        assertEquals(new Curse.Cast(true,1.2,4),Curse.BLOOD.plan(1,5,false));
        assertEquals(new Curse.Cast(true,1.5,4),Curse.BLOOD.plan(1.38,20,false));
        assertEquals(new Curse.Cast(true,1.5,0),Curse.BLOOD.plan(1.5,20,false));
        assertEquals(new Curse.Cast(true,1,0),Curse.NONE.plan(1,1,true));
    }
    @Test void pactChangesThresholdAndLockoutOnlyForFlux(){
        assertEquals(Curse.NONE,Curse.read("invalid"));
        for(var pact:Curse.values()){
            assertEquals(pact,Curse.read(pact.name()));
            assertEquals(pact==Curse.UNSTABLE?80:100,pact.threshold());
            for(int lock:List.of(50,120))assertEquals(lock+(pact==Curse.UNSTABLE?60:0),pact.lockout(lock));
        }
    }
    @Test void duetPairsAreSymmetric(){
        assertEquals(ARC,pair(OSTRZE,KUSZA));
        assertEquals(VORTEX,pair(KOSTUR,OSTRZE));
        assertEquals(STORM,pair(KUSZA,KOSTUR));
        for(var left:WeaponRank.Style.values())for(var right:WeaponRank.Style.values()){
            if(left==right)assertThrows(IllegalArgumentException.class,()->pair(left,right));
            else assertEquals(pair(left,right),pair(right,left));
        }
    }
    @Test void requireTwoWieldersSameTargetAndWindow(){
        var d=new Duet();
        assertNull(d.hit(0,target,a,OSTRZE,id->true));
        assertNull(d.hit(1,target,a,KUSZA,id->true));
        assertNull(d.hit(2,target,b,KUSZA,id->true));
        assertNull(d.hit(3,other,c,KOSTUR,id->true));
        assertNull(d.hit(43,target,c,KOSTUR,id->true));
        assertEquals(new Duet.Match(c,VORTEX),d.hit(83,target,a,OSTRZE,id->true));
    }
    @Test void departingOrIneligiblePartnerCannotActivate(){
        var d=new Duet();
        d.hit(5,target,a,OSTRZE,id->true);
        assertNull(d.hit(6,target,b,KUSZA,id->false));
        d.leave(b);
        assertNull(d.hit(7,target,c,KOSTUR,id->true));
        d.expire(48);
        assertNull(d.hit(48,target,b,KUSZA,id->true));
    }
    @Test void cooldownProtectsBothPlayersAndTarget(){
        var d=new Duet();
        var fourth=UUID.randomUUID();
        d.hit(10,target,a,OSTRZE,id->true);
        assertEquals(new Duet.Match(a,ARC),d.hit(15,target,b,KUSZA,id->true));
        assertNull(d.hit(16,target,c,OSTRZE,id->true));
        assertNull(d.hit(17,target,fourth,KOSTUR,id->true));
        assertNull(d.hit(180,other,c,OSTRZE,id->true));
        assertNull(d.hit(214,other,a,KUSZA,id->true));
        assertNull(d.hit(214,other,b,KOSTUR,id->true));
        d.expire(215);
        assertEquals(new Duet.Match(c,VORTEX),d.hit(215,other,b,KOSTUR,id->true));
    }
    @Test void duplicateDiscoveryNeverErasesRecyclingStamp(){
        var album=new Album(List.of());
        String d="diamond_pickaxe:2350341",n="netherite_pickaxe:2350341";
        assertTrue(album.record(d,false));
        assertFalse(album.record(d,false));
        assertTrue(album.visible(d,Album.Filter.FOUND));
        assertTrue(album.visible(n,Album.Filter.MISSING));
        assertTrue(album.record(d,true));
        assertFalse(album.record(d,true));
        assertFalse(album.record(d,false));
        assertTrue(album.record(n,true));
        var reloaded=new Album(album.save());
        assertEquals(2,reloaded.save().size());
        assertTrue(reloaded.visible(d,Album.Filter.MELTED));
        assertTrue(reloaded.visible(n,Album.Filter.FOUND));
        assertEquals(album.save(),reloaded.save());
    }
    @Test void searchableByNameWikiIdAndModel(){
        var tile=new Album.Exhibit("apple:2350430","consumable","Wiśnia","cherry","Wiśnia");
        assertTrue(tile.matches("WIŚNIA"));
        assertTrue(tile.matches("cherry"));
        assertTrue(tile.matches("2350430"));
        assertFalse(tile.matches("armour"));
        assertEquals(1,Album.pages(0));
        assertEquals(1,Album.pages(36));
        assertEquals(2,Album.pages(37));
        assertEquals(49,Album.pages(1757));
        assertEquals("Kustosz Lainy",Album.title(1757,1757));
        assertEquals("Archiwista",Album.title(500,1757));
    }
}
