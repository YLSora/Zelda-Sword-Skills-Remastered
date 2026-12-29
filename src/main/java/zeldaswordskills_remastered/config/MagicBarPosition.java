package zeldaswordskills_remastered.config;

public enum MagicBarPosition {
    TOP_LEFT("top_left"),
    TOP_RIGHT("top_right"),
    BOTTOM_LEFT("bottom_left"),
    BOTTOM_RIGHT("bottom_right"),
    TOP_CENTER("top_center"),
    ABOVE_HUNGER("above_hunger"),
    CUSTOM("custom");

    private final String translationSuffix;

    MagicBarPosition(String translationSuffix) {
        this.translationSuffix = translationSuffix;
    }

    public String translationKey() {
        return "config.zeldaswordskills_remastered.magic_bar_position." + translationSuffix;
    }

    public MagicBarPosition next() {
        MagicBarPosition[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
