package zeldaswordskills_remastered.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import zeldaswordskills_remastered.client.ServerSettings;
import zeldaswordskills_remastered.client.ServerSettings.Page;
import zeldaswordskills_remastered.config.StructureRate;
import zeldaswordskills_remastered.config.ZSSConfig;

import java.util.List;
import java.util.Locale;

final class ServerConfigScreen extends Screen {
    private static final String PREFIX = "screen.zeldaswordskills_remastered.structures.";
    private static final int MOB_PAGE_SIZE = 12;
    private final Screen parent;
    private final Page page;
    private final ServerSettings settings;
    private final boolean readOnly;
    private final Component hint;
    private int mobPage;
    private int top;
    private Button castle;
    private RateSlider overall;

    ServerConfigScreen(Screen parent, Page page) {
        super(text(key(page, "title")));
        this.parent = parent;
        this.page = page;
        Minecraft game = Minecraft.getInstance();
        boolean local = game.hasSingleplayerServer();
        readOnly = !local && (game.level != null || game.getConnection() != null);
        hint = text(readOnly ? "remote" : local ? key(page, "current") : "defaults");
        settings = new ServerSettings(page);
        settings.load(local || readOnly);
    }

    static Component openLabel(Page page) { return text(key(page, "open")); }

    private static String key(Page page, String name) {
        return page == Page.STRUCTURES ? name : page.name().toLowerCase(Locale.ROOT) + "." + name;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    private Component toggleLabel(String name, BooleanValue field) {
        return text(name, settings.get(field) ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    private Button toggle(int x, int y, int w, int h, String name, BooleanValue field, String tooltip) {
        var widget = addRenderableWidget(Button.builder(toggleLabel(name, field), button -> {
            settings.set(field, !settings.get(field));
            button.setMessage(toggleLabel(name, field));
            if (field == ZSSConfig.SERVER.generateStructures) updateAvailability();
        }).bounds(x, y, w, h).tooltip(Tooltip.create(text(tooltip))).build());
        widget.active = !readOnly;
        return widget;
    }

    @Override
    protected void init() {
        int gap = 8;
        int column = (Math.min(page == Page.GEAR ? 310 : 408, width - 20) - gap) / 2;
        int span = column * 2 + gap;
        int left = width / 2 - span / 2;
        int right = left + column + gap;
        int rows = page == Page.GEAR ? 2 : 9;
        int row = Mth.clamp((height - 60) / rows, 20, 25);
        int h = Math.min(20, row - 2);
        top = Math.max(32, (height - row * rows) / 2);
        var config = ZSSConfig.SERVER;
        switch (page) {
            case STRUCTURES -> {
                toggle(left, top, column, h, "enabled", config.generateStructures, "enabled_hint");
                castle = toggle(right, top, column, h, "castle", config.generateRoyalCastle, "castle_hint");
            }
            case FEATURES -> {
                toggle(left, top, column, h, "features.water", config.allowJarsInWater, "features.water_hint");
                addRenderableWidget(new CountSlider(right, top, column, h, "features.limit", config.maxJarsPerCluster,
                        1, 20, "features.limit_hint"));
            }
            case MOBS -> {
                toggle(left, top, column, h, "mobs.enabled", config.naturalMonsterSpawning, "mobs.enabled_hint");
                int pages = (settings.rates.size() + MOB_PAGE_SIZE - 1) / MOB_PAGE_SIZE;
                addRenderableWidget(Button.builder(Component.literal("<   ").append(text("mobs.page", mobPage + 1, pages))
                        .append("   >"), b -> {
                    mobPage = (mobPage + 1) % pages;
                    rebuildWidgets();
                }).bounds(right, top, column, h).build());
                addRenderableWidget(new CountSlider(left, top + row, column, h, "mobs.darknut",
                        config.darknutGraceDays, 0, 30, "mobs.grace_hint"));
                addRenderableWidget(new CountSlider(right, top + row, column, h, "mobs.wizzrobe",
                        config.wizzrobeGraceDays, 0, 30, "mobs.grace_hint"));
            }
            case GEAR -> {
                toggle(left, top, span, h, "gear.house", config.giveLinksHouse, "gear.hint");
                toggle(left, top + row, span, h, "gear.orb", config.giveBasicSwordOrb, "gear.hint");
            }
        }

        if (!settings.rates.isEmpty()) {
            int y = top + (page == Page.MOBS ? 2 : 1) * row;
            overall = addRenderableWidget(new RateSlider(left, y, span, h, null));
            List<String> ids = List.copyOf(settings.rates.keySet());
            int start = mobPage * MOB_PAGE_SIZE;
            int count = page == Page.MOBS ? Math.min(MOB_PAGE_SIZE, ids.size() - start) : ids.size();
            int lines = page == Page.FEATURES ? count : (count + 1) / 2;
            for (int i = 0; i < count; i++) {
                boolean wide = page == Page.FEATURES || (count % 2 == 1 && i == count - 1);
                int line = page == Page.STRUCTURES ? i % lines : page == Page.FEATURES ? i : i / 2;
                boolean rightHand = page == Page.STRUCTURES ? i >= lines : !wide && i % 2 == 1;
                addRenderableWidget(new RateSlider(rightHand ? right : left, y + (line + 1) * row,
                        wide ? span : column, h, ids.get(start + i)));
            }
            updateAvailability();
        }

        int bottom = Math.min(height - 24, top + rows * row + 4);
        if (readOnly) {
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                    .bounds((width - column) / 2, bottom, column, 20).build());
            return;
        }
        int buttonWidth = (span - gap * 2) / 3;
        addRenderableWidget(Button.builder(Component.translatable("screen.zeldaswordskills_remastered.config.reset"), b -> {
            settings.reset();
            rebuildWidgets();
        }).bounds(left, bottom, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds((width - buttonWidth) / 2, bottom, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.zeldaswordskills_remastered.config.save"), b -> {
            settings.save();
            onClose();
        }).bounds(left + span - buttonWidth, bottom, buttonWidth, 20).build());
    }

    private void updateAvailability() {
        boolean enabled = !readOnly && (page != Page.STRUCTURES || settings.get(ZSSConfig.SERVER.generateStructures));
        if (castle != null) castle.active = enabled;
        for (var child : children()) {
            if (child instanceof RateSlider slider) slider.active = enabled;
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, top - 28, 0xFFFFFF);
        graphics.drawCenteredString(font, hint, width / 2, top - 15, readOnly ? 0xFFCC66 : 0xCCCCCC);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private abstract static class StepSlider extends AbstractSliderButton {
        final int steps;

        StepSlider(int x, int y, int width, int height, int steps, int initial) {
            super(x, y, width, height, Component.empty(), (double) initial / steps);
            this.steps = steps;
        }

        int currentStep() { return (int) Math.round(value * steps); }

        @Override
        public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (!active) return false;
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
                int next = currentStep() + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
                value = (double) Mth.clamp(next, 0, steps) / steps;
                applyValue();
                updateMessage();
                return true;
            }
            return super.keyPressed(key, scanCode, modifiers);
        }
    }

    private final class CountSlider extends StepSlider {
        private final String label;
        private final IntValue field;
        private final int min;

        CountSlider(int x, int y, int width, int height, String label, IntValue field, int min, int max, String tip) {
            super(x, y, width, height, max - min, settings.get(field) - min);
            this.label = label;
            this.field = field;
            this.min = min;
            active = !readOnly;
            setTooltip(Tooltip.create(text(tip)));
            updateMessage();
        }

        @Override protected void applyValue() {
            int step = currentStep();
            value = (double) step / steps;
            settings.set(field, min + step);
        }

        @Override protected void updateMessage() {
            setMessage(text(label, settings.get(field)));
        }
    }

    private final class RateSlider extends StepSlider {
        @Nullable private final String id;
        private final Component label;

        RateSlider(int x, int y, int width, int height, @Nullable String id) {
            super(x, y, width, height, StructureRate.STEPS.size() - 1, StructureRate.STEPS.indexOf(1.0));
            this.id = id;
            Component tip;
            if (id == null) {
                label = text("overall");
                tip = text(key(page, "overall_hint"));
            } else if (page == Page.MOBS) {
                label = Component.translatable("entity.zeldaswordskills_remastered." + id);
                tip = text(id.equals("fairy") ? "mobs.fairy_hint" : "mobs.rate_hint");
            } else if (page == Page.FEATURES) {
                label = text("features." + id);
                tip = text("features.rate_hint");
            } else {
                label = text(id);
                String dimension = switch (id) {
                    case "fire_dungeon", "grapple_sanctum", "magma_vault", "fairy_root" -> "nether";
                    case "end_dungeon" -> "end";
                    default -> "overworld";
                };
                tip = text("rate_hint", label, text(dimension));
            }
            setTooltip(Tooltip.create(tip));
            updateMessage();
        }

        @Nullable
        private Double currentRate() {
            if (id != null) return settings.get(settings.rates.get(id)).doubleValue();
            double first = settings.get(settings.rates.values().iterator().next()).doubleValue();
            return settings.rates.values().stream().allMatch(field -> settings.get(field).doubleValue() == first) ? first : null;
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            super.onClick(mouseX, mouseY);
            // Vanilla skips applyValue when the player clicks the existing thumb position.
            if (currentRate() == null) {
                applyValue();
                updateMessage();
            }
        }

        @Override
        protected void updateMessage() {
            Double multiplier = currentRate();
            if (multiplier == null) {
                setMessage(text("overall_custom"));
                return;
            }
            value = (double) StructureRate.STEPS.indexOf(multiplier) / steps;
            setMessage(text("rate", label, Double.toString(multiplier)));
        }

        @Override
        protected void applyValue() {
            double multiplier = StructureRate.STEPS.get(currentStep());
            if (id == null) {
                // Apply across pages and refresh visible controls without losing drag focus.
                settings.rates.values().forEach(field -> settings.set(field, multiplier));
                for (var child : children()) {
                    if (child instanceof RateSlider slider && slider != this) slider.updateMessage();
                }
            } else {
                settings.set(settings.rates.get(id), multiplier);
                overall.updateMessage();
            }
        }
    }
}
