package zeldaswordskills_remastered.config;

public enum MagicBarDisplayMode {
    ALWAYS("always"),
    SNEAK_ONLY("sneak_only"),
    HIDDEN("hidden");

    private final String translationSuffix;

    MagicBarDisplayMode(String translationSuffix) {
        this.translationSuffix = translationSuffix;
    }

    public String translationKey() {
        return "config.zeldaswordskills_remastered.magic_bar_display." + translationSuffix;
    }

    public MagicBarDisplayMode next() {
        MagicBarDisplayMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
