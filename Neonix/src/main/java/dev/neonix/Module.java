package dev.neonix;

public class Module {
    public final String id;
    public final String name;
    public final String category;
    public boolean enabled;
    /** 0..1, used for the smooth switch animation in the menu. */
    public float anim;

    public Module(String id, String name, String category, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.enabled = enabledByDefault;
        this.anim = enabledByDefault ? 1f : 0f;
    }

    /** Optional styles, switched with the right mouse button. */
    public String[] modes;
    public int mode;

    public Module modes(String... values) {
        this.modes = values;
        return this;
    }

    public void nextMode() {
        mode = (mode + 1) % modes.length;
        Modules.save();
    }

    public void toggle() {
        enabled = !enabled;
        Modules.save();
    }
}
