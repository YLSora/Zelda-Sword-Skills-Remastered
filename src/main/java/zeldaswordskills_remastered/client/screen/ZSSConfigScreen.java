package zeldaswordskills_remastered.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import zeldaswordskills_remastered.client.MagicBarLayout;
import zeldaswordskills_remastered.client.ServerSettings.Page;
import zeldaswordskills_remastered.config.MagicBarDisplayMode;
import zeldaswordskills_remastered.config.MagicBarPosition;
import zeldaswordskills_remastered.config.MagicBarTextMode;
import zeldaswordskills_remastered.config.ZSSConfig;

/**
 * Configuration screen exposed via Forge's Mods -> Config button.
 * Magic bar controls are grouped in {@link MagicBarLayoutScreen}.
 */
public final class ZSSConfigScreen extends Screen {
    @Nullable
    private final Screen parent;

    private MagicBarDisplayMode magicBarDisplayMode;
    private MagicBarTextMode magicBarTextMode;
    private MagicBarPosition magicBarPosition;
    private double magicBarCustomX;
    private double magicBarCustomY;
    private double magicBarScale;
    private boolean naviMovingLight;
    private boolean naviSilent;
    private boolean replacePickupSounds;

    private Button naviLightButton;
    private Button naviSilentButton;
    private Button pickupSoundsButton;

    public ZSSConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("screen.zeldaswordskills_remastered.config.title"));
        this.parent = parent;
        loadFromConfig();
    }

    private void loadFromConfig() {
        magicBarDisplayMode = ZSSConfig.CLIENT.magicBarDisplayMode.get();
        magicBarTextMode = MagicBarLayout.safeTextMode(ZSSConfig.CLIENT.magicBarTextMode.get());
        magicBarPosition = ZSSConfig.CLIENT.magicBarPosition.get();
        magicBarCustomX = MagicBarLayout.clampRatio(ZSSConfig.CLIENT.magicBarCustomX.get());
        magicBarCustomY = MagicBarLayout.clampRatio(ZSSConfig.CLIENT.magicBarCustomY.get());
        magicBarScale = MagicBarLayout.clampScale(ZSSConfig.CLIENT.magicBarScale.get());
        naviMovingLight = ZSSConfig.CLIENT.naviMovingLight.get();
        naviSilent = ZSSConfig.CLIENT.naviSilent.get();
        replacePickupSounds = ZSSConfig.CLIENT.replacePickupSounds.get();
    }

    @Override
    protected void init() {
        int fullWidth = Math.min(310, Math.max(204, width - 20));
        int left = (width - fullWidth) / 2;
        int gap = 10;
        int halfWidth = (fullWidth - gap) / 2;
        int rightColWidth = fullWidth - halfWidth - gap;
        int rightColX = left + halfWidth + gap;

        int y = 32;
        addRenderableWidget(Button.builder(
                Component.translatable("screen.zeldaswordskills_remastered.config.edit_magic_bar"),
                b -> openLayoutEditor()).bounds(left, y, fullWidth, 20).build());

        y += 24;
        naviLightButton = addRenderableWidget(Button.builder(booleanOption("navi_moving_light", naviMovingLight), b -> {
            naviMovingLight = !naviMovingLight;
            naviLightButton.setMessage(booleanOption("navi_moving_light", naviMovingLight));
        }).bounds(left, y, halfWidth, 20).build());

        naviSilentButton = addRenderableWidget(Button.builder(booleanOption("navi_silent", naviSilent), b -> {
            naviSilent = !naviSilent;
            naviSilentButton.setMessage(booleanOption("navi_silent", naviSilent));
        }).bounds(rightColX, y, rightColWidth, 20).build());

        y += 24;
        pickupSoundsButton = addRenderableWidget(Button.builder(
                booleanOption("replace_pickup_sounds", replacePickupSounds), b -> {
                    replacePickupSounds = !replacePickupSounds;
                    pickupSoundsButton.setMessage(booleanOption("replace_pickup_sounds", replacePickupSounds));
                }).bounds(left, y, fullWidth, 20).build());

        for (Page page : Page.values()) {
            y += 24;
            addRenderableWidget(Button.builder(ServerConfigScreen.openLabel(page),
                    b -> minecraft.setScreen(new ServerConfigScreen(this, page))).bounds(left, y, fullWidth, 20).build());
        }

        int bottomY = Math.max(y + 30, height - 28);
        int bottomGap = 8;
        int bottomBtnW = (fullWidth - bottomGap * 2) / 3;
        int bottomRightW = fullWidth - bottomBtnW * 2 - bottomGap * 2;
        addRenderableWidget(Button.builder(
                Component.translatable("screen.zeldaswordskills_remastered.config.reset"),
                b -> resetDefaults()).bounds(left, bottomY, bottomBtnW, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL,
                b -> onClose()).bounds(left + bottomBtnW + bottomGap, bottomY, bottomBtnW, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE,
                b -> saveAndClose()).bounds(left + (bottomBtnW + bottomGap) * 2, bottomY, bottomRightW, 20).build());
    }

    private void openLayoutEditor() {
        if (minecraft == null) return;
        minecraft.setScreen(new MagicBarLayoutScreen(
                this,
                magicBarPosition,
                magicBarCustomX,
                magicBarCustomY,
                magicBarScale,
                magicBarDisplayMode,
                magicBarTextMode,
                (pos, cx, cy, sc, display, text) -> {
                    magicBarPosition = pos;
                    magicBarCustomX = cx;
                    magicBarCustomY = cy;
                    magicBarScale = sc;
                    magicBarDisplayMode = display;
                    magicBarTextMode = text;
                }
        ));
    }

    private void resetDefaults() {
        magicBarDisplayMode = MagicBarDisplayMode.ALWAYS;
        magicBarTextMode = MagicBarTextMode.BELOW;
        magicBarPosition = MagicBarPosition.TOP_LEFT;
        magicBarCustomX = 0.02D;
        magicBarCustomY = 0.02D;
        magicBarScale = 1.0D;
        naviMovingLight = true;
        naviSilent = false;
        replacePickupSounds = true;
        refreshWidgets();
    }

    private void refreshWidgets() {
        if (naviLightButton != null) naviLightButton.setMessage(booleanOption("navi_moving_light", naviMovingLight));
        if (naviSilentButton != null) naviSilentButton.setMessage(booleanOption("navi_silent", naviSilent));
        if (pickupSoundsButton != null) pickupSoundsButton.setMessage(booleanOption("replace_pickup_sounds", replacePickupSounds));
    }

    private void saveAndClose() {
        ZSSConfig.CLIENT.magicBarDisplayMode.set(magicBarDisplayMode);
        ZSSConfig.CLIENT.magicBarTextMode.set(magicBarTextMode);
        ZSSConfig.CLIENT.magicBarPosition.set(magicBarPosition);
        ZSSConfig.CLIENT.magicBarCustomX.set(MagicBarLayout.clampRatio(magicBarCustomX));
        ZSSConfig.CLIENT.magicBarCustomY.set(MagicBarLayout.clampRatio(magicBarCustomY));
        ZSSConfig.CLIENT.magicBarScale.set((double) MagicBarLayout.clampScale(magicBarScale));
        ZSSConfig.CLIENT.naviMovingLight.set(naviMovingLight);
        ZSSConfig.CLIENT.naviSilent.set(naviSilent);
        ZSSConfig.CLIENT.replacePickupSounds.set(replacePickupSounds);
        ZSSConfig.CLIENT_SPEC.save();
        onClose();
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(parent);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static Component booleanOption(String key, boolean enabled) {
        return Component.translatable("screen.zeldaswordskills_remastered.config." + key,
                enabled ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
    }
}
