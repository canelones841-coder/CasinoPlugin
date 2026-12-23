package me.casino;

import org.bukkit.inventory.ItemStack;

/** Un premio: el objeto que sale en los rodillos, su probabilidad y la cantidad que entrega. */
final class Premio {
    ItemStack objeto;
    double chance;
    int cantidad;
    boolean anunciar;

    Premio(ItemStack objeto, double chance, int cantidad, boolean anunciar) {
        this.objeto = objeto.clone();
        this.objeto.setAmount(1);
        this.chance = chance;
        this.cantidad = cantidad;
        this.anunciar = anunciar;
    }
}
