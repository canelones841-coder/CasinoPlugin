package me.casino;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Menu de administracion: lista de premios y editor de cada premio. */
final class Menu implements Listener {
    private final CasinoPlugin plugin;

    Menu(CasinoPlugin plugin) {
        this.plugin = plugin;
    }

    /** premio == null es la lista principal. */
    private static final class Vista implements InventoryHolder {
        final Premio premio;
        Inventory inv;

        Vista(Premio premio) {
            this.premio = premio;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private static String pct(double v) {
        return String.format(Locale.US, "%.1f%%", v);
    }

    void abrir(Player j) {
        Vista v = new Vista(null);
        v.inv = Bukkit.createInventory(v, 54, Items.texto("Casino - Premios", NamedTextColor.DARK_RED));
        List<Premio> lista = plugin.premios.lista;
        for (int i = 0; i < Math.min(lista.size(), Premios.MAXIMO); i++) {
            Premio p = lista.get(i);
            ItemStack icono = p.objeto.clone();
            ItemMeta meta = icono.getItemMeta();
            meta.lore(List.of(
                    Items.texto("Probabilidad: " + pct(p.chance), NamedTextColor.YELLOW),
                    Items.texto("Entrega: " + p.cantidad, NamedTextColor.AQUA),
                    Items.texto("Clic para editar", NamedTextColor.GRAY)));
            icono.setItemMeta(meta);
            v.inv.setItem(i, icono);
        }
        double total = plugin.premios.total();
        v.inv.setItem(45, Items.boton(Material.RED_DYE, "Costo -1", NamedTextColor.RED));
        v.inv.setItem(46, Items.boton(Material.SUNFLOWER, "Costo: " + plugin.costo() + " moneda(s)", NamedTextColor.GOLD));
        v.inv.setItem(47, Items.boton(Material.LIME_DYE, "Costo +1", NamedTextColor.GREEN));
        v.inv.setItem(48, Items.boton(Material.EMERALD_BLOCK, "Tradeos de estatuas", NamedTextColor.GREEN));
        v.inv.setItem(50, Items.boton(Material.CRAFTING_TABLE, "Crafteos custom", NamedTextColor.AQUA));
        v.inv.setItem(49, Items.boton(Material.BOOK, "Ganar: " + pct(Math.min(total, 100)), NamedTextColor.YELLOW,
                "Perder: " + pct(Math.max(0, 100 - total)),
                total > 100 ? "Pasaste 100%: se reparte en proporcion" : "Lo que no sumen los premios, se pierde"));
        v.inv.setItem(51, Items.boton(Material.HOPPER, "Agregar premio", NamedTextColor.GREEN,
                "Haz clic en un objeto de TU inventario", "No se te quita, solo se copia"));
        v.inv.setItem(53, Items.boton(Material.GOLD_NUGGET, "Darme 16 monedas", NamedTextColor.GOLD));
        j.openInventory(v.inv);
    }

    private void editar(Player j, Premio p) {
        Vista v = new Vista(p);
        v.inv = Bukkit.createInventory(v, 36, Items.texto("Casino - Editar premio", NamedTextColor.DARK_RED));
        v.inv.setItem(4, p.objeto);
        v.inv.setItem(9, Items.boton(Material.RED_CONCRETE, "Probabilidad -10", NamedTextColor.RED));
        v.inv.setItem(10, Items.boton(Material.RED_DYE, "Probabilidad -1", NamedTextColor.RED));
        v.inv.setItem(11, Items.boton(Material.PINK_DYE, "Probabilidad -0.1", NamedTextColor.RED));
        v.inv.setItem(13, Items.boton(Material.CLOCK, "Probabilidad: " + pct(p.chance), NamedTextColor.YELLOW));
        v.inv.setItem(15, Items.boton(Material.GREEN_DYE, "Probabilidad +0.1", NamedTextColor.GREEN));
        v.inv.setItem(16, Items.boton(Material.LIME_DYE, "Probabilidad +1", NamedTextColor.GREEN));
        v.inv.setItem(17, Items.boton(Material.LIME_CONCRETE, "Probabilidad +10", NamedTextColor.GREEN));
        v.inv.setItem(19, Items.boton(Material.RED_CONCRETE, "Cantidad -10", NamedTextColor.RED));
        v.inv.setItem(20, Items.boton(Material.RED_DYE, "Cantidad -1", NamedTextColor.RED));
        v.inv.setItem(22, Items.boton(Material.CHEST, "Cantidad: " + p.cantidad, NamedTextColor.AQUA));
        v.inv.setItem(24, Items.boton(Material.LIME_DYE, "Cantidad +1", NamedTextColor.GREEN));
        v.inv.setItem(25, Items.boton(Material.LIME_CONCRETE, "Cantidad +10", NamedTextColor.GREEN));
        v.inv.setItem(27, Items.boton(Material.ARROW, "Volver", NamedTextColor.WHITE));
        v.inv.setItem(30, Items.boton(Material.BELL, "Anunciar a todos: " + (p.anunciar ? "SI" : "NO"), NamedTextColor.GOLD));
        v.inv.setItem(32, Items.boton(Material.ITEM_FRAME, "Cambiar objeto", NamedTextColor.AQUA,
                "Haz clic en un objeto de TU inventario"));
        v.inv.setItem(35, Items.boton(Material.BARRIER, "Borrar premio", NamedTextColor.DARK_RED, "Shift + clic"));
        j.openInventory(v.inv);
    }

    @EventHandler
    public void alArrastrar(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Vista) e.setCancelled(true);
    }

    @EventHandler
    public void alHacerClic(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Vista v)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player j) || !j.hasPermission("casino.admin")) return;
        if (e.getClickedInventory() == null) return;
        if (!e.isShiftClick() && e.getClick().isKeyboardClick()) return;
        // abrir otro inventario dentro del mismo evento no es seguro: se hace en el siguiente tick
        ItemStack clicado = e.getCurrentItem() == null ? null : e.getCurrentItem().clone();
        boolean abajo = e.getClickedInventory() != e.getView().getTopInventory();
        int slot = e.getSlot();
        boolean shift = e.isShiftClick();
        if (e.getClick() == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (j.getOpenInventory().getTopInventory().getHolder() != v) return;
            if (v.premio == null) principal(j, slot, abajo, clicado);
            else editor(j, v.premio, slot, abajo, shift, clicado);
        });
    }

    private void principal(Player j, int slot, boolean abajo, ItemStack clicado) {
        List<Premio> lista = plugin.premios.lista;
        if (abajo) {
            if (clicado == null || clicado.getType().isAir()) return;
            if (lista.size() >= Premios.MAXIMO) {
                j.sendMessage(Items.texto("Maximo " + Premios.MAXIMO + " premios.", NamedTextColor.RED));
                return;
            }
            Premio p = new Premio(clicado, 1, clicado.getAmount(), false);
            lista.add(p);
            plugin.premios.guardar();
            editar(j, p);
            return;
        }
        if (slot < Math.min(lista.size(), Premios.MAXIMO)) {
            editar(j, lista.get(slot));
            return;
        }
        if (slot == 45 || slot == 47) {
            plugin.getConfig().set("costo", Math.max(1, Math.min(64, plugin.costo() + (slot == 45 ? -1 : 1))));
            plugin.saveConfig();
            abrir(j);
        }
        if (slot == 48) plugin.tiendas.lista(j);
        if (slot == 50) plugin.recetas.lista(j);
        if (slot == 53) j.getInventory().addItem(Items.moneda(16));
    }

    private void editor(Player j, Premio p, int slot, boolean abajo, boolean shift, ItemStack clicado) {
        // otro administrador pudo borrarlo o recargar
        if (!new ArrayList<>(plugin.premios.lista).contains(p)) {
            abrir(j);
            return;
        }
        if (abajo) {
            if (clicado == null || clicado.getType().isAir()) return;
            p.objeto = clicado;
            p.objeto.setAmount(1);
        } else {
            switch (slot) {
                case 9 -> chance(p, -10);
                case 10 -> chance(p, -1);
                case 11 -> chance(p, -0.1);
                case 15 -> chance(p, 0.1);
                case 16 -> chance(p, 1);
                case 17 -> chance(p, 10);
                case 19 -> cantidad(p, -10);
                case 20 -> cantidad(p, -1);
                case 24 -> cantidad(p, 1);
                case 25 -> cantidad(p, 10);
                case 30 -> p.anunciar = !p.anunciar;
                case 27 -> {
                    abrir(j);
                    return;
                }
                case 35 -> {
                    if (!shift) return;
                    plugin.premios.lista.remove(p);
                    plugin.premios.guardar();
                    abrir(j);
                    return;
                }
                default -> {
                    return;
                }
            }
        }
        plugin.premios.guardar();
        editar(j, p);
    }

    private static void chance(Premio p, double d) {
        p.chance = Math.round(Math.max(0, Math.min(100, p.chance + d)) * 10) / 10.0;
    }

    private static void cantidad(Premio p, int d) {
        p.cantidad = Math.max(1, Math.min(2304, p.cantidad + d));
    }
}
