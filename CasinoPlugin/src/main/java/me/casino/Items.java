package me.casino;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;

final class Items {
    static final NamespacedKey TIPO = new NamespacedKey("casino", "tipo");

    static Component texto(String t, NamedTextColor color) {
        return Component.text(t, color).decoration(TextDecoration.ITALIC, false);
    }

    static ItemStack boton(Material m, String nombre, NamedTextColor color, String... lineas) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        meta.displayName(texto(nombre, color));
        meta.lore(Arrays.stream(lineas).map(l -> texto(l, NamedTextColor.GRAY)).toList());
        i.setItemMeta(meta);
        return i;
    }

    static ItemStack modelo(String modelo, String nombre) {
        ItemStack i = new ItemStack(Material.PAPER);
        ItemMeta meta = i.getItemMeta();
        meta.setItemModel(new NamespacedKey("casino", modelo));
        meta.displayName(texto(nombre, NamedTextColor.GOLD));
        meta.getPersistentDataContainer().set(TIPO, PersistentDataType.STRING, modelo);
        i.setItemMeta(meta);
        return i;
    }

    static ItemStack moneda(int cantidad) {
        ItemStack i = modelo("moneda", "Moneda de Casino");
        i.setAmount(cantidad);
        return i;
    }

    /** Se reconoce por una marca interna, asi nadie la falsifica renombrando papel. */
    static boolean es(ItemStack i, String tipo) {
        return i != null && i.hasItemMeta()
                && tipo.equals(i.getItemMeta().getPersistentDataContainer().get(TIPO, PersistentDataType.STRING));
    }
}
