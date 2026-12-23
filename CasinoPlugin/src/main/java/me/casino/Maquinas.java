package me.casino;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Construye las maquinas con entidades: mueble, palanca, 3 simbolos y una zona para hacer clic. */
final class Maquinas {
    static final NamespacedKey ID = new NamespacedKey("casino", "maquina");
    static final NamespacedKey PARTE = new NamespacedKey("casino", "parte");
    static final NamespacedKey TIENDA = new NamespacedKey("casino", "tienda");
    /** Tamano: 1.0 = 16 unidades de Blockbench por bloque. */
    private static final double K = 0.8;
    private final Premios premios;

    Maquinas(Premios premios) {
        this.premios = premios;
    }

    /** Pasa un punto del .bbmodel a una posicion del mundo. */
    private static Location punto(Location base, double px, double py, double pz) {
        double x = -K * px / 16, z = -K * pz / 16;
        double a = Math.toRadians(base.getYaw());
        return base.clone().add(x * Math.cos(a) - z * Math.sin(a), K * py / 16, x * Math.sin(a) + z * Math.cos(a));
    }

    void colocar(Location base) {
        String id = UUID.randomUUID().toString();
        float e = (float) (K / 0.5);
        Location centro = base.clone().add(0, e / 2, 0);
        pieza(centro, id, "mueble", Items.modelo("maquina", "Maquina"), new Vector3f(e, e, e));
        pieza(punto(base, 12.6, 20, 2), id, "palanca", Items.modelo("palanca", "Palanca"), new Vector3f(e, e, e));
        double[] x = {-6.65, 0, 6.65};
        for (int i = 0; i < 3; i++) {
            // vistos de frente, el rodillo 0 queda a la izquierda
            pieza(punto(base, -x[i], 23.2, -10.1), id, "rodillo" + i, premios.simboloAlAzar(), new Vector3f(0.26f, 0.26f, 0.03f));
        }
        base.getWorld().spawn(base, Interaction.class, z -> {
            z.setInteractionWidth(1.3f);
            z.setInteractionHeight(2.6f);
            marcar(z, id, "zona");
        });
    }

    /** La estatua usa las mismas marcas que la maquina, asi /casino quitar sirve para las dos. */
    void colocarEstatua(Location base, String tienda) {
        String id = UUID.randomUUID().toString();
        float e = (float) (K / 0.5);
        pieza(base.clone().add(0, e / 2, 0), id, "mueble", Items.modelo("estatua", "Estatua"), new Vector3f(e, e, e));
        base.getWorld().spawn(base, Interaction.class, z -> {
            z.setInteractionWidth(1.2f);
            z.setInteractionHeight(2.1f);
            marcar(z, id, "zona");
            z.getPersistentDataContainer().set(TIENDA, PersistentDataType.STRING, tienda);
        });
    }

    private void pieza(Location donde, String id, String parte, ItemStack item, Vector3f escala) {
        donde.getWorld().spawn(donde, ItemDisplay.class, d -> {
            d.setItemStack(item);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), escala, new Quaternionf()));
            d.setBrightness(new Display.Brightness(15, 15));
            marcar(d, id, parte);
        });
    }

    private static void marcar(Entity e, String id, String parte) {
        e.setPersistent(true);
        e.getPersistentDataContainer().set(ID, PersistentDataType.STRING, id);
        e.getPersistentDataContainer().set(PARTE, PersistentDataType.STRING, parte);
    }

    static String id(Entity e) {
        return e.getPersistentDataContainer().get(ID, PersistentDataType.STRING);
    }

    static Map<String, Entity> partes(Entity zona) {
        Map<String, Entity> r = new HashMap<>();
        String id = id(zona);
        for (Entity e : zona.getNearbyEntities(4, 4, 4)) {
            if (id.equals(id(e))) r.put(e.getPersistentDataContainer().get(PARTE, PersistentDataType.STRING), e);
        }
        r.put("zona", zona);
        return r;
    }

    static void palanca(ItemDisplay d, float grados) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(6);
        Transformation t = d.getTransformation();
        d.setTransformation(new Transformation(t.getTranslation(),
                new Quaternionf().rotateX((float) Math.toRadians(grados)), t.getScale(), t.getRightRotation()));
    }
}
