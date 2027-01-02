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

final class ServerConfigScreen extends ConfigPage {
    private static final String PREFIX = "screen.zeldaswordskills_remastered.structures.";
    private final Page page;
    private final ServerSettings settings;
    private final boolean readOnly;
    private final Component hint;
    private int ratePage;
    private Button castle;
    private RateSlider overall;

    ServerConfigScreen(Screen parent, Page page) {
        super(parent, text(key(page, "title")));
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

    private Button toggle(int y, String name, BooleanValue field, String tooltip) {
        var widget = button(toggleLabel(name, field), y, button -> {
            settings.set(field, !settings.get(field));
            button.setMessage(toggleLabel(name, field));
            if (field == ZSSConfig.SERVER.generateStructures) updateAvailability();
        });
        widget.setTooltip(Tooltip.create(text(tooltip)));
        widget.active = !readOnly;
        return widget;
    }

    @Override protected void init() {
        int y = TOP + 6;
        var config = ZSSConfig.SERVER;
        switch (page) {
            case STRUCTURES -> {
                toggle(y, "enabled", config.generateStructures, "enabled_hint");
                castle = toggle(y + ROW, "castle", config.generateRoyalCastle, "castle_hint");
            }
            case FEATURES -> {
                toggle(y, "features.water", config.allowJarsInWater, "features.water_hint");
                addRenderableWidget(new CountSlider(left(), y + ROW, span(), 20, "features.limit",
                        config.maxJarsPerCluster, 1, 20, "features.limit_hint"));
            }
            case MOBS -> {
                toggle(y, "mobs.enabled", config.naturalMonsterSpawning, "mobs.enabled_hint");
                addRenderableWidget(new CountSlider(left(), y + ROW, span(), 20, "mobs.darknut",
                        config.darknutGraceDays, 0, 30, "mobs.grace_hint"));
                addRenderableWidget(new CountSlider(left(), y + ROW * 2, span(), 20, "mobs.wizzrobe",
                        config.wizzrobeGraceDays, 0, 30, "mobs.grace_hint"));
            }
            case GEAR -> {
                toggle(y, "gear.house", config.giveLinksHouse, "gear.hint");
                toggle(y + ROW, "gear.orb", config.giveBasicSwordOrb, "gear.hint");
            }
        }
        if (!settings.rates.isEmpty()) {
            y += (page == Page.MOBS ? 3 : 2) * ROW;
            overall = addRenderableWidget(new RateSlider(left(), y, span(), 20, null));
            addRates(y + ROW);
            updateAvailability();
        }
        if (readOnly) button(CommonComponents.GUI_DONE, bottom(), b -> onClose());
        else footer(() -> {
            settings.reset();
            rebuildWidgets();
        }, settings::save);
    }

    private void addRates(int y) {
        List<String> ids = List.copyOf(settings.rates.keySet());
        int rows = (bottom() - y) / ROW;
        int perPage = Math.max(1, ids.size() > rows ? rows - 1 : rows);
        int pages = (ids.size() + perPage - 1) / perPage;
        ratePage = Math.min(ratePage, pages - 1);
        int start = ratePage * perPage;
        for (int i = start; i < Math.min(start + perPage, ids.size()); i++) {
            addRenderableWidget(new RateSlider(left(), y + (i - start) * ROW, span(), 20, ids.get(i)));
        }
        if (pages > 1) {
            int nav = y + perPage * ROW;
            int half = (span() - GAP) / 2;
            var count = text("mobs.page", ratePage + 1, pages);
            addRenderableWidget(Button.builder(Component.literal("<  ").append(count), b -> {
                ratePage--;
                rebuildWidgets();
            }).bounds(left(), nav, half, 20).build()).active = ratePage > 0;
            addRenderableWidget(Button.builder(count.copy().append("  >"), b -> {
                ratePage++;
                rebuildWidgets();
            }).bounds(left() + span() - half, nav, half, 20).build()).active = ratePage + 1 < pages;
        }
    }

    private void updateAvailability() {
        boolean enabled = !readOnly && (page != Page.STRUCTURES || settings.get(ZSSConfig.SERVER.generateStructures));
        if (castle != null) castle.active = enabled;
        for (var child : children()) {
            if (child instanceof RateSlider slider) slider.active = enabled;
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, hint, width / 2, 24, readOnly ? 0xFFCC66 : 0xCCCCCC);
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
