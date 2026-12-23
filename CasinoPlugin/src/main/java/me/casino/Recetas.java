package me.casino;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Crafteos propios para la mesa de crafteo. */
final class Recetas implements Listener {
    private static final int[] REJILLA = {1, 2, 3, 10, 11, 12, 19, 20, 21};
    private static final int RESULTADO = 15;
    private final CasinoPlugin plugin;
    private final File archivo;
    /** 9 ingredientes + el resultado. */
    private final Map<String, ItemStack[]> recetas = new TreeMap<>();
    private final List<NamespacedKey> registradas = new ArrayList<>();

    Recetas(CasinoPlugin plugin) {
        this.plugin = plugin;
        this.archivo = new File(plugin.getDataFolder(), "recetas.yml");
    }

    /** nombre null = lista de recetas. */
    private static final class Vista implements InventoryHolder {
        final String nombre;
        Inventory inv;

        Vista(String nombre) {
            this.nombre = nombre;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    void cargar() {
        recetas.clear();
        ConfigurationSection s = YamlConfiguration.loadConfiguration(archivo).getConfigurationSection("recetas");
        if (s != null) {
            for (String nombre : s.getKeys(false)) {
                ItemStack[] r = new ItemStack[10];
                for (int i = 0; i < 10; i++) r[i] = s.getItemStack(nombre + "." + i);
                recetas.put(nombre, r);
            }
        }
        registrar();
    }

    private void guardar() {
        YamlConfiguration y = new YamlConfiguration();
        recetas.forEach((nombre, r) -> {
            y.createSection("recetas." + nombre);
            for (int i = 0; i < 10; i++) y.set("recetas." + nombre + "." + i, r[i]);
        });
        try {
            y.save(archivo);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar recetas.yml: " + e.getMessage());
        }
    }

    private void registrar() {
        registradas.forEach(Bukkit::removeRecipe);
        registradas.clear();
        recetas.forEach((nombre, r) -> {
            if (r[9] == null) return;
            // se recorta la rejilla para que la forma funcione en cualquier esquina
            int minF = 3, maxF = -1, minC = 3, maxC = -1;
            for (int i = 0; i < 9; i++) {
                if (r[i] == null) continue;
                minF = Math.min(minF, i / 3);
                maxF = Math.max(maxF, i / 3);
                minC = Math.min(minC, i % 3);
                maxC = Math.max(maxC, i % 3);
            }
            if (maxF < 0) return;
            String[] forma = new String[maxF - minF + 1];
            for (int f = minF; f <= maxF; f++) {
                StringBuilder linea = new StringBuilder();
                for (int c = minC; c <= maxC; c++) {
                    linea.append(r[f * 3 + c] == null ? ' ' : (char) ('a' + f * 3 + c));
                }
                forma[f - minF] = linea.toString();
            }
            NamespacedKey clave = new NamespacedKey("casino", nombre);
            ShapedRecipe receta = new ShapedRecipe(clave, r[9].clone());
            receta.shape(forma);
            for (int i = 0; i < 9; i++) {
                if (r[i] == null) continue;
                ItemStack uno = r[i].clone();
                uno.setAmount(1);
                receta.setIngredient((char) ('a' + i), new RecipeChoice.ExactChoice(uno));
            }
            try {
                if (Bukkit.addRecipe(receta)) registradas.add(clave);
            } catch (IllegalStateException | IllegalArgumentException e) {
                plugin.getLogger().warning("Receta " + nombre + " no valida: " + e.getMessage());
            }
        });
        Bukkit.updateRecipes();
        Bukkit.getOnlinePlayers().forEach(this::ensenar);
    }

    /** Para que aparezcan en el libro de recetas. */
    void ensenar(Player j) {
        j.discoverRecipes(registradas);
    }

    void lista(Player j) {
        Vista v = new Vista(null);
        v.inv = Bukkit.createInventory(v, 54, Items.texto("Crafteos custom", NamedTextColor.DARK_AQUA));
        int i = 0;
        for (Map.Entry<String, ItemStack[]> en : recetas.entrySet()) {
            if (i >= 45) break;
            ItemStack r = en.getValue()[9];
            v.inv.setItem(i++, r != null ? r : Items.boton(Material.PAPER, en.getKey() + " (sin resultado)", NamedTextColor.GRAY));
        }
        v.inv.setItem(45, Items.boton(Material.ARROW, "Volver", NamedTextColor.WHITE));
        v.inv.setItem(49, Items.boton(Material.LIME_DYE, "Nuevo crafteo", NamedTextColor.GREEN));
        j.openInventory(v.inv);
    }

    private void editar(Player j, String nombre) {
        ItemStack[] r = recetas.computeIfAbsent(nombre, n -> new ItemStack[10]);
        Vista v = new Vista(nombre);
        v.inv = Bukkit.createInventory(v, 36, Items.texto("Crafteo: " + nombre, NamedTextColor.DARK_AQUA));
        ItemStack fondo = Items.boton(Material.BLACK_STAINED_GLASS_PANE, " ", NamedTextColor.GRAY);
        for (int i = 0; i < 36; i++) v.inv.setItem(i, fondo);
        for (int i = 0; i < 9; i++) v.inv.setItem(REJILLA[i], r[i]);
        v.inv.setItem(RESULTADO, r[9]);
        v.inv.setItem(13, Items.boton(Material.ARROW, "=>", NamedTextColor.GRAY, "A la derecha: el resultado"));
        v.inv.setItem(27, Items.boton(Material.ARROW, "Guardar y volver", NamedTextColor.WHITE));
        v.inv.setItem(35, Items.boton(Material.BARRIER, "Borrar crafteo", NamedTextColor.DARK_RED, "Clic derecho"));
        j.openInventory(v.inv);
    }

    @EventHandler
    public void alArrastrar(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Vista) e.setCancelled(true);
    }

    @EventHandler
    public void alCerrar(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Vista v && v.nombre != null) registrar();
    }

    @EventHandler
    public void alHacerClic(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Vista v)) return;
        if (!Fantasma.filtrar(e)) return;
        if (!(e.getWhoClicked() instanceof Player j) || !j.hasPermission("casino.admin")) return;
        int slot = e.getSlot();
        if (v.nombre == null) {
            List<String> nombres = new ArrayList<>(recetas.keySet());
            if (slot < Math.min(45, nombres.size())) luego(() -> editar(j, nombres.get(slot)));
            else if (slot == 45) luego(() -> plugin.getServer().dispatchCommand(j, "casino menu"));
            else if (slot == 49) {
                int n = 1;
                while (recetas.containsKey("receta" + n)) n++;
                String nuevo = "receta" + n;
                luego(() -> editar(j, nuevo));
            }
            return;
        }
        if (slot == 27) {
            luego(() -> lista(j));
            return;
        }
        if (slot == 35) {
            if (!e.isRightClick()) return;
            recetas.remove(v.nombre);
            guardar();
            luego(() -> lista(j));
            return;
        }
        int indice = slot == RESULTADO ? 9 : -1;
        for (int i = 0; i < 9; i++) if (REJILLA[i] == slot) indice = i;
        ItemStack[] r = recetas.get(v.nombre);
        if (indice < 0 || r == null) return;
        r[indice] = Fantasma.copia(e.getCursor());
        if (r[indice] != null && indice < 9) r[indice].setAmount(1);
        v.inv.setItem(slot, r[indice]);
        guardar();
    }

    private void luego(Runnable r) {
        Bukkit.getScheduler().runTask(plugin, r);
    }
}
