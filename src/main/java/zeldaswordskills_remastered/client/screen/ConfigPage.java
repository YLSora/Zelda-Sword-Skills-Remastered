package zeldaswordskills_remastered.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Shared sizing and navigation for the mod's own settings screens. */
abstract class ConfigPage extends Screen {
    static final int TOP = 32;
    static final int ROW = 24;
    static final int GAP = 8;
    @Nullable private final Screen parent;

    ConfigPage(@Nullable Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    static Component label(String key, Object... args) {
        return Component.translatable("screen.zeldaswordskills_remastered.config." + key, args);
    }

    static int contentWidth(int width) { return Math.min(310, width - 20); }
    int span() { return contentWidth(width); }
    int left() { return (width - span()) / 2; }
    int bottom() { return height - 28; }

    Button button(Component name, int y, Button.OnPress press) {
        return addRenderableWidget(Button.builder(name, press).bounds(left(), y, span(), 20).build());
    }

    void footer(Runnable reset, Runnable save) {
        int w = (span() - 2 * GAP) / 3;
        addRenderableWidget(Button.builder(label("reset"), b -> reset.run())
                .bounds(left(), bottom(), w, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(left() + w + GAP, bottom(), span() - 2 * (w + GAP), 20).build());
        addRenderableWidget(Button.builder(label("save"), b -> {
            save.run();
            onClose();
        }).bounds(left() + span() - w, bottom(), w, 20).build());
    }

    @Override public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
