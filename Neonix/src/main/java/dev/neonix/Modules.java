package dev.neonix;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;

public final class Modules {
    // HUD
    public static final Module WATERMARK = new Module("watermark", "Watermark", "HUD", true);
    public static final Module ARRAYLIST = new Module("arraylist", "ArrayList", "HUD", true);
    public static final Module INFO = new Module("info", "Info Panel", "HUD", true);
    public static final Module KEYSTROKES = new Module("keystrokes", "Keystrokes + CPS", "HUD", true);
    public static final Module TARGET = new Module("targethud", "Target HUD", "HUD", true);
    public static final Module ARMOR = new Module("armor", "Armor & Totems", "HUD", true);
    public static final Module POTIONS = new Module("potions", "Potion HUD", "HUD", true);

    // Render
    public static final Module FULLBRIGHT = new Module("fullbright", "Fullbright", "Render", true);
    public static final Module ZOOM = new Module("zoom", "Zoom", "Render", true);
    public static final Module VIGNETTE = new Module("vignette", "Low HP Vignette", "Render", true);

    // Combat
    public static final Module HITMARKERS = new Module("hitmarkers", "Hit Markers", "Combat", true);
    public static final Module HITPARTICLES = new Module("hitparticles", "Hit Particles", "Combat", true)
            .modes("Crit", "Hearts", "Flame", "Stars", "Cherry", "Neon");
    public static final Module AUTOSPRINT = new Module("autosprint", "AutoSprint", "Combat", true);
    public static final Module DUEL = new Module("duel", "Duel Tracker", "Combat", true);

    // Extras
    public static final Module JUMPCIRCLES = new Module("jumpcircles", "Jump Circles", "Render", true)
            .modes("Normal", "Big", "Double");
    public static final Module TRAIL = new Module("trail", "Trail", "Render", true)
            .modes("Ribbon", "Neon", "Flame", "Hearts", "Notes", "Stars", "Cherry");
    public static final Module CROSSHAIR = new Module("crosshair", "Crosshair", "Render", true);
    public static final Module CLOCK = new Module("clock", "Clock & Session", "HUD", true);
    public static final Module DURABILITY = new Module("durability", "Durability Alert", "HUD", true);

    // Kill effects
    public static final Module KILLBOLT = new Module("killbolt", "Kill: Lightning", "Render", true);
    public static final Module KILLSOULS = new Module("killsouls", "Kill: Souls", "Render", false);
    public static final Module KILLWAVE = new Module("killwave", "Kill: Shockwave", "Render", false);

    // World
    public static final Module SKY = new Module("sky", "Custom Sky", "World", false)
            .modes("Theme", "Aurora", "Rainbow", "Sakura", "Sunset", "Midnight", "Matrix", "Blood");
    public static final Module FOG = new Module("fog", "Sky Fog", "World", false);
    public static final Module TIME = new Module("time", "Time Changer", "World", false)
            .modes("Day", "Sunset", "Night", "Midnight", "Sunrise", "Timelapse");
    public static final Module WEATHER = new Module("weather", "Weather", "World", false)
            .modes("Clear", "Rain");
    public static final Module AMBIENCE = new Module("ambience", "Ambient Particles", "World", false)
            .modes("Fireflies", "Snow", "Cherry", "Stars", "Souls", "Neon");
    public static final Module METEORS = new Module("meteors", "Shooting Stars", "World", false);

    // Cosmetic (seen in third person)
    public static final Module HAT = new Module("hat", "China Hat", "Cosmetic", false);
    public static final Module HALO = new Module("halo", "Halo", "Cosmetic", false);
    public static final Module WINGS = new Module("wings", "Wings", "Cosmetic", false);
    public static final Module AURA = new Module("aura", "Aura", "Cosmetic", false);

    public static final Module GPS = new Module("gps", "GPS Compass", "HUD", true);

    // 3D effects
    public static final Module HITBURST = new Module("hitburst", "Hit Burst", "Combat", true);
    public static final Module OUTLINE = new Module("outline", "Block Outline", "Render", true);
    public static final Module AURORA = new Module("aurora", "Aurora", "World", false);
    public static final Module HAND = new Module("hand", "Custom Hand", "Render", false)
            .modes("Small", "Big", "Low", "Far", "Tilt", "Spin");

    public static final List<Module> ALL = List.of(
            WATERMARK, ARRAYLIST, INFO, KEYSTROKES, TARGET, ARMOR, POTIONS,
            FULLBRIGHT, ZOOM, VIGNETTE,
            HITMARKERS, HITPARTICLES, AUTOSPRINT, DUEL,
            JUMPCIRCLES, TRAIL, CROSSHAIR, CLOCK, DURABILITY,
            KILLBOLT, KILLSOULS, KILLWAVE,
            SKY, FOG, TIME, WEATHER, AMBIENCE, METEORS,
            HAT, HALO, WINGS, AURA,
            GPS,
            HITBURST, OUTLINE, AURORA, HAND
    );

    private Modules() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("neonix.properties");
    }

    public static void load() {
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            props.load(in);
        } catch (IOException ignored) {
            // first launch: defaults are used
        }
        for (Module m : ALL) {
            m.enabled = Boolean.parseBoolean(props.getProperty(m.id, String.valueOf(m.enabled)));
            m.anim = m.enabled ? 1f : 0f;
            if (m.modes != null) {
                try {
                    m.mode = Math.floorMod(Integer.parseInt(props.getProperty(m.id + ".mode", "0")), m.modes.length);
                } catch (NumberFormatException ignored) {
                    m.mode = 0;
                }
            }
        }
        Layout.load(props);
        Gps.load(props);
        try {
            Theme.set(Integer.parseInt(props.getProperty("theme", "0")));
        } catch (NumberFormatException ignored) {
            Theme.set(0);
        }
    }

    public static void save() {
        Properties props = new Properties();
        for (Module m : ALL) {
            props.setProperty(m.id, String.valueOf(m.enabled));
            if (m.modes != null) {
                props.setProperty(m.id + ".mode", String.valueOf(m.mode));
            }
        }
        Layout.save(props);
        Gps.save(props);
        props.setProperty("theme", String.valueOf(Theme.index()));
        try (OutputStream out = Files.newOutputStream(file())) {
            props.store(out, "Neonix settings");
        } catch (IOException ignored) {
            // not critical
        }
    }
}
