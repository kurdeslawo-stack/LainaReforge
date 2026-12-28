package pl.laina.reforge.resonance;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MuseumCatalogTest {
    @Test void catalogIndexesDistinctBaseMaterialsAndWikiNames() throws Exception {
        try(var stream=getClass().getResourceAsStream("/items.yml")){
            assertNotNull(stream);
            var catalog=Museum.loadCatalog(new InputStreamReader(stream,StandardCharsets.UTF_8));
            assertTrue(catalog.size()>1000);
            var diamond=catalog.get("diamond_pickaxe:2350341");
            var netherite=catalog.get("netherite_pickaxe:2350341");
            assertEquals("Sculkowy Kilof",diamond.title());
            assertEquals("Sculkowy_Kilof",netherite.wiki());
            assertNotEquals(diamond.id(),netherite.id());
            assertEquals("tool",diamond.type());
            assertTrue(catalog.values().stream().allMatch(row->!row.title().isBlank()));
        }
    }
}
