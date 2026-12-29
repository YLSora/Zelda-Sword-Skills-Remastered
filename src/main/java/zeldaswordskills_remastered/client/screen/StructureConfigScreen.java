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
import org.lwjgl.glfw.GLFW;
import zeldaswordskills_remastered.client.StructureSettings;
import zeldaswordskills_remastered.config.StructureRate;

final class StructureConfigScreen extends Screen {
    private static final String PREFIX = "screen.zeldaswordskills_remastered.structures.";
    private static final int LAST_STEP = StructureRate.STEPS.size() - 1;
    private final Screen parent;
    private final StructureSettings settings;
    private final boolean readOnly;
    private final Component hint;
    private Button castle;
    private int top;

    StructureConfigScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
        Minecraft game = Minecraft.getInstance();
        boolean local = game.hasSingleplayerServer();
        readOnly = !local && (game.level != null || game.getConnection() != null);
        hint = text(readOnly ? "remote" : local ? "current" : "defaults");
        settings = StructureSettings.load();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }

    private static Component toggle(String key, boolean on) {
        return text(key, on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }

    @Override
    protected void init() {
        int gap = 8;
        int column = (Math.min(408, width - 20) - gap) / 2;
        int left = width / 2 - column - gap / 2;
        int right = width / 2 + gap / 2;
        int row = Mth.clamp((height - 64) / 8, 22, 25);
        top = Math.max(33, (height - row * 8) / 2);

        addRenderableWidget(Button.builder(toggle("enabled", settings.enabled), button -> {
            settings.enabled = !settings.enabled;
            button.setMessage(toggle("enabled", settings.enabled));
            updateAvailability();
        }).bounds(left, top, column, 20).tooltip(Tooltip.create(text("enabled_hint"))).build()).active = !readOnly;
        castle = addRenderableWidget(Button.builder(toggle("castle", settings.castle), button -> {
            settings.castle = !settings.castle;
            button.setMessage(toggle("castle", settings.castle));
        }).bounds(right, top, column, 20).tooltip(Tooltip.create(text("castle_hint"))).build());

        StructureRate[] rates = StructureRate.values();
        int rows = rates.length / 2;
        for (int i = 0; i < rows; i++) {
            int y = top + (i + 1) * row;
            addRenderableWidget(new RateSlider(left, y, column, rates[i]));
            addRenderableWidget(new RateSlider(right, y, column, rates[i + rows]));
        }
        updateAvailability();

        int bottom = Math.min(height - 24, top + 8 * row + 6);
        if (readOnly) {
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose())
                    .bounds((width - column) / 2, bottom, column, 20).build());
            return;
        }
        int buttonWidth = (2 * column - gap) / 3;
        addRenderableWidget(Button.builder(Component.translatable("screen.zeldaswordskills_remastered.config.reset"), b -> {
            settings.reset();
            rebuildWidgets();
        }).bounds(left, bottom, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds((width - buttonWidth) / 2, bottom, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.zeldaswordskills_remastered.config.save"), b -> {
            settings.save();
            onClose();
        }).bounds(right + column - buttonWidth, bottom, buttonWidth, 20).build());
    }

    private void updateAvailability() {
        castle.active = !readOnly && settings.enabled;
        for (var child : children()) {
            if (child instanceof RateSlider slider) slider.active = castle.active;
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

    private final class RateSlider extends AbstractSliderButton {
        private final StructureRate rate;

        RateSlider(int x, int y, int width, StructureRate rate) {
            super(x, y, width, 20, Component.empty(), 0.0);
            this.rate = rate;
            value = (double) StructureRate.STEPS.indexOf(settings.rates.get(rate)) / LAST_STEP;
            String dimension = switch (rate) {
                case FIRE_DUNGEON, GRAPPLE_SANCTUM, MAGMA_VAULT, FAIRY_ROOT -> "nether";
                case END_DUNGEON -> "end";
                default -> "overworld";
            };
            setTooltip(Tooltip.create(text("rate_hint", text(rate.id()), text(dimension))));
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(text("rate", text(rate.id()), Double.toString(settings.rates.get(rate))));
        }

        @Override
        protected void applyValue() {
            int step = (int) Math.round(value * LAST_STEP);
            value = (double) step / LAST_STEP;
            settings.rates.put(rate, StructureRate.STEPS.get(step));
        }

        @Override
        public boolean keyPressed(int key, int scanCode, int modifiers) {
            if (!active) return false;
            // Vanilla sliders advance by one pixel, which rounds back to the current step.
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
                value = Mth.clamp(value + (key == GLFW.GLFW_KEY_LEFT ? -1.0 : 1.0) / LAST_STEP, 0.0, 1.0);
                applyValue();
                updateMessage();
                return true;
            }
            return super.keyPressed(key, scanCode, modifiers);
        }
    }
}
