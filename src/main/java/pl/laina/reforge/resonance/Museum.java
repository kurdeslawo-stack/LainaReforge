package pl.laina.reforge.resonance;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.net.URLEncoder;
import net.kyori.adventure.text.event.ClickEvent;
import java.util.*;
import net.kyori.adventure.text.Component;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import pl.laina.reforge.LainaReforgePlugin;
import pl.laina.reforge.runtime.RuntimeItemIdentityResolver;
import static pl.laina.reforge.resonance.Album.*;

/** Read-only album. Discovery is purely cosmetic and never changes recycling decisions. */
public final class Museum implements Listener {
    private static final NamespacedKey KEY=Relic.key("museum_v1");
    private static final List<String> TYPES=List.of("","weapon","bow","armor","tool","material","consumable","misc");
    private static final List<String> LABELS=List.of("Wszystko","Broń","Łuki","Zbroje","Narzędzia","Materiały","Żywność","Pozostałe");
    private static final List<Material> ICONS=List.of(Material.BOOKSHELF,Material.DIAMOND_SWORD,Material.BOW,
        Material.IRON_CHESTPLATE,Material.IRON_PICKAXE,Material.AMETHYST_SHARD,Material.APPLE,Material.CHEST);
    private final LainaReforgePlugin plugin;
    private final RuntimeItemIdentityResolver ids;
    private final Map<String,Exhibit> catalog=new LinkedHashMap<>();

    public Museum(LainaReforgePlugin plugin,RuntimeItemIdentityResolver ids){
        this.plugin=plugin;
        this.ids=ids;
        try(var stream=Objects.requireNonNull(plugin.getResource("items.yml"));
            var reader=new InputStreamReader(stream,StandardCharsets.UTF_8)){
            catalog.putAll(loadCatalog(reader));
        }catch(IOException|RuntimeException ex){
            catalog.clear();
            plugin.getLogger().warning("Nie można wczytać muzeum • "+ex.getMessage());
        }
    }
    static Map<String,Exhibit> loadCatalog(Reader reader){
        Map<String,Exhibit> rows=new LinkedHashMap<>();
        var root=Objects.requireNonNull(YamlConfiguration.loadConfiguration(reader).getConfigurationSection("items"));
        for(String key:root.getKeys(false)){
            var entry=root.getConfigurationSection(key);
            if(entry==null||!key.equals(entry.getString("material")+":"+entry.getInt("cmd")))continue;
            rows.put(key,new Exhibit(key,entry.getString("type","misc"),entry.getString("name",""),
                entry.getString("model",key),entry.getString("wiki","")));
        }
        return rows;
    }
    private boolean enabled(Player p){return plugin.resonancePilot()&&Forge.tester(p)&&!catalog.isEmpty();}
    private Album read(Player p){
        return new Album(p.getPersistentDataContainer().getOrDefault(KEY,PersistentDataType.LIST.strings(),List.of()));
    }
    private void update(Player p,Collection<String> keys,boolean recycle){
        if(!enabled(p))return;
        var album=read(p);
        int changes=0;
        for(var key:keys)if(catalog.containsKey(key)&&album.record(key,recycle))changes++;
        if(changes>0){
            p.getPersistentDataContainer().set(KEY,PersistentDataType.LIST.strings(),album.save());
            p.sendMessage("§6✦ Muzeum • "+(recycle?"nowe pieczęcie przetopu":"nowe odkrycia")+" • "+changes);
        }else if(!recycle)p.sendMessage("§7Brak nowych wpisów. Liczą się przedmioty z katalogu Lainy.");
    }
    public void recycled(Player p,Set<String> keys){
        // Payout has already committed. A cosmetic album failure must not interrupt closing the recycler.
        try{update(p,keys,true);}
        catch(IllegalArgumentException ex){plugin.getLogger().warning("Nie udało się dodać pieczęci przetopu • "+ex.getMessage());}
    }
    private void scan(Player p){
        var keys=new HashSet<String>();
        for(var item:p.getInventory().getContents()){
            if(item==null||item.getType().isAir())continue;
            ids.identifyRuntime(item).ifPresent(identity->keys.add(identity.key()));
        }
        update(p,keys,false);
    }
    private static final class Gallery implements InventoryHolder {
        final Inventory inventory;
        final int tab,page;
        final Filter filter;
        final String query;
        final Map<Integer,Exhibit> links=new HashMap<>();
        boolean busy;
        Gallery(int tab,int page,Filter filter,String query){
            this.tab=tab;this.page=page;this.filter=filter;this.query=query;
            inventory=Bukkit.createInventory(this,54,Component.text("Muzeum • "+LABELS.get(tab)));
        }
        public Inventory getInventory(){return inventory;}
    }
    private static ItemStack icon(Material type,String name,int rgb,String... lore){
        var item=new ItemStack(type);
        item.editMeta(meta->{
            meta.displayName(Relic.line(name,rgb));
            meta.lore(Arrays.stream(lore).filter(s->!s.isBlank()).map(s->Relic.line(s,0xb7bdd0)).toList());
        });
        return item;
    }
    private static ItemStack exhibit(Exhibit entry,Album album){
        String hint=entry.wiki().isBlank()?"":"Kliknij, aby otrzymać link do wiki";
        if(album.visible(entry.id(),Filter.MISSING))
            return icon(Material.GRAY_DYE,"◇ "+entry.title(),0xaaaabc,"Nieodkryty • znajdź przedmiot i przeskanuj ekwipunek",entry.id(),hint);
        boolean gold=album.visible(entry.id(),Filter.MELTED);
        var material=Material.matchMaterial(entry.id().split(":")[0]);
        var tile=icon(material!=null&&material.isItem()&&!material.isAir()?material:Material.PAPER,
            (gold?"✦ ":"✓ ")+entry.title(),gold?0xffc963:0x6aeee4,gold?"Pieczęć przetopu":"Odkryto w ekwipunku",
            entry.id(),entry.wiki().isBlank()?"":"Wiki • "+entry.wiki().replace('_',' '),hint);
        tile.editMeta(meta->{
            meta.setCustomModelData(Integer.parseInt(entry.id().split(":")[1]));
            meta.setEnchantmentGlintOverride(gold);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        });
        return tile;
    }
    public void open(Player p,String query){show(p,0,0,Filter.ALL,query.strip());}
    private void show(Player p,int tab,int page,Filter filter,String query){
        if(!enabled(p)){p.sendMessage("§eMuzeum jest niedostępne.");return;}
        Album album=read(p);
        var rows=new ArrayList<Exhibit>();
        int[] totals=new int[TYPES.size()],found=new int[TYPES.size()];
        for(var entry:catalog.values()){
            boolean seen=album.visible(entry.id(),Filter.FOUND);
            int category=TYPES.indexOf(entry.type());
            totals[0]++;
            if(seen)found[0]++;
            if(category>0){totals[category]++;if(seen)found[category]++;}
            if((tab==0||tab==category)&&album.visible(entry.id(),filter)&&entry.matches(query))rows.add(entry);
        }
        int last=pages(rows.size())-1;
        page=Math.clamp(page,0,last);
        var menu=new Gallery(tab,page,filter,query);
        var inv=menu.inventory;
        for(int i=0;i<TYPES.size();i++)inv.setItem(i,icon(ICONS.get(i),(i==tab?"◆ ":"")+LABELS.get(i),
            i==tab?0xffc963:0x6aeee4,"Odkryto • "+found[i]+" / "+totals[i]));
        inv.setItem(8,icon(Material.NETHER_STAR,title(found[0],totals[0]),0xffc963,
            found[0]+" / "+totals[0]+" • "+found[0]*100/totals[0]+"%","Tytuły • 10, 100, 500 i cały katalog","Złota pieczęć • udane przetopienie"));
        for(int i=0;i<PAGE&&page*PAGE+i<rows.size();i++){
            var entry=rows.get(page*PAGE+i);
            inv.setItem(9+i,exhibit(entry,album));
            if(!entry.wiki().isBlank())menu.links.put(9+i,entry);
        }
        if(rows.isEmpty())inv.setItem(22,icon(Material.BARRIER,"Brak wyników",0xf29380,"Zmień filtr lub wyczyść wyszukiwanie."));
        if(page>0)inv.setItem(45,icon(Material.ARROW,"Poprzednia strona",0x6aeee4));
        inv.setItem(47,icon(Material.COMPASS,filter.label,0x6aeee4,"Kliknij, aby zmienić filtr","Strona "+(page+1)+" / "+(last+1)));
        inv.setItem(49,icon(Material.SPYGLASS,"Odkryj przedmioty",0xffc963,"Kliknij, aby przeskanować ekwipunek.","Przedmioty zostają u Ciebie.","Odkrycie nie oznacza zgody na przetopienie."));
        inv.setItem(51,icon(Material.NAME_TAG,query.isBlank()?"Wyszukaj":query,0x6aeee4,"/rezonans muzeum <nazwa lub ID>","Kliknij, aby wyczyścić wyszukiwanie."));
        if(page<last)inv.setItem(53,icon(Material.ARROW,"Następna strona",0x6aeee4));
        p.openInventory(inv);
    }
    @EventHandler public void drag(InventoryDragEvent e){
        if(e.getView().getTopInventory().getHolder() instanceof Gallery)e.setCancelled(true);
    }
    @EventHandler public void click(InventoryClickEvent e){
        if(!(e.getView().getTopInventory().getHolder() instanceof Gallery g))return;
        e.setCancelled(true);
        int slot=e.getRawSlot();
        if(g.busy||!(e.getWhoClicked() instanceof Player p)||e.getClick()!=ClickType.LEFT||
           !e.getCursor().getType().isAir()||slot<0||slot>=54||g.inventory.getItem(slot)==null||
           slot>=8&&slot!=45&&slot!=47&&slot!=49&&slot!=51&&slot!=53&&!g.links.containsKey(slot))return;
        g.busy=true;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||!enabled(p)||p.getOpenInventory().getTopInventory()!=g.inventory)return;
            var entry=g.links.get(slot);
            if(entry!=null){
                p.closeInventory();
                String url="https://wiki.laina.pl/index.php?title="+URLEncoder.encode(entry.wiki(),StandardCharsets.UTF_8);
                p.sendMessage(Relic.line("↗ Wiki Laina.PL • "+entry.title(),0x6aeee4).clickEvent(ClickEvent.openUrl(url)));
                return;
            }
            if(slot==49)scan(p);
            int page=switch(slot){case 45 -> g.page-1;case 53 -> g.page+1;case 49 -> g.page;default -> 0;};
            show(p,slot<8?slot:g.tab,page,slot==47?g.filter.next():g.filter,slot==51?"":g.query);
        });
    }
    public void close(){
        for(Player p:Bukkit.getOnlinePlayers())if(p.getOpenInventory().getTopInventory().getHolder() instanceof Gallery)p.closeInventory();
    }
}
