package me.casino;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

final class Premios {
    static final int MAXIMO = 45;
    final List<Premio> lista = new ArrayList<>();
    private final CasinoPlugin plugin;
    private final File archivo;

    Premios(CasinoPlugin plugin) {
        this.plugin = plugin;
        this.archivo = new File(plugin.getDataFolder(), "premios.yml");
    }

    void cargar() {
        lista.clear();
        if (!archivo.exists()) {
            lista.add(new Premio(new ItemStack(Material.IRON_INGOT), 15, 5, false));
            lista.add(new Premio(new ItemStack(Material.GOLD_INGOT), 8, 5, false));
            lista.add(new Premio(new ItemStack(Material.EMERALD), 4, 5, false));
            lista.add(new Premio(new ItemStack(Material.DIAMOND), 2, 3, true));
            lista.add(new Premio(new ItemStack(Material.NETHERITE_INGOT), 0.5, 1, true));
            guardar();
            return;
        }
        ConfigurationSection s = YamlConfiguration.loadConfiguration(archivo).getConfigurationSection("premios");
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            ItemStack objeto = s.getItemStack(k + ".objeto");
            if (objeto == null) continue;
            lista.add(new Premio(objeto, s.getDouble(k + ".chance"), s.getInt(k + ".cantidad", 1), s.getBoolean(k + ".anunciar")));
        }
    }

    void guardar() {
        YamlConfiguration y = new YamlConfiguration();
        for (int i = 0; i < lista.size(); i++) {
            Premio p = lista.get(i);
            String k = "premios." + i + ".";
            y.set(k + "objeto", p.objeto);
            y.set(k + "chance", p.chance);
            y.set(k + "cantidad", p.cantidad);
            y.set(k + "anunciar", p.anunciar);
        }
        try {
            y.save(archivo);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar premios.yml: " + e.getMessage());
        }
    }

    double total() {
        return lista.stream().mapToDouble(p -> p.chance).sum();
    }

    /** Devuelve el premio ganado o null si pierde. Si las chances suman mas de 100 se reparten en proporcion. */
    Premio sortear() {
        double r = ThreadLocalRandom.current().nextDouble(Math.max(100, total()));
        for (Premio p : lista) {
            r -= p.chance;
            if (r < 0) return p;
        }
        return null;
    }

    ItemStack simboloAlAzar() {
        if (lista.isEmpty()) return new ItemStack(Material.COAL);
        return lista.get(ThreadLocalRandom.current().nextInt(lista.size())).objeto;
    }

    /** Tres simbolos para una tirada perdida: nunca los tres iguales. */
    ItemStack[] combinacionPerdedora() {
        ItemStack[] r = {simboloAlAzar(), simboloAlAzar(), simboloAlAzar()};
        if (r[0].isSimilar(r[1]) && r[1].isSimilar(r[2])) {
            r[2] = new ItemStack(r[0].getType() == Material.COAL ? Material.STICK : Material.COAL);
        }
        return r;
    }
}
