package zeldaswordskills_remastered.config;

public enum MagicBarTextMode {
    BELOW("below"),
    ABOVE("above");

    private final String translationSuffix;

    MagicBarTextMode(String translationSuffix) {
        this.translationSuffix = translationSuffix;
    }

    public String translationKey() {
        return "config.zeldaswordskills_remastered.magic_bar_text." + translationSuffix;
    }

    public MagicBarTextMode next() {
        MagicBarTextMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
