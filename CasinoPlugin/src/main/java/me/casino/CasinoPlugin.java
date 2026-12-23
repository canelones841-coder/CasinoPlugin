package me.casino;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

public final class CasinoPlugin extends JavaPlugin implements Listener {
    Premios premios;
    private Maquinas maquinas;
    private Tiradas tiradas;
    private Menu menu;
    Tiendas tiendas;
    Recetas recetas;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        premios = new Premios(this);
        premios.cargar();
        maquinas = new Maquinas(premios);
        tiradas = new Tiradas(this);
        menu = new Menu(this);
        tiendas = new Tiendas(this);
        tiendas.cargar();
        recetas = new Recetas(this);
        recetas.cargar();
        getServer().getPluginManager().registerEvents(tiendas, this);
        getServer().getPluginManager().registerEvents(recetas, this);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(menu, this);
    }

    @Override
    public void onDisable() {
        if (tiradas != null) tiradas.terminarTodas();
    }

    int costo() {
        return Math.max(1, getConfig().getInt("costo", 1));
    }

    @Override
    public boolean onCommand(CommandSender quien, Command cmd, String label, String[] args) {
        if (!quien.hasPermission("casino.admin")) {
            quien.sendMessage(Items.texto("No tienes permiso.", NamedTextColor.RED));
            return true;
        }
        String sub = args.length == 0 ? "menu" : args[0].toLowerCase();
        if (sub.equals("recargar")) {
            reloadConfig();
            premios.cargar();
            tiendas.cargar();
            recetas.cargar();
            quien.sendMessage("Casino recargado.");
            return true;
        }
        if (sub.equals("moneda")) {
            Player destino = args.length > 1 ? Bukkit.getPlayerExact(args[1])
                    : quien instanceof Player yo ? yo : null;
            int n = 1;
            try {
                if (args.length > 2) n = Math.max(1, Math.min(2304, Integer.parseInt(args[2])));
            } catch (NumberFormatException e) {
                return false;
            }
            if (destino == null) return false;
            for (int resta = n; resta > 0; resta -= 64) {
                Player d = destino;
                d.getInventory().addItem(Items.moneda(Math.min(resta, 64))).values()
                        .forEach(s -> d.getWorld().dropItem(d.getLocation(), s));
            }
            return true;
        }
        if (!(quien instanceof Player j)) return false;
        switch (sub) {
            case "menu" -> menu.abrir(j);
            case "tradeos" -> {
                if (args.length > 1) tiendas.editar(j, Tiendas.limpiar(args[1]), 0);
                else tiendas.lista(j);
            }
            case "crafteos" -> recetas.lista(j);
            case "estatua" -> {
                String nombre = args.length > 1 ? Tiendas.limpiar(args[1]) : "tienda1";
                maquinas.colocarEstatua(delante(j), nombre);
                j.sendMessage(Items.texto("Estatua colocada. Edita sus tradeos con /casino tradeos " + nombre, NamedTextColor.GREEN));
            }
            case "maquina" -> {
                maquinas.colocar(delante(j));
                j.sendMessage(Items.texto("Maquina colocada. /casino quitar para borrarla.", NamedTextColor.GREEN));
            }
            case "quitar" -> {
                Entity zona = j.getNearbyEntities(4, 4, 4).stream()
                        .filter(e -> e instanceof Interaction && Maquinas.id(e) != null)
                        .min((a, b) -> Double.compare(a.getLocation().distanceSquared(j.getLocation()),
                                b.getLocation().distanceSquared(j.getLocation())))
                        .orElse(null);
                if (zona == null || tiradas.girando(Maquinas.id(zona))) {
                    j.sendMessage(Items.texto("No hay nada libre cerca para quitar.", NamedTextColor.RED));
                } else {
                    Maquinas.partes(zona).values().forEach(Entity::remove);
                    j.sendMessage(Items.texto("Quitado.", NamedTextColor.YELLOW));
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Dos bloques delante del jugador, mirando hacia el. */
    private static Location delante(Player j) {
        Location l = j.getLocation();
        l.add(l.getDirection().setY(0).normalize().multiply(2));
        Location base = l.getBlock().getLocation().add(0.5, 0, 0.5);
        base.setYaw((Math.round(j.getLocation().getYaw() / 90f) * 90f + 180f) % 360f);
        return base;
    }

    @Override
    public List<String> onTabComplete(CommandSender quien, Command cmd, String label, String[] args) {
        if (args.length != 1) return null;
        return List.of("menu", "maquina", "estatua", "tradeos", "crafteos", "moneda", "quitar", "recargar").stream()
                .filter(s -> s.startsWith(args[0].toLowerCase())).toList();
    }

    @EventHandler
    public void alUsarMaquina(PlayerInteractEntityEvent e) {
        Entity zona = e.getRightClicked();
        if (!(zona instanceof Interaction) || Maquinas.id(zona) == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND || !e.getPlayer().hasPermission("casino.jugar")) return;
        String tienda = zona.getPersistentDataContainer().get(Maquinas.TIENDA, PersistentDataType.STRING);
        if (tienda != null) {
            tiendas.comerciar(e.getPlayer(), tienda);
            return;
        }
        tiradas.jugar(e.getPlayer(), zona);
    }

    @EventHandler
    public void alEntrar(PlayerJoinEvent e) {
        Player j = e.getPlayer();
        tiradas.entregarPendientes(j);
        recetas.ensenar(j);
        String url = getConfig().getString("resourcepack.url", "");
        if (url.isBlank()) return;
        String sha1 = getConfig().getString("resourcepack.sha1", "");
        byte[] hash = sha1.length() == 40 ? HexFormat.of().parseHex(sha1) : null;
        j.setResourcePack(url, hash, Items.texto("Texturas del casino", NamedTextColor.GOLD), false);
    }

    @EventHandler
    public void alFabricar(PrepareItemCraftEvent e) {
        if (e.getRecipe() instanceof Keyed k && k.getKey().getNamespace().equals("casino")) return;
        if (Arrays.stream(e.getInventory().getMatrix()).anyMatch((ItemStack i) -> Items.es(i, "moneda"))) {
            e.getInventory().setResult(null);
        }
    }
}
