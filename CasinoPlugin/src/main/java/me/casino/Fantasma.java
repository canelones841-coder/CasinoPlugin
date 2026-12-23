package me.casino;

import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/** Casillas "fantasma": guardan una copia de lo que llevas en el cursor, sin quitar ni duplicar objetos. */
final class Fantasma {
    /** Cancela los clics que moverian objetos. Devuelve true si el clic fue en el menu de arriba. */
    static boolean filtrar(InventoryClickEvent e) {
        boolean arriba = e.getClickedInventory() == e.getView().getTopInventory();
        if (arriba || e.isShiftClick() || e.getClick() == ClickType.DOUBLE_CLICK) e.setCancelled(true);
        return arriba && (e.getClick() == ClickType.LEFT || e.getClick() == ClickType.RIGHT);
    }

    static ItemStack copia(ItemStack cursor) {
        return cursor == null || cursor.getType().isAir() ? null : cursor.clone();
    }
}
