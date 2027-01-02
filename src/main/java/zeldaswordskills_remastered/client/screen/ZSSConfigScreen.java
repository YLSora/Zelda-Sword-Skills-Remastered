package zeldaswordskills_remastered.client.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.client.ServerSettings.Page;
import zeldaswordskills_remastered.config.ZSSConfig;

/** Pages own their drafts. Returning from Configured must never write back stale client values. */
public final class ZSSConfigScreen extends ConfigPage {
    public ZSSConfigScreen(@Nullable Screen parent) {
        super(parent, label("title"));
    }

    @Override protected void init() {
        boolean configured = ModList.get().isLoaded("configured");
        int rows = Page.values().length + (configured ? 4 : 3);
        int spacing = Math.min(ROW, (bottom() - TOP) / rows);
        var client = ZSSConfig.CLIENT;
        int y = TOP;
        button(label("edit_magic_bar"), y, b -> minecraft.setScreen(new MagicBarLayoutScreen(this)));
        button(label("navi.open"), y += spacing, b -> minecraft.setScreen(new OptionsPage(this, "navi",
                "navi_moving_light", client.naviMovingLight, "navi_silent", client.naviSilent)));
        button(label("misc.open"), y += spacing, b -> minecraft.setScreen(new OptionsPage(this, "misc",
                "replace_pickup_sounds", client.replacePickupSounds, "rename_emeralds", client.renameEmeralds)));
        for (Page page : Page.values()) {
            button(ServerConfigScreen.openLabel(page), y += spacing, b -> minecraft.setScreen(new ServerConfigScreen(this, page)));
        }
        if (configured) button(Component.literal("Configured..."), y + spacing, this::openConfigured);
        button(CommonComponents.GUI_DONE, bottom(), b -> onClose());
    }

    private void openConfigured(Button button) {
        // The Forge helper discovers all of our registered specs, including per-world settings.
        try {
            var mod = ModList.get().getModContainerById(ZeldaSwordSkills_Remastered.MOD_ID).orElseThrow();
            var factory = Class.forName("com.mrcrayfish.configured.util.ForgeConfigScreenHelper")
                    .getMethod("createForgeConfigSelectionScreen", Screen.class, Component.class,
                            ModContainer.class, ResourceLocation.class);
            minecraft.setScreen((Screen) factory.invoke(null, this, title, mod, BACKGROUND_LOCATION));
        } catch (ReflectiveOperationException | LinkageError error) {
            ZeldaSwordSkills_Remastered.LOGGER.warn("Could not open Configured", error);
            button.setMessage(label("configured_unavailable"));
            button.active = false;
        }
    }

    private static final class OptionsPage extends ConfigPage {
        private final Option first;
        private final Option second;

        OptionsPage(Screen parent, String group, String key, BooleanValue field, String otherKey, BooleanValue other) {
            super(parent, label(group + ".title"));
            first = new Option(key, field);
            second = new Option(otherKey, other);
        }

        @Override protected void init() {
            first.add(TOP);
            second.add(TOP + ROW);
            footer(() -> {
                first.value = first.field.getDefault();
                second.value = second.field.getDefault();
                rebuildWidgets();
            }, () -> {
                first.field.set(first.value);
                second.field.set(second.value);
                ZSSConfig.CLIENT_SPEC.save();
            });
        }

        private final class Option {
            final String key;
            final BooleanValue field;
            boolean value;

            Option(String key, BooleanValue field) {
                this.key = key;
                this.field = field;
                value = field.get();
            }

            Component name() {
                return label(key, value ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
            }

            void add(int y) {
                button(name(), y, b -> {
                    value = !value;
                    b.setMessage(name());
                });
            }
        }
    }
}
