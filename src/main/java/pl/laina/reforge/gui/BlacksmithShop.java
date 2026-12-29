package pl.laina.reforge.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import pl.laina.reforge.LainaReforgePlugin;
import pl.laina.reforge.rules.RecyclingDecision;
import pl.laina.reforge.rules.RecyclingRulesEngine;
import pl.laina.reforge.service.CurrencyService;
import pl.laina.reforge.service.InventoryStorage;
import pl.laina.reforge.service.TransactionLogService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BlacksmithShop implements Listener {
    private static final int SIZE = 54;
    private static final int BACK = 45;
    private static final int BALANCE = 49;
    private static final int MAX_OFFERS = 45;
    private static final int MAX_PRICE = 2304;
    private final LainaReforgePlugin plugin;
    private final RecyclerMenu recycler;
    private final CurrencyService currency;
    private final RecyclingRulesEngine rules;
    private final TransactionLogService transactions;
    private final Path file;
    private final Offer debt=new Offer("dlug_smierci",512,pl.laina.reforge.resonance.DeathDebt.make());
    private final List<Offer> weapons = java.util.stream.Stream.of(
            pl.laina.reforge.resonance.Relic.OSTRZE, pl.laina.reforge.resonance.Relic.KUSZA,
            pl.laina.reforge.resonance.Relic.KOSTUR)
            .map(type -> new Offer("rezonans_"+type.name(),pl.laina.reforge.resonance.Relic.WEAPON_PRICE,type.make())).toList();

    private boolean weaponEnabled(Player p,Offer offer){
        return plugin.resonancePilot() && p.hasPermission("lainareforge.admin")
            && weapons.stream().anyMatch(w->w==offer)
            && offers.stream().noneMatch(o->o.id().equalsIgnoreCase(offer.id()));
    }

    private boolean debtEnabled(Player p) {
        return plugin.resonancePilot() && p.hasPermission("lainareforge.admin") && offers.size()<MAX_OFFERS
                && offers.stream().noneMatch(o->o.id().equals(debt.id()));
    }
    private List<Offer> offers = List.of();

    public BlacksmithShop(LainaReforgePlugin plugin, RecyclerMenu recycler, CurrencyService currency,
                          RecyclingRulesEngine rules, TransactionLogService transactions) {
        this.plugin = plugin;
        this.recycler = recycler;
        this.currency = currency;
        this.rules = rules;
        this.transactions = transactions;
        file = plugin.getDataFolder().toPath().resolve("shop.yml");
        if (Files.notExists(file)) {
            plugin.saveResource("shop.yml", false);
        }
        reload();
    }

    public boolean reload() {
        try {
            offers = readOffers(readFile());
            closeOpenMenus();
            plugin.getLogger().info("Sklep kowala: wczytano " + offers.size() + " ofert.");
            return true;
        } catch (IOException | InvalidConfigurationException | IllegalArgumentException exception) {
            plugin.getLogger().warning("Nie wczytano sklepu kowala: " + exception.getMessage());
            return false;
        }
    }

    public boolean saveOffer(Player player, String id, int price) {
        if (!id.matches("[a-z0-9_-]{1,40}") || price < 1 || price > MAX_PRICE) {
            player.sendMessage(text("Podaj ID (a-z, 0-9, _ lub -) i cenę 1–" + MAX_PRICE + ".", NamedTextColor.RED));
            return false;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir() || currency.isPluginCurrency(held)) {
            player.sendMessage(text("Weź do ręki przedmiot, który chcesz sprzedawać.", NamedTextColor.RED));
            return false;
        }
        Path temporary = null;
        try {
            YamlConfiguration config = readFile();
            String path = "offers." + id;
            config.set(path, null);
            config.set(path + ".price", price);
            config.set(path + ".reward", held.clone());
            List<Offer> candidate = readOffers(config);
            temporary = Files.createTempFile(file.getParent(), "shop-", ".yml");
            config.save(temporary.toFile());
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            offers = candidate;
            closeOpenMenus();
            player.sendMessage(text("Zapisano ofertę " + id + " za " + price + " odłamków.", NamedTextColor.GREEN));
            return true;
        } catch (IOException | InvalidConfigurationException | IllegalArgumentException exception) {
            player.sendMessage(text("Oferta nie została zapisana: " + exception.getMessage(), NamedTextColor.RED));
            return false;
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException exception) {
                    plugin.getLogger().warning("Nie usunięto tymczasowego pliku sklepu: " + exception.getMessage());
                }
            }
        }
    }

    private YamlConfiguration readFile() throws IOException, InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.load(file.toFile());
        return config;
    }

    private List<Offer> readOffers(YamlConfiguration config) {
        ConfigurationSection section = config.getConfigurationSection("offers");
        if (section == null) {
            throw new IllegalArgumentException("Brak sekcji offers.");
        }
        if (section.getKeys(false).size() > MAX_OFFERS) {
            throw new IllegalArgumentException("Sklep mieści najwyżej " + MAX_OFFERS + " ofert.");
        }
        List<Offer> result = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            ConfigurationSection value = section.getConfigurationSection(id);
            if (value == null || !value.isInt("price")) {
                throw new IllegalArgumentException(id + ": podaj całkowitą cenę.");
            }
            int price = value.getInt("price");
            ItemStack reward = value.getItemStack("reward");
            if (reward == null && !value.contains("reward")) {
                Material material = Material.matchMaterial(value.getString("material", ""));
                int amount = value.getInt("amount", 1);
                if (material == null || !material.isItem() || material.isAir()
                        || !value.isInt("amount") && value.contains("amount")
                        || amount < 1 || amount > material.getMaxStackSize()) {
                    throw new IllegalArgumentException(id + ": niepoprawny przedmiot lub ilość.");
                }
                reward = new ItemStack(material, amount);
            }
            if (reward == null || reward.getType().isAir() || reward.getAmount() < 1
                    || reward.getAmount() > reward.getMaxStackSize() || currency.isPluginCurrency(reward)
                    || price < 1 || price > MAX_PRICE) {
                throw new IllegalArgumentException(id + ": niepoprawna cena albo nagroda.");
            }
            if (wouldRefundPrice(reward, price)) {
                throw new IllegalArgumentException(id + ": recykling nagrody zwraca jej cenę lub więcej.");
            }
            result.add(new Offer(id, price, reward.clone()));
        }
        return List.copyOf(result);
    }

    public void open(Player player) {
        Holder holder = new Holder();
        Inventory inventory = Bukkit.createInventory(holder, SIZE, Component.text("Sklep kowala"));
        holder.inventory = inventory;
        List<Offer> visible=new ArrayList<>(offers);
        if(debtEnabled(player))visible.add(debt);
        for (Offer offer : visible) {
            if (!wouldRefundPrice(offer.reward(), offer.price())) {
                int slot = holder.slots.size();
                holder.slots.put(slot, offer);
                inventory.setItem(slot, icon(offer.reward(), text("Cena: " + offer.price() + " odłamków",
                        NamedTextColor.LIGHT_PURPLE), text("Lewy przycisk: kup", NamedTextColor.GRAY)));
            }
        }
        ItemStack back = new ItemStack(Material.ARROW);
        back.editMeta(meta -> meta.displayName(text("Wróć do recyklera", NamedTextColor.AQUA)));
        inventory.setItem(BACK, back);
        if (player.hasPermission("lainareforge.admin") && plugin.resonancePilot()) {
            for(int i=0;i<weapons.size();i++){
                Offer offer=weapons.get(i);
                if(!weaponEnabled(player,offer)||wouldRefundPrice(offer.reward(),offer.price()))continue;
                holder.slots.put(46+i,offer);
                inventory.setItem(46+i,icon(offer.reward(),text("Kup • "+offer.price()+" odłamków • poziom I",NamedTextColor.GOLD)));
            }
            inventory.setItem(51, icon(new ItemStack(Material.ANVIL), text("Misja i awans broni w ręce", NamedTextColor.GOLD)));
            inventory.setItem(53, icon(new ItemStack(Material.ECHO_SHARD), text("Rezonans • sala testowa", NamedTextColor.AQUA)));
            inventory.setItem(52, icon(new ItemStack(Material.ENCHANTED_BOOK), text("Matryca • aktywuj profil w ręce", NamedTextColor.GOLD)));
        }
        updateBalance(player, inventory);
        if (holder.slots.isEmpty()) {
            ItemStack empty = new ItemStack(Material.BARRIER);
            empty.editMeta(meta -> meta.displayName(text("Brak dostępnych ofert", NamedTextColor.YELLOW)));
            inventory.setItem(22, empty);
        }
        player.openInventory(inventory);
    }

    private void updateBalance(Player player, Inventory inventory) {
        int balance = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (currency.isShard(stack)) {
                balance += stack.getAmount();
            }
        }
        inventory.setItem(BALANCE, icon(currency.createShard(1), text("Masz: " + balance, NamedTextColor.AQUA)));
    }

    private ItemStack icon(ItemStack base, Component... lines) {
        ItemStack icon = base.clone();
        ItemMeta meta = icon.getItemMeta();
        List<Component> lore = meta.lore();
        List<Component> updated = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
        updated.addAll(List.of(lines));
        meta.lore(updated);
        icon.setItemMeta(meta);
        return icon;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Holder holder)) {
            return;
        }
        // Do not allow transferring any shop icon, including via hotbar or double-click.
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || event.getClick() != ClickType.LEFT
                || !event.getCursor().getType().isAir() || !player.hasPermission("lainareforge.use")) {
            return;
        }
        if ((event.getRawSlot() >= 51 && event.getRawSlot() <= 53) && plugin.resonancePilot()
                && player.hasPermission("lainareforge.admin")) {
            int button = event.getRawSlot();
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.getOpenInventory().getTopInventory() != holder.inventory) return;
                player.closeInventory();
                player.performCommand(button == 53 ? "rezonans" : button==51 ? "rezonans ulepsz" : "rezonans matryca");
            });
            return;
        }
        if (event.getRawSlot() == BACK) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline() && player.getOpenInventory().getTopInventory() == holder.inventory
                        && player.hasPermission("lainareforge.use")) {
                    recycler.open(player);
                }
            });
            return;
        }
        Offer offer = holder.slots.get(event.getRawSlot());
        if (offer != null) {
            buy(player, holder, offer);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Holder) {
            event.setCancelled(true);
        }
    }

    private void buy(Player player, Holder holder, Offer offer) {
        if ((offer==debt?!debtEnabled(player):!offers.contains(offer)&&!weaponEnabled(player,offer)) || wouldRefundPrice(offer.reward(), offer.price())) {
            player.sendMessage(text("Oferta się zmieniła. Otwórz sklep ponownie.", NamedTextColor.RED));
            return;
        }
        InventoryStorage inventory = new InventoryStorage(player.getInventory());
        if (!inventory.withdraw(offer.price(), currency::isShard)) {
            player.sendMessage(text("Masz za mało odłamków.", NamedTextColor.RED));
            return;
        }
        if (!inventory.add(pl.laina.reforge.resonance.Relic.fresh(offer.reward(),player), offer.reward().getAmount())) {
            player.sendMessage(text("Zrób miejsce w ekwipunku. Odłamki nie zostały pobrane.", NamedTextColor.RED));
            return;
        }
        inventory.commit();
        transactions.logPurchase(player, offer.id(), offer.price(), offer.reward().getAmount());
        player.sendMessage(text("Kupiono ", NamedTextColor.GREEN).append(offer.reward().effectiveName()));
        updateBalance(player, holder.inventory);
    }

    private boolean wouldRefundPrice(ItemStack reward, int price) {
        RecyclingDecision decision = rules.evaluate(reward);
        return decision.recyclable() && (long) decision.shardValue() * reward.getAmount() >= price;
    }

    public void closeOpenMenus() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Holder) {
                player.closeInventory();
            }
        }
    }

    private static Component text(String value, NamedTextColor color) {
        return Component.text(value, color).decoration(TextDecoration.ITALIC, false);
    }

    private record Offer(String id, int price, ItemStack reward) {
    }

    private static final class Holder implements InventoryHolder {
        private final Map<Integer, Offer> slots = new LinkedHashMap<>();
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
