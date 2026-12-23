package me.casino;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** La animacion de cada tirada y la entrega de premios. */
final class Tiradas {
    private final CasinoPlugin plugin;
    private final Map<String, Tirada> activas = new HashMap<>();
    private final File archivo;

    Tiradas(CasinoPlugin plugin) {
        this.plugin = plugin;
        this.archivo = new File(plugin.getDataFolder(), "pendientes.yml");
    }

    void jugar(Player j, Entity zona) {
        String id = Maquinas.id(zona);
        if (activas.containsKey(id)) {
            j.sendActionBar(Items.texto("La maquina esta girando...", NamedTextColor.YELLOW));
            return;
        }
        if (plugin.premios.lista.isEmpty()) {
            j.sendMessage(Items.texto("Esta maquina no tiene premios configurados.", NamedTextColor.RED));
            return;
        }
        int costo = plugin.costo();
        ItemStack mano = j.getInventory().getItemInMainHand();
        if (!Items.es(mano, "moneda") || mano.getAmount() < costo) {
            j.sendMessage(Items.texto("Necesitas " + costo + " moneda(s) de casino en la mano.", NamedTextColor.RED));
            return;
        }
        mano.setAmount(mano.getAmount() - costo);
        Premio p = plugin.premios.sortear();
        Tirada t = new Tirada(j.getUniqueId(), id, Maquinas.partes(zona), zona.getLocation(), p);
        activas.put(id, t);
        t.runTaskTimer(plugin, 0, 2);
    }

    boolean girando(String id) {
        return activas.containsKey(id);
    }

    void terminarTodas() {
        new ArrayList<>(activas.values()).forEach(Tirada::terminar);
    }

    /** Entrega al jugador; si no esta conectado se guarda hasta que vuelva. */
    private void entregar(UUID uuid, ItemStack objeto, int cantidad) {
        List<ItemStack> montones = new ArrayList<>();
        for (int resta = cantidad; resta > 0; resta -= objeto.getMaxStackSize()) {
            ItemStack s = objeto.clone();
            s.setAmount(Math.min(resta, objeto.getMaxStackSize()));
            montones.add(s);
        }
        Player j = Bukkit.getPlayer(uuid);
        if (j != null) {
            dar(j, montones);
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(archivo);
        List<?> antes = y.getList(uuid.toString());
        List<Object> todo = new ArrayList<>();
        if (antes != null) todo.addAll(antes);
        todo.addAll(montones);
        y.set(uuid.toString(), todo);
        guardar(y);
    }

    void entregarPendientes(Player j) {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(archivo);
        List<?> lista = y.getList(j.getUniqueId().toString());
        if (lista == null) return;
        dar(j, lista.stream().filter(o -> o instanceof ItemStack).map(o -> (ItemStack) o).toList());
        y.set(j.getUniqueId().toString(), null);
        guardar(y);
    }

    private void dar(Player j, List<ItemStack> items) {
        for (ItemStack s : items) {
            j.getInventory().addItem(s).values().forEach(sobra -> j.getWorld().dropItem(j.getLocation(), sobra));
        }
    }

    private void guardar(YamlConfiguration y) {
        try {
            y.save(archivo);
        } catch (IOException e) {
            plugin.getLogger().severe("No se pudo guardar pendientes.yml: " + e.getMessage());
        }
    }

    private final class Tirada extends BukkitRunnable {
        private final UUID jugador;
        private final String id;
        private final Map<String, Entity> partes;
        private final Location lugar;
        private final Premio premio;
        private final ItemStack[] resultado;
        private int paso;

        Tirada(UUID jugador, String id, Map<String, Entity> partes, Location lugar, Premio premio) {
            this.jugador = jugador;
            this.id = id;
            this.partes = partes;
            this.lugar = lugar;
            this.premio = premio == null ? null
                    : new Premio(premio.objeto, premio.chance, premio.cantidad, premio.anunciar);
            this.resultado = premio == null ? plugin.premios.combinacionPerdedora()
                    : new ItemStack[]{premio.objeto, premio.objeto, premio.objeto};
        }

        @Override
        public void run() {
            if (paso == 0) {
                palanca(40);
                sonido(Sound.BLOCK_LEVER_CLICK, 0.6f);
            }
            if (paso == 5) palanca(0);
            // los rodillos frenan en los pasos 20, 28 y 36
            for (int i = 0; i < 3; i++) {
                int fin = 20 + i * 8;
                if (paso < fin) rodillo(i, plugin.premios.simboloAlAzar());
                if (paso == fin) {
                    rodillo(i, resultado[i]);
                    sonido(Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f + i * 0.2f);
                }
            }
            if (paso < 36 && paso % 2 == 0) sonido(Sound.UI_BUTTON_CLICK, 1.6f);
            if (paso++ >= 36) terminar();
        }

        void terminar() {
            if (activas.remove(id) == null) return;
            cancel();
            palanca(0);
            for (int i = 0; i < 3; i++) rodillo(i, resultado[i]);
            Player j = Bukkit.getPlayer(jugador);
            if (premio == null) {
                sonido(Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f);
                if (j != null) j.sendActionBar(Items.texto("Sin premio, suerte la proxima.", NamedTextColor.GRAY));
                return;
            }
            entregar(jugador, premio.objeto, premio.cantidad);
            sonido(Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f);
            lugar.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, lugar.clone().add(0, 2, 0), 60, 0.5, 0.5, 0.5, 0.3);
            if (j != null) {
                Component mensaje = Items.texto("Ganaste " + premio.cantidad + " x ", NamedTextColor.GREEN)
                        .append(premio.objeto.effectiveName());
                j.sendMessage(mensaje);
                if (premio.anunciar) {
                    Bukkit.broadcast(Items.texto("[Casino] " + j.getName() + " se llevo " + premio.cantidad + " x ", NamedTextColor.GOLD)
                            .append(premio.objeto.effectiveName()));
                }
            }
        }

        private void palanca(float grados) {
            if (partes.get("palanca") instanceof ItemDisplay d && d.isValid()) Maquinas.palanca(d, grados);
        }

        private void rodillo(int i, ItemStack s) {
            if (partes.get("rodillo" + i) instanceof ItemDisplay d && d.isValid()) d.setItemStack(s);
        }

        private void sonido(Sound s, float tono) {
            lugar.getWorld().playSound(lugar, s, 0.8f, tono);
        }
    }
}
