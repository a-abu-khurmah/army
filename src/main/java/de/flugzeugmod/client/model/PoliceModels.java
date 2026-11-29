package de.flugzeugmod.client.model;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;

import static de.flugzeugmod.client.model.PlaneModels.ACCENT;
import static de.flugzeugmod.client.model.PlaneModels.DARK;
import static de.flugzeugmod.client.model.PlaneModels.FLAME;
import static de.flugzeugmod.client.model.PlaneModels.GLASS;
import static de.flugzeugmod.client.model.PlaneModels.MAIN;
import static de.flugzeugmod.client.model.PlaneModels.METAL;
import static de.flugzeugmod.client.model.PlaneModels.TIRE;
import static de.flugzeugmod.client.model.PlaneModels.WING;

/**
 * Modelle für Streifenwagen, Hubschrauber, Kampfhubschrauber, Jet, Drohne, Panzer und Absperrung.
 * Gleiche Regeln wie bei den Autos: Pixel, y nach unten, Boden y = 24, vorne = -z, 8 Farbstreifen à 64 px.
 * Im Lichtstreifen (FLAME) ist x 0–255 weißes Licht, 256–383 rot, 384–511 blau.
 */
public final class PoliceModels {
    private PoliceModels() {
    }

    private static ModelPartBuilder part(int band) {
        return ModelPartBuilder.create().uv(0, band * 64);
    }

    private static ModelPartBuilder red() {
        return ModelPartBuilder.create().uv(260, FLAME * 64);
    }

    private static ModelPartBuilder blue() {
        return ModelPartBuilder.create().uv(400, FLAME * 64);
    }

    /** Teile, die MachineModel immer erwartet – leer, wenn ein Modell sie nicht braucht. */
    private static void ensure(ModelPartData root, String... names) {
        for (String n : names) root.addChild(n, ModelPartBuilder.create(), ModelTransform.NONE);
    }

    private static void wheel(ModelPartData root, String name, float x, float y, float z, float radius, float width) {
        float hub = radius * 0.5f;
        root.addChild(name, ModelPartBuilder.create()
                        .uv(0, TIRE * 64).cuboid(-width / 2, -radius, -radius, width, radius * 2, radius * 2)
                        .uv(0, METAL * 64).cuboid(-width / 2 - 0.1f, -hub, -hub, width + 0.2f, hub * 2, hub * 2),
                ModelTransform.origin(x, y, z));
    }

    // ------------------------------------------------------------------
    //  Streifenwagen (Limousine, 4 Sitze, Lichtbalken)
    // ------------------------------------------------------------------
    public static TexturedModelData createPoliceCar() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("body_main", part(MAIN)
                .cuboid(-13, 11, -32, 26, 9, 20)     // Vorderwagen
                .cuboid(-13, 15, -12, 26, 5, 26)     // Boden
                .cuboid(-13, 11, 14, 26, 9, 18)      // Heck
                .cuboid(-13, 4, -12, 1, 11, 26)      // Tür rechts
                .cuboid(12, 4, -12, 1, 11, 26)       // Tür links
                .cuboid(-12, -8, -9, 24, 1, 21), ModelTransform.NONE); // Dach
        root.addChild("body_accent", part(ACCENT)
                .cuboid(-13.3f, 12, -31, 0.3f, 3, 62)
                .cuboid(13, 12, -31, 0.3f, 3, 62)
                .cuboid(-3, 10.8f, -31, 6, 0.2f, 18), ModelTransform.NONE);
        root.addChild("body_dark", part(DARK)
                .cuboid(-12.5f, -7, -12, 1, 11, 1)   // Säulen
                .cuboid(11.5f, -7, -12, 1, 11, 1)
                .cuboid(-12.5f, -7, 12, 1, 11, 1)
                .cuboid(11.5f, -7, 12, 1, 11, 1)
                .cuboid(-13, 17, -33, 26, 3, 1)      // Stoßstangen (mit Rammschutz)
                .cuboid(-9, 13, -34, 18, 6, 1)
                .cuboid(-13, 17, 32, 26, 3, 1)
                .cuboid(-11, 8, -11, 22, 3, 3)       // Armaturenbrett
                .cuboid(4, 5, -8, 4, 4, 1)           // Lenkrad
                .cuboid(-8, -9.5f, -2, 16, 1.5f, 4), ModelTransform.NONE); // Lichtbalken-Sockel
        root.addChild("body_interior", part(WING)
                .cuboid(2, 13, -8, 8, 2, 8).cuboid(-10, 13, -8, 8, 2, 8)
                .cuboid(2, 6, -1, 8, 7, 2).cuboid(-10, 6, -1, 8, 7, 2)
                .cuboid(-11, 13, 5, 22, 2, 8).cuboid(-11, 5, 12, 22, 8, 2), ModelTransform.NONE);
        root.addChild("body_glass", part(GLASS)
                .cuboid(-11.5f, -7, -12.5f, 23, 12, 0.5f)
                .cuboid(-11.5f, -7, 12.5f, 23, 12, 0.5f)
                .cuboid(-12.8f, -7, -11, 0.4f, 11, 23)
                .cuboid(12.4f, -7, -11, 0.4f, 11, 23), ModelTransform.NONE);
        root.addChild("body_lights", part(FLAME)
                .cuboid(-11, 13, -32.2f, 5, 2, 0.4f)
                .cuboid(6, 13, -32.2f, 5, 2, 0.4f), ModelTransform.NONE);
        root.addChild("tail_lights", red()
                .cuboid(-12, 13, 31.8f, 4, 2, 0.4f)
                .cuboid(8, 13, 31.8f, 4, 2, 0.4f), ModelTransform.NONE);
        root.addChild("siren_red", red().cuboid(-8, -11, -2, 7, 1.5f, 4), ModelTransform.NONE);
        root.addChild("siren_blue", blue().cuboid(1, -11, -2, 7, 1.5f, 4), ModelTransform.NONE);

        root.addChild("steering", ModelPartBuilder.create(), ModelTransform.NONE);
        wheel(root, "wheel_front_left", 12, 20, -21, 4, 3);
        wheel(root, "wheel_front_right", -12, 20, -21, 4, 3);
        wheel(root, "wheel_rear_left", 12, 20, 21, 4, 3);
        wheel(root, "wheel_rear_right", -12, 20, 21, 4, 3);
        return TexturedModelData.of(data, 512, 512);
    }

    // ------------------------------------------------------------------
    //  Polizeihubschrauber
    // ------------------------------------------------------------------
    public static TexturedModelData createHelicopter() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("body_main", part(MAIN)
                .cuboid(-8, 2, -18, 16, 16, 26)      // Kabine
                .cuboid(-2, 6, 8, 4, 4, 30)          // Heckausleger
                .cuboid(-0.5f, -4, 34, 1, 10, 5), ModelTransform.NONE); // Seitenleitwerk
        root.addChild("body_accent", part(ACCENT)
                .cuboid(-8.2f, 10, -18, 0.2f, 4, 26)
                .cuboid(8, 10, -18, 0.2f, 4, 26)
                .cuboid(-7, 6, 30, 14, 1, 4), ModelTransform.NONE); // Höhenleitwerk
        root.addChild("body_glass", part(GLASS)
                .cuboid(-7, 3, -23, 14, 11, 5)
                .cuboid(-8.3f, 3, -16, 0.3f, 7, 10)
                .cuboid(8, 3, -16, 0.3f, 7, 10), ModelTransform.NONE);
        root.addChild("body_dark", part(DARK)
                .cuboid(-10, 22, -17, 2, 2, 26)      // Kufen
                .cuboid(8, 22, -17, 2, 2, 26)
                .cuboid(-9, 18, -11, 1, 4, 1).cuboid(8, 18, -11, 1, 4, 1)
                .cuboid(-9, 18, 3, 1, 4, 1).cuboid(8, 18, 3, 1, 4, 1)
                .cuboid(-1.5f, -1, -4, 3, 3, 3), ModelTransform.NONE); // Rotormast
        root.addChild("searchlight", part(FLAME).cuboid(-1.5f, 18, -16, 3, 2, 3), ModelTransform.NONE);
        root.addChild("rotor", part(METAL)
                .cuboid(-42, -0.5f, -1.5f, 84, 0.5f, 3)
                .cuboid(-1.5f, -0.5f, -42, 3, 0.5f, 84), ModelTransform.origin(0, -1, -2.5f));
        root.addChild("tail_rotor", part(METAL)
                .cuboid(0, -8, -1, 0.5f, 16, 2)
                .cuboid(0, -1, -8, 0.5f, 2, 16), ModelTransform.origin(1, 0, 36));
        root.addChild("lights_a", red().cuboid(-6, 18, -4, 2, 1, 2), ModelTransform.NONE);
        root.addChild("lights_b", blue().cuboid(4, 18, -4, 2, 1, 2), ModelTransform.NONE);
        ensure(root, "prop", "turret");
        return TexturedModelData.of(data, 512, 512);
    }

    // ------------------------------------------------------------------
    //  Militär-Kampfhubschrauber (eigene Form: Tandem-Cockpit, Stummelflügel, Raketenbehälter)
    // ------------------------------------------------------------------
    public static TexturedModelData createGunship() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("body_main", part(MAIN)
                .cuboid(-5, 4, -24, 10, 12, 32)
                .cuboid(-1.5f, 6, 8, 3, 4, 34)
                .cuboid(-0.5f, -5, 38, 1, 12, 5)
                .cuboid(-7, 6, 36, 14, 1, 4)
                .cuboid(-7, 2, -2, 14, 4, 12), ModelTransform.NONE); // Triebwerksverkleidung
        root.addChild("body_glass", part(GLASS)
                .cuboid(-4, 0, -22, 8, 4, 7)
                .cuboid(-4, -2, -14, 8, 6, 8), ModelTransform.NONE);
        root.addChild("body_dark", part(DARK)
                .cuboid(-17, 10, -6, 34, 2, 8)       // Stummelflügel
                .cuboid(-18, 12, -9, 4, 4, 13)       // Raketenbehälter
                .cuboid(14, 12, -9, 4, 4, 13)
                .cuboid(-6, 20, -14, 2, 4, 2).cuboid(4, 20, -14, 2, 4, 2) // Fahrwerk
                .cuboid(-1, 20, 38, 2, 4, 2)
                .cuboid(-1.5f, -3, -5.5f, 3, 6, 3), ModelTransform.NONE);
        root.addChild("turret", part(METAL)
                .cuboid(-2, 0, -2, 4, 3, 4)
                .cuboid(-0.75f, 1, -10, 1.5f, 1.5f, 9), ModelTransform.origin(0, 16, -20));
        root.addChild("rotor", part(METAL)
                .cuboid(-44, -0.5f, -1.5f, 88, 0.5f, 3)
                .cuboid(-1.5f, -0.5f, -44, 3, 0.5f, 88), ModelTransform.origin(0, -3, -4));
        root.addChild("tail_rotor", part(METAL)
                .cuboid(0, -8, -1, 0.5f, 16, 2)
                .cuboid(0, -1, -8, 0.5f, 2, 16), ModelTransform.origin(1, 0, 40));
        root.addChild("lights_a", red().cuboid(-17.5f, 10.5f, -1, 1, 1, 1), ModelTransform.NONE);
        root.addChild("lights_b", red().cuboid(16.5f, 10.5f, -1, 1, 1, 1), ModelTransform.NONE);
        ensure(root, "prop");
        return TexturedModelData.of(data, 512, 512);
    }

    // ------------------------------------------------------------------
    //  Kampfjet (Deltaflügel, zwei Seitenleitwerke)
    // ------------------------------------------------------------------
    public static TexturedModelData createJet() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("body_main", part(MAIN)
                .cuboid(-4, 8, -36, 8, 8, 72)
                .cuboid(-3, 9.5f, -46, 6, 5, 10)
                .cuboid(-1.5f, 11, -52, 3, 2, 6)
                .cuboid(-14, 12, 28, 28, 1, 10)
                .cuboid(-6, 0, 26, 1, 9, 12)
                .cuboid(5, 0, 26, 1, 9, 12), ModelTransform.NONE);
        root.addChild("wings", part(WING)
                .cuboid(-12, 13, -14, 24, 1, 8)
                .cuboid(-22, 13, -6, 44, 1, 8)
                .cuboid(-32, 13, 2, 64, 1, 8)
                .cuboid(-38, 13, 10, 76, 1, 10), ModelTransform.NONE);
        root.addChild("body_glass", part(GLASS).cuboid(-3, 4, -30, 6, 4, 14), ModelTransform.NONE);
        root.addChild("body_dark", part(DARK)
                .cuboid(-22, 14, 4, 3, 3, 12).cuboid(19, 14, 4, 3, 3, 12)   // Bomben
                .cuboid(-30, 14, 8, 2, 2, 10).cuboid(28, 14, 8, 2, 2, 10)
                .cuboid(-6, 10, -8, 2, 5, 12).cuboid(4, 10, -8, 2, 5, 12), ModelTransform.NONE); // Lufteinläufe
        root.addChild("nozzle", part(FLAME).cuboid(-3, 9, 36, 6, 6, 1), ModelTransform.NONE);
        root.addChild("lights_a", red().cuboid(-38.5f, 12.5f, 14, 1, 1, 1), ModelTransform.NONE);
        root.addChild("lights_b", ModelPartBuilder.create().uv(150, FLAME * 64).cuboid(37.5f, 12.5f, 14, 1, 1, 1), ModelTransform.NONE);
        ensure(root, "rotor", "tail_rotor", "prop", "turret");
        return TexturedModelData.of(data, 512, 512);
    }

    // ------------------------------------------------------------------
    //  Kamikaze-Drohne (Deltaflügel, Druckpropeller hinten – das typische Mofa-Summen)
    // ------------------------------------------------------------------
    public static TexturedModelData createDrone() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("body_main", part(MAIN)
                .cuboid(-2, 18, -10, 4, 3, 20)
                .cuboid(-4, 20, -6, 8, 1, 4)
                .cuboid(-8, 20, -2, 16, 1, 4)
                .cuboid(-12, 20, 2, 24, 1, 4)
                .cuboid(-14, 20, 6, 28, 1, 4), ModelTransform.NONE);
        root.addChild("body_dark", part(DARK)
                .cuboid(-14, 16, 6, 1, 4, 4).cuboid(13, 16, 6, 1, 4, 4)   // Winglets
                .cuboid(-1.5f, 18.5f, -12, 3, 2, 2)                      // Gefechtskopf
                .cuboid(-1, 18.5f, 9.5f, 2, 2, 1), ModelTransform.NONE);
        root.addChild("prop", part(METAL)
                .cuboid(-5, -0.5f, -0.25f, 10, 1, 0.5f)
                .cuboid(-0.5f, -5, -0.25f, 1, 10, 0.5f), ModelTransform.origin(0, 19.5f, 10.8f));
        root.addChild("lights_a", red().cuboid(-0.5f, 17.5f, -4, 1, 0.5f, 1), ModelTransform.NONE);
        ensure(root, "rotor", "tail_rotor", "turret", "lights_b");
        return TexturedModelData.of(data, 512, 512);
    }

    // ------------------------------------------------------------------
    //  Räumpanzer (Ketten, drehbarer Turm)
    // ------------------------------------------------------------------
    public static TexturedModelData createTank() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("tracks", part(TIRE)
                .cuboid(-19, 15, -27, 8, 9, 54)
                .cuboid(11, 15, -27, 8, 9, 54), ModelTransform.NONE);
        root.addChild("body_main", part(MAIN)
                .cuboid(-11, 12, -26, 22, 10, 52)
                .cuboid(-17, 9, -24, 34, 5, 48)
                .cuboid(-14, 10, -30, 28, 6, 6), ModelTransform.NONE); // Räumschild-Halter
        root.addChild("body_dark", part(DARK)
                .cuboid(-18, 14, -34, 36, 8, 2)      // Räumschild
                .cuboid(-17.5f, 8, -24, 0.5f, 1, 48)
                .cuboid(17, 8, -24, 0.5f, 1, 48), ModelTransform.NONE);
        root.addChild("body_accent", part(ACCENT)
                .cuboid(-17.2f, 10, -20, 0.2f, 3, 40)
                .cuboid(17, 10, -20, 0.2f, 3, 40), ModelTransform.NONE);
        root.addChild("turret", part(MAIN)
                .cuboid(-10, -8, -10, 20, 8, 20)
                .uv(0, METAL * 64).cuboid(-1.5f, -5.5f, -36, 3, 3, 26)
                .uv(0, DARK * 64).cuboid(-3, -9, 0, 6, 1, 6), ModelTransform.origin(0, 9, 0));
        root.addChild("lights_a", red().cuboid(-13, 7, 18, 2, 2, 2), ModelTransform.NONE);
        root.addChild("lights_b", blue().cuboid(11, 7, 18, 2, 2, 2), ModelTransform.NONE);
        ensure(root, "rotor", "tail_rotor", "prop");
        return TexturedModelData.of(data, 512, 512);
    }

    // ------------------------------------------------------------------
    //  Absperrung (rot-weiß, zwei Warnleuchten)
    // ------------------------------------------------------------------
    public static TexturedModelData createBarricade() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        root.addChild("body_dark", part(DARK)
                .cuboid(-15, 8, -1, 2, 16, 2).cuboid(13, 8, -1, 2, 16, 2)
                .cuboid(-17, 22, -5, 6, 2, 10).cuboid(11, 22, -5, 6, 2, 10), ModelTransform.NONE);
        root.addChild("body_main", part(MAIN)
                .cuboid(-16, 9, -0.5f, 32, 4, 1)
                .cuboid(-16, 15, -0.5f, 32, 4, 1), ModelTransform.NONE);
        root.addChild("lights_a", red().cuboid(-15, 5, -1, 2, 3, 2), ModelTransform.NONE);
        root.addChild("lights_b", red().cuboid(13, 5, -1, 2, 3, 2), ModelTransform.NONE);
        ensure(root, "rotor", "tail_rotor", "prop", "turret");
        return TexturedModelData.of(data, 512, 512);
    }
}
