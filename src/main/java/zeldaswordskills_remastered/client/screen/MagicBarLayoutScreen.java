package zeldaswordskills_remastered.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import zeldaswordskills_remastered.client.MagicBarLayout;
import zeldaswordskills_remastered.client.ZSSClientData;
import zeldaswordskills_remastered.client.ZSSCombatOverlay;
import zeldaswordskills_remastered.config.MagicBarDisplayMode;
import zeldaswordskills_remastered.config.MagicBarPosition;
import zeldaswordskills_remastered.config.MagicBarTextMode;
import zeldaswordskills_remastered.config.ZSSConfig;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Interactive full-screen HUD editor allowing players to pick a preset magic bar anchor,
 * drag the magic bar to any position on screen, drag its bottom-right icon to resize it,
 * and toggle display mode and magic value text placement.
 */
public final class MagicBarLayoutScreen extends Screen {
    private static final int MAX_PANEL_WIDTH = 286;
    private static final int PANEL_HEIGHT = 132;
    private static final double SCALE_STEP = 0.05D;

    @FunctionalInterface
    public interface SavedCallback {
        void onSaved(MagicBarPosition position, double customX, double customY, double scale,
                     MagicBarDisplayMode displayMode, MagicBarTextMode textMode);
    }

    @Nullable
    private final Screen parent;
    @Nullable
    private final SavedCallback onSave;

    private MagicBarPosition position;
    private double customX;
    private double customY;
    private float scale;
    private MagicBarDisplayMode displayMode;
    private MagicBarTextMode textMode;

    private boolean draggingBar;
    private double dragOffsetX;
    private double dragOffsetY;

    private boolean resizingBar;
    private double resizeStartMouseX;
    private double resizeStartMouseY;
    private double resizeStartScale;
    private int resizeAnchorX;
    private int resizeAnchorY;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;

    private final Map<MagicBarPosition, Button> presetButtons = new EnumMap<>(MagicBarPosition.class);
    private final List<Button> panelButtons = new ArrayList<>();
    private Button displayModeButton;
    private Button textModeButton;
    private Button scaleDownButton;
    private Button scaleResetButton;
    private Button scaleUpButton;
    private Button resetButton;
    private Button cancelButton;
    private Button saveButton;

    public MagicBarLayoutScreen(@Nullable Screen parent) {
        this(
                parent,
                ZSSConfig.CLIENT.magicBarPosition.get(),
                ZSSConfig.CLIENT.magicBarCustomX.get(),
                ZSSConfig.CLIENT.magicBarCustomY.get(),
                ZSSConfig.CLIENT.magicBarScale.get(),
                ZSSConfig.CLIENT.magicBarDisplayMode.get(),
                ZSSConfig.CLIENT.magicBarTextMode.get(),
                null
        );
    }

    public MagicBarLayoutScreen(@Nullable Screen parent,
                                MagicBarPosition initialPosition,
                                double initialCustomX,
                                double initialCustomY,
                                double initialScale,
                                MagicBarDisplayMode initialDisplayMode,
                                MagicBarTextMode initialTextMode,
                                @Nullable SavedCallback onSave) {
        super(Component.translatable("screen.zeldaswordskills_remastered.magic_bar_layout.title"));
        this.parent = parent;
        this.onSave = onSave;
        this.position = initialPosition == null ? MagicBarPosition.TOP_LEFT : initialPosition;
        this.customX = MagicBarLayout.clampRatio(initialCustomX);
        this.customY = MagicBarLayout.clampRatio(initialCustomY);
        this.scale = MagicBarLayout.clampScale(initialScale);
        this.displayMode = initialDisplayMode == null ? MagicBarDisplayMode.ALWAYS : initialDisplayMode;
        this.textMode = MagicBarLayout.safeTextMode(initialTextMode);
    }

    @Override
    protected void init() {
        presetButtons.clear();
        panelButtons.clear();

        addPresetButton(MagicBarPosition.TOP_LEFT);
        addPresetButton(MagicBarPosition.TOP_CENTER);
        addPresetButton(MagicBarPosition.TOP_RIGHT);
        addPresetButton(MagicBarPosition.BOTTOM_LEFT);
        addPresetButton(MagicBarPosition.ABOVE_HUNGER);
        addPresetButton(MagicBarPosition.BOTTOM_RIGHT);

        displayModeButton = registerPanelButton(Button.builder(displayModeLabel(), b -> {
            displayMode = displayMode.next();
            updateButtonLabels();
        }).bounds(0, 0, 133, 18).build());
        textModeButton = registerPanelButton(Button.builder(textModeLabel(), b -> {
            textMode = textMode.next();
            updateButtonLabels();
        }).bounds(0, 0, 133, 18).build());

        scaleDownButton = registerPanelButton(Button.builder(Component.literal("-"),
                b -> adjustScale(-SCALE_STEP)).bounds(0, 0, 22, 18).build());
        scaleResetButton = registerPanelButton(Button.builder(scaleLabel(),
                b -> setScale(1.0D)).bounds(0, 0, 96, 18).build());
        scaleUpButton = registerPanelButton(Button.builder(Component.literal("+"),
                b -> adjustScale(SCALE_STEP)).bounds(0, 0, 22, 18).build());
        resetButton = registerPanelButton(Button.builder(
                Component.translatable("screen.zeldaswordskills_remastered.config.reset"),
                b -> resetDefaults()).bounds(0, 0, 118, 18).build());

        cancelButton = registerPanelButton(Button.builder(CommonComponents.GUI_CANCEL,
                b -> onClose()).bounds(0, 0, 133, 18).build());
        saveButton = registerPanelButton(Button.builder(
                Component.translatable("screen.zeldaswordskills_remastered.config.save"),
                b -> saveAndClose()).bounds(0, 0, 133, 18).build());

        layoutControlPanel();
        updateButtonLabels();
        setControlPanelVisible(!draggingBar && !resizingBar);
    }

    private void addPresetButton(MagicBarPosition preset) {
        Button button = registerPanelButton(Button.builder(
                Component.translatable(preset.translationKey()),
                b -> selectPreset(preset)).bounds(0, 0, 86, 18).build());
        presetButtons.put(preset, button);
    }

    private Button registerPanelButton(Button button) {
        panelButtons.add(button);
        return addRenderableWidget(button);
    }

    private void selectPreset(MagicBarPosition preset) {
        this.position = preset;
        layoutControlPanel();
        updateButtonLabels();
    }

    private void resetDefaults() {
        this.position = MagicBarPosition.TOP_LEFT;
        this.customX = 0.02D;
        this.customY = 0.02D;
        this.scale = 1.0F;
        this.displayMode = MagicBarDisplayMode.ALWAYS;
        this.textMode = MagicBarTextMode.BELOW;
        layoutControlPanel();
        updateButtonLabels();
    }

    private void adjustScale(double delta) {
        setScale(Math.round((this.scale + delta) * 100.0D) / 100.0D);
    }

    private void setScale(double newScale) {
        MagicBarLayout.Rect before = currentBarRect();
        this.scale = MagicBarLayout.clampScale(newScale);
        if (this.position == MagicBarPosition.CUSTOM) {
            int newW = MagicBarLayout.scaledWidth(this.scale);
            int newH = MagicBarLayout.scaledHeight(this.scale);
            this.customX = MagicBarLayout.toCustomX(before.x(), newW, width);
            this.customY = MagicBarLayout.toCustomY(before.y(), newH, height);
        }
        if (!draggingBar && !resizingBar) {
            layoutControlPanel();
        }
        updateButtonLabels();
    }

    private void saveAndClose() {
        double roundedCustomX = Math.round(customX * 10000.0D) / 10000.0D;
        double roundedCustomY = Math.round(customY * 10000.0D) / 10000.0D;
        double roundedScale = Math.round(scale * 100.0D) / 100.0D;
        ZSSConfig.CLIENT.magicBarPosition.set(position);
        ZSSConfig.CLIENT.magicBarCustomX.set(MagicBarLayout.clampRatio(roundedCustomX));
        ZSSConfig.CLIENT.magicBarCustomY.set(MagicBarLayout.clampRatio(roundedCustomY));
        ZSSConfig.CLIENT.magicBarScale.set((double) MagicBarLayout.clampScale(roundedScale));
        ZSSConfig.CLIENT.magicBarDisplayMode.set(displayMode);
        ZSSConfig.CLIENT.magicBarTextMode.set(textMode);
        ZSSConfig.CLIENT_SPEC.save();
        if (onSave != null) {
            onSave.onSaved(position, roundedCustomX, roundedCustomY, roundedScale, displayMode, textMode);
        }
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    private void layoutControlPanel() {
        panelWidth = Math.min(MAX_PANEL_WIDTH, Math.max(204, width - 8));
        panelLeft = (width - panelWidth) / 2;
        panelTop = MagicBarLayout.controlPanelTopY(currentBarRect(), panelLeft, panelWidth, PANEL_HEIGHT, height);

        int pad = 7;
        int innerW = panelWidth - pad * 2;
        int gap = 5;
        int col3W = (innerW - gap * 2) / 3;
        int col3RightW = innerW - col3W * 2 - gap * 2;
        int halfGap = 6;
        int halfW = (innerW - halfGap) / 2;
        int halfRightW = innerW - halfW - halfGap;

        int row1Y = panelTop + 28;
        placeButton(presetButtons.get(MagicBarPosition.TOP_LEFT), panelLeft + pad, row1Y, col3W);
        placeButton(presetButtons.get(MagicBarPosition.TOP_CENTER), panelLeft + pad + col3W + gap, row1Y, col3W);
        placeButton(presetButtons.get(MagicBarPosition.TOP_RIGHT), panelLeft + pad + (col3W + gap) * 2, row1Y, col3RightW);

        int row2Y = panelTop + 48;
        placeButton(presetButtons.get(MagicBarPosition.BOTTOM_LEFT), panelLeft + pad, row2Y, col3W);
        placeButton(presetButtons.get(MagicBarPosition.ABOVE_HUNGER), panelLeft + pad + col3W + gap, row2Y, col3W);
        placeButton(presetButtons.get(MagicBarPosition.BOTTOM_RIGHT), panelLeft + pad + (col3W + gap) * 2, row2Y, col3RightW);

        int row3Y = panelTop + 68;
        placeButton(displayModeButton, panelLeft + pad, row3Y, halfW);
        placeButton(textModeButton, panelLeft + pad + halfW + halfGap, row3Y, halfRightW);

        int row4Y = panelTop + 88;
        int stepW = 22;
        int smallGap = 3;
        int scaleTextW = Math.min(96, Math.max(60, innerW / 3));
        int scaleGroupW = stepW * 2 + smallGap * 2 + scaleTextW;
        int resetW = Math.max(60, innerW - scaleGroupW - halfGap);
        int x = panelLeft + pad;
        placeButton(scaleDownButton, x, row4Y, stepW);
        x += stepW + smallGap;
        placeButton(scaleResetButton, x, row4Y, scaleTextW);
        x += scaleTextW + smallGap;
        placeButton(scaleUpButton, x, row4Y, stepW);
        placeButton(resetButton, panelLeft + pad + innerW - resetW, row4Y, resetW);

        int row5Y = panelTop + 109;
        placeButton(cancelButton, panelLeft + pad, row5Y, halfW);
        placeButton(saveButton, panelLeft + pad + halfW + halfGap, row5Y, halfRightW);
    }

    private static void placeButton(Button button, int x, int y, int width) {
        if (button == null) return;
        button.setPosition(x, y);
        button.setWidth(width);
    }

    private void setControlPanelVisible(boolean visible) {
        for (Button button : panelButtons) {
            button.visible = visible;
            button.active = visible;
        }
    }

    private void updateButtonLabels() {
        if (displayModeButton != null) {
            displayModeButton.setMessage(displayModeLabel());
        }
        if (textModeButton != null) {
            textModeButton.setMessage(textModeLabel());
        }
        if (scaleResetButton != null) {
            scaleResetButton.setMessage(scaleLabel());
        }
    }

    private Component displayModeLabel() {
        return Component.translatable("screen.zeldaswordskills_remastered.magic_bar_layout.display_mode",
                Component.translatable(displayMode.translationKey()));
    }

    private Component textModeLabel() {
        return Component.translatable("screen.zeldaswordskills_remastered.magic_bar_layout.text_mode",
                Component.translatable(textMode.translationKey()));
    }

    private Component scaleLabel() {
        return Component.translatable("screen.zeldaswordskills_remastered.magic_bar_layout.scale_short",
                Math.round(scale * 100.0F));
    }

    private int effectiveRightHeight() {
        if (minecraft != null && minecraft.level != null && minecraft.gui instanceof ForgeGui forgeGui) {
            return Math.max(MagicBarLayout.DEFAULT_RIGHT_HEIGHT, forgeGui.rightHeight);
        }
        return MagicBarLayout.DEFAULT_RIGHT_HEIGHT;
    }

    private MagicBarLayout.Rect currentBarRect() {
        return MagicBarLayout.resolve(position, customX, customY, scale, width, height, effectiveRightHeight());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean inWorld = minecraft != null && minecraft.level != null;
        if (inWorld) {
            graphics.fill(0, 0, width, height, draggingBar || resizingBar ? 0x24000000 : 0x48000000);
        } else {
            renderDirtBackground(graphics);
        }

        if (shouldDrawVanillaReference(inWorld)) {
            renderVanillaHudReference(graphics);
        }

        MagicBarLayout.Rect barRect = currentBarRect();
        MagicBarLayout.Rect handleRect = MagicBarLayout.resizeHandle(barRect, width, height);

        if (!draggingBar && !resizingBar) {
            renderControlPanelBackground(graphics);
        }

        super.render(graphics, mouseX, mouseY, partialTick);

        if (!draggingBar && !resizingBar) {
            Button activePreset = presetButtons.get(position);
            if (activePreset != null && activePreset.visible) {
                graphics.renderOutline(activePreset.getX() - 1, activePreset.getY() - 1,
                        activePreset.getWidth() + 2, activePreset.getHeight() + 2, 0xFFFFE66D);
            }
        }

        if (draggingBar) {
            renderAlignmentGuides(graphics, barRect);
        }

        boolean handleHovered = resizingBar || isOverHandle(handleRect, mouseX, mouseY);
        boolean barHovered = draggingBar || (!handleHovered && isOverBar(barRect, mouseX, mouseY));

        renderEditableMagicBar(graphics, barRect, barHovered || handleHovered);
        renderResizeHandle(graphics, handleRect, handleHovered);

        if (resizingBar || draggingBar) {
            renderLiveBadge(graphics, barRect);
        } else if (handleHovered) {
            graphics.renderTooltip(font, List.of(
                    Component.translatable("screen.zeldaswordskills_remastered.magic_bar_layout.resize_tooltip",
                            Math.round(scale * 100.0F))
            ), Optional.empty(), mouseX, mouseY);
        } else if (barHovered) {
            graphics.renderTooltip(font, List.of(
                    Component.translatable("screen.zeldaswordskills_remastered.magic_bar_layout.drag_tooltip")
            ), Optional.empty(), mouseX, mouseY);
        }
    }

    private boolean shouldDrawVanillaReference(boolean inWorld) {
        if (!inWorld || minecraft == null || minecraft.player == null) return true;
        return minecraft.player.getAbilities().instabuild || minecraft.player.isSpectator();
    }

    private void renderVanillaHudReference(GuiGraphics graphics) {
        int hotbarLeft = width / 2 - 91;
        int hotbarRight = width / 2 + 91;
        int hotbarTop = height - 22;
        graphics.fill(hotbarLeft, hotbarTop, hotbarRight, height, 0x40000000);
        graphics.renderOutline(hotbarLeft, hotbarTop, 182, 22, 0x55FFFFFF);

        int statusTop = height - 39;
        graphics.fill(width / 2 - 91, statusTop, width / 2 - 10, statusTop + 9, 0x35AA2222);
        graphics.renderOutline(width / 2 - 91, statusTop, 81, 9, 0x55FF6666);

        int hungerLeft = width / 2 + 10;
        graphics.fill(hungerLeft, statusTop, hungerLeft + 81, statusTop + 9, 0x45B07A28);
        graphics.renderOutline(hungerLeft, statusTop, 81, 9, 0x88FFCC66);
        Component label = Component.translatable("screen.zeldaswordskills_remastered.magic_bar_layout.hunger_ref");
        graphics.drawCenteredString(font, label, hungerLeft + 40, statusTop + 1, 0xCCFFE099);
    }

    private void renderControlPanelBackground(GuiGraphics graphics) {
        graphics.fill(panelLeft, panelTop, panelLeft + panelWidth, panelTop + PANEL_HEIGHT, 0xCC121614);
        graphics.renderOutline(panelLeft, panelTop, panelWidth, PANEL_HEIGHT, 0xAA7CFF7C);
        graphics.drawCenteredString(font, title, panelLeft + panelWidth / 2, panelTop + 5, 0xFFFFFFFF);
        Component status = Component.translatable(
                "screen.zeldaswordskills_remastered.magic_bar_layout.status",
                Component.translatable(position.translationKey()),
                Math.round(scale * 100.0F));
        graphics.drawCenteredString(font, status, panelLeft + panelWidth / 2, panelTop + 16, 0xFFB8F5B8);
    }

    private void renderAlignmentGuides(GuiGraphics graphics, MagicBarLayout.Rect barRect) {
        int barCenterX = barRect.x() + barRect.width() / 2;
        int barCenterY = barRect.y() + barRect.height() / 2;
        if (Math.abs(barCenterX - width / 2) <= 2) {
            graphics.fill(width / 2, 0, width / 2 + 1, height, 0x66FFE66D);
        }
        if (Math.abs(barCenterY - height / 2) <= 2) {
            graphics.fill(0, height / 2, width, height / 2 + 1, 0x66FFE66D);
        }
    }

    private void renderEditableMagicBar(GuiGraphics graphics, MagicBarLayout.Rect barRect, boolean highlighted) {
        float maxMagic = 100.0F;
        float currentMagic = 75.0F;
        if (minecraft != null && minecraft.level != null && ZSSClientData.playerData().maxMagic() > 0.0F) {
            maxMagic = ZSSClientData.playerData().maxMagic();
            currentMagic = Mth.clamp(ZSSClientData.playerData().currentMagic(), 0.0F, maxMagic);
        }

        boolean hiddenMode = displayMode == MagicBarDisplayMode.HIDDEN;
        if (highlighted) {
            graphics.fill(barRect.x() - 1, barRect.y() - 1, barRect.right() + 1, barRect.bottom() + 1, 0x26FFE66D);
        }
        ZSSCombatOverlay.renderMagicBar(graphics, font, barRect.x(), barRect.y(), scale, textMode, currentMagic, maxMagic);
        if (hiddenMode) {
            graphics.fill(barRect.x(), barRect.y(), barRect.right(), barRect.bottom(), 0x55000000);
        }
        int outlineColor = highlighted ? 0xFFFFE66D : (hiddenMode ? 0xAA9E9E9E : 0xCC7CFF7C);
        graphics.renderOutline(barRect.x() - 1, barRect.y() - 1, barRect.width() + 2, barRect.height() + 2, outlineColor);
    }

    private void renderResizeHandle(GuiGraphics graphics, MagicBarLayout.Rect handle, boolean active) {
        int x = handle.x();
        int y = handle.y();
        int w = handle.width();
        int h = handle.height();
        int bg = active ? 0xF02B3A24 : 0xDC16201B;
        int border = active ? 0xFFFFE66D : 0xFF7CFF7C;
        int glyph = active ? 0xFFFFE66D : 0xFFFFFFFF;
        graphics.fill(x, y, x + w, y + h, bg);
        graphics.renderOutline(x, y, w, h, border);

        // NW-SE diagonal double-headed resize arrow inside the 12x12 handle
        graphics.fill(x + 2, y + 2, x + 6, y + 3, glyph);
        graphics.fill(x + 2, y + 2, x + 3, y + 6, glyph);
        graphics.fill(x + 6, y + 9, x + 10, y + 10, glyph);
        graphics.fill(x + 9, y + 6, x + 10, y + 10, glyph);
        for (int i = 3; i <= 8; i++) {
            graphics.fill(x + i, y + i, x + i + 1, y + i + 1, glyph);
        }
    }

    private void renderLiveBadge(GuiGraphics graphics, MagicBarLayout.Rect barRect) {
        String text = resizingBar
                ? Math.round(scale * 100.0F) + "%"
                : barRect.x() + ", " + barRect.y();
        int badgeW = font.width(text) + 8;
        int badgeH = font.lineHeight + 4;
        int bx = Mth.clamp(barRect.x() + (barRect.width() - badgeW) / 2, 2, Math.max(2, width - badgeW - 2));
        int by = barRect.y() >= badgeH + 6 ? barRect.y() - badgeH - 4 : Math.min(height - badgeH - 2, barRect.bottom() + 4);
        graphics.fill(bx, by, bx + badgeW, by + badgeH, 0xCC121614);
        graphics.renderOutline(bx, by, badgeW, badgeH, 0xFFFFE66D);
        graphics.drawString(font, text, bx + 4, by + 2, 0xFFFFE66D, false);
    }

    private static boolean isOverHandle(MagicBarLayout.Rect handle, double mouseX, double mouseY) {
        return mouseX >= handle.x() - 2 && mouseX < handle.right() + 2
                && mouseY >= handle.y() - 2 && mouseY < handle.bottom() + 2;
    }

    private static boolean isOverBar(MagicBarLayout.Rect bar, double mouseX, double mouseY) {
        return mouseX >= bar.x() - 1 && mouseX < bar.right() + 1
                && mouseY >= bar.y() - 1 && mouseY < bar.bottom() + 1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            MagicBarLayout.Rect barRect = currentBarRect();
            MagicBarLayout.Rect handleRect = MagicBarLayout.resizeHandle(barRect, width, height);
            if (isOverHandle(handleRect, mouseX, mouseY)) {
                resizingBar = true;
                draggingBar = false;
                resizeStartMouseX = mouseX;
                resizeStartMouseY = mouseY;
                resizeStartScale = scale;
                resizeAnchorX = barRect.x();
                resizeAnchorY = barRect.y();
                setControlPanelVisible(false);
                return true;
            }
            if (isOverBar(barRect, mouseX, mouseY)) {
                draggingBar = true;
                resizingBar = false;
                dragOffsetX = mouseX - barRect.x();
                dragOffsetY = mouseY - barRect.y();
                position = MagicBarPosition.CUSTOM;
                customX = MagicBarLayout.toCustomX(barRect.x(), barRect.width(), width);
                customY = MagicBarLayout.toCustomY(barRect.y(), barRect.height(), height);
                setControlPanelVisible(false);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0) {
            if (resizingBar) {
                float rawScale = MagicBarLayout.resizeScaleFromDrag(
                        resizeStartScale, mouseX - resizeStartMouseX, mouseY - resizeStartMouseY);
                float snapped = Math.round(rawScale * 100.0F) / 100.0F;
                scale = MagicBarLayout.clampScale(snapped);
                if (position == MagicBarPosition.CUSTOM) {
                    int newW = MagicBarLayout.scaledWidth(scale);
                    int newH = MagicBarLayout.scaledHeight(scale);
                    customX = MagicBarLayout.toCustomX(resizeAnchorX, newW, width);
                    customY = MagicBarLayout.toCustomY(resizeAnchorY, newH, height);
                }
                updateButtonLabels();
                return true;
            }
            if (draggingBar) {
                int barW = MagicBarLayout.scaledWidth(scale);
                int barH = MagicBarLayout.scaledHeight(scale);
                int newX = Mth.clamp((int) Math.round(mouseX - dragOffsetX), 0, Math.max(0, width - barW));
                int newY = Mth.clamp((int) Math.round(mouseY - dragOffsetY), 0, Math.max(0, height - barH));
                position = MagicBarPosition.CUSTOM;
                customX = MagicBarLayout.toCustomX(newX, barW, width);
                customY = MagicBarLayout.toCustomY(newY, barH, height);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && (draggingBar || resizingBar)) {
            draggingBar = false;
            resizingBar = false;
            layoutControlPanel();
            setControlPanelVisible(true);
            updateButtonLabels();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!draggingBar && !resizingBar) {
            MagicBarLayout.Rect barRect = currentBarRect();
            MagicBarLayout.Rect handleRect = MagicBarLayout.resizeHandle(barRect, width, height);
            if (isOverBar(barRect, mouseX, mouseY) || isOverHandle(handleRect, mouseX, mouseY)) {
                adjustScale(delta > 0 ? SCALE_STEP : -SCALE_STEP);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!draggingBar && !resizingBar) {
            int step = hasShiftDown() ? 5 : 1;
            int dx = 0;
            int dy = 0;
            if (keyCode == GLFW.GLFW_KEY_LEFT) dx = -step;
            else if (keyCode == GLFW.GLFW_KEY_RIGHT) dx = step;
            else if (keyCode == GLFW.GLFW_KEY_UP) dy = -step;
            else if (keyCode == GLFW.GLFW_KEY_DOWN) dy = step;
            if (dx != 0 || dy != 0) {
                MagicBarLayout.Rect rect = currentBarRect();
                int nextX = Mth.clamp(rect.x() + dx, 0, Math.max(0, width - rect.width()));
                int nextY = Mth.clamp(rect.y() + dy, 0, Math.max(0, height - rect.height()));
                position = MagicBarPosition.CUSTOM;
                customX = MagicBarLayout.toCustomX(nextX, rect.width(), width);
                customY = MagicBarLayout.toCustomY(nextY, rect.height(), height);
                layoutControlPanel();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
