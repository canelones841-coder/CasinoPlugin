package me.casino;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantRecipe;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Tradeos de las estatuas. Cada tienda tiene un nombre y sus propios tradeos. */
final class Tiendas implements Listener {
    /** 10 tradeos por pagina (5 filas, 2 por fila). Cada tradeo ocupa 3 posiciones: pago, pago, resultado. */
    private static final int POR_PAGINA = 10;
    private final CasinoPlugin plugin;
    private final File archivo;
    private final Map<String, Map<Integer, ItemStack[]>> tiendas = new TreeMap<>();

    Tiendas(CasinoPlugin plugin) {
        this.plugin = plugin;
        this.archivo = new File(plugin.getDataFolder(), "tiendas.yml");
    }

    /** pagina -1 = lista de tiendas. */
    private static final class Vista implements InventoryHolder {
        final String tienda;
        final int pagina;
        Inventory inv;

        Vista(String tienda, int pagina) {
            this.tienda = tienda;
            this.pagina = pagina;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    static String limpiar(String nombre) {
        String n = nombre.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        return n.isEmpty() ? "tienda1" : n;
    }

    void cargar() {
        tiendas.clear();
        ConfigurationSection s = YamlConfiguration.loadConfiguration(archivo).getConfigurationSection("tiendas");
        if (s == null) return;
        for (String nombre : s.getKeys(false)) {
            Map<Integer, ItemStack[]> t = new TreeMap<>();
            ConfigurationSection c = s.getConfigurationSection(nombre);
            if (c != null) {
                for (String k : c.getKeys(false)) {
                    t.put(Integer.parseInt(k), new ItemStack[]{
                            c.getItemStack(k + ".a"), c.getItemStack(k + ".b"), c.getItemStack(k + ".r")});
                }
            }
            tiendas.put(nombre, t);
        }
    }

    private void guardar() {
        YamlConfiguration y = new YamlConfiguration();
        tiendas.forEach((nombre, t) -> {
            y.createSection("tiendas." + nombre);
            t.forEach((i, v) -> {
                String k = "tiendas." + nombre + "." + i + ".";
                y.set(k + "a", v[0]);
                y.set(k + "b", v[1]);
                y.set(k + "r", v[2]);
            });
        });
        try {
            y.save(archivo);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar tiendas.yml: " + e.getMessage());
        }
    }

    void comerciar(Player j, String nombre) {
        List<MerchantRecipe> ofertas = new ArrayList<>();
        for (ItemStack[] v : tiendas.getOrDefault(nombre, Map.of()).values()) {
            if (v[2] == null || (v[0] == null && v[1] == null)) continue;
            MerchantRecipe r = new MerchantRecipe(v[2].clone(), Integer.MAX_VALUE);
            r.setExperienceReward(false);
            if (v[0] != null) r.addIngredient(v[0].clone());
            if (v[1] != null) r.addIngredient(v[1].clone());
            ofertas.add(r);
        }
        if (ofertas.isEmpty()) {
            j.sendMessage(Items.texto("Esta estatua todavia no tiene tradeos.", NamedTextColor.GRAY));
            return;
        }
        Merchant m = Bukkit.createMerchant(Items.texto("Estatua: " + nombre, NamedTextColor.DARK_RED));
        m.setRecipes(ofertas);
        j.openMerchant(m, true);
    }

    void lista(Player j) {
        Vista v = new Vista(null, -1);
        v.inv = Bukkit.createInventory(v, 54, Items.texto("Tiendas", NamedTextColor.DARK_GREEN));
        int i = 0;
        for (String nombre : tiendas.keySet()) {
            if (i >= 45) break;
            v.inv.setItem(i++, Items.boton(Material.EMERALD, nombre, NamedTextColor.GREEN,
                    "Clic para editar", "Colocar: /casino estatua " + nombre));
        }
        v.inv.setItem(49, Items.boton(Material.LIME_DYE, "Nueva tienda", NamedTextColor.GREEN));
        v.inv.setItem(45, Items.boton(Material.ARROW, "Volver", NamedTextColor.WHITE));
        j.openInventory(v.inv);
    }

    private static int casilla(int fila, int columna, int parte) {
        return fila * 9 + columna * 5 + (parte == 2 ? 3 : parte);
    }

    void editar(Player j, String nombre, int pagina) {
        Map<Integer, ItemStack[]> t = tiendas.computeIfAbsent(nombre, n -> new TreeMap<>());
        guardar();
        Vista v = new Vista(nombre, pagina);
        v.inv = Bukkit.createInventory(v, 54, Items.texto("Tradeos de " + nombre + " - " + (pagina + 1), NamedTextColor.DARK_GREEN));
        for (int fila = 0; fila < 5; fila++) {
            v.inv.setItem(fila * 9 + 4, Items.boton(Material.BLACK_STAINED_GLASS_PANE, " ", NamedTextColor.GRAY));
            for (int c = 0; c < 2; c++) {
                v.inv.setItem(fila * 9 + c * 5 + 2, Items.boton(Material.ARROW, "=>", NamedTextColor.GRAY));
                ItemStack[] o = t.get(pagina * POR_PAGINA + fila * 2 + c);
                if (o == null) continue;
                for (int p = 0; p < 3; p++) v.inv.setItem(casilla(fila, c, p), o[p]);
            }
        }
        v.inv.setItem(45, Items.boton(Material.BARRIER, "Volver a tiendas", NamedTextColor.WHITE));
        v.inv.setItem(48, Items.boton(Material.SPECTRAL_ARROW, "Pagina anterior", NamedTextColor.YELLOW));
        v.inv.setItem(50, Items.boton(Material.SPECTRAL_ARROW, "Pagina siguiente", NamedTextColor.YELLOW));
        j.openInventory(v.inv);
    }

    @EventHandler
    public void alArrastrar(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Vista) e.setCancelled(true);
    }

    @EventHandler
    public void alHacerClic(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Vista v)) return;
        if (!Fantasma.filtrar(e)) return;
        if (!(e.getWhoClicked() instanceof Player j) || !j.hasPermission("casino.admin")) return;
        int slot = e.getSlot();
        if (v.pagina < 0) {
            List<String> nombres = new ArrayList<>(tiendas.keySet());
            if (slot < Math.min(45, nombres.size())) luego(() -> editar(j, nombres.get(slot), 0));
            else if (slot == 45) luego(() -> plugin.getServer().dispatchCommand(j, "casino menu"));
            else if (slot == 49) {
                int n = 1;
                while (tiendas.containsKey("tienda" + n)) n++;
                String nuevo = "tienda" + n;
                luego(() -> editar(j, nuevo, 0));
            }
            return;
        }
        if (slot >= 45) {
            if (slot == 45) luego(() -> lista(j));
            if (slot == 48 && v.pagina > 0) luego(() -> editar(j, v.tienda, v.pagina - 1));
            if (slot == 50 && v.pagina < 9) luego(() -> editar(j, v.tienda, v.pagina + 1));
            return;
        }
        for (int c = 0; c < 2; c++) {
            for (int p = 0; p < 3; p++) {
                if (slot != casilla(slot / 9, c, p)) continue;
                int indice = v.pagina * POR_PAGINA + (slot / 9) * 2 + c;
                Map<Integer, ItemStack[]> t = tiendas.computeIfAbsent(v.tienda, n -> new TreeMap<>());
                ItemStack[] o = t.computeIfAbsent(indice, n -> new ItemStack[3]);
                o[p] = Fantasma.copia(e.getCursor());
                v.inv.setItem(slot, o[p]);
                if (o[0] == null && o[1] == null && o[2] == null) t.remove(indice);
                guardar();
                return;
            }
        }
    }

    private void luego(Runnable r) {
        Bukkit.getScheduler().runTask(plugin, r);
    }
}
