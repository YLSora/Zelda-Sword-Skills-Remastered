package zeldaswordskills_remastered.client;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.item.EquipmentItem;
import zeldaswordskills_remastered.item.ZeldaCombatItems;

/** Applies Hawkeye Mask bow zoom (4x vanilla bow FOV reduction) and vanilla bow zoom for Hero's Bow. */
@Mod.EventBusSubscriber(modid = ZeldaSwordSkills_Remastered.MOD_ID, value = Dist.CLIENT)
public final class HawkeyeFovHandler {
    private HawkeyeFovHandler() {}

    public static float computeFovModifier(float currentFov, ItemStack useItem, int ticksUsing, boolean wearingHawkeye) {
        if (useItem == null || !(useItem.getItem() instanceof BowItem)) return currentFov;
        boolean heroBow = useItem.getItem() instanceof ZeldaCombatItems.HeroBow;
        float draw = heroBow ? ZeldaCombatItems.HeroBow.drawProgress(useItem, ticksUsing)
                : (float) ticksUsing / BowItem.MAX_DRAW_DURATION;
        return applyZoom(currentFov, useItem.is(Items.BOW), heroBow, draw, wearingHawkeye);
    }

    public static float computeFovModifier(float currentFov, boolean vanillaBow, boolean heroBow,
                                           int ticksUsing, boolean wearingHawkeye) {
        return applyZoom(currentFov, vanillaBow, heroBow, (float) ticksUsing / BowItem.MAX_DRAW_DURATION, wearingHawkeye);
    }

    private static float applyZoom(float currentFov, boolean vanillaBow, boolean heroBow,
                                   float draw, boolean wearingHawkeye) {
        if (!wearingHawkeye && !heroBow) return currentFov;

        float charge = Mth.clamp(draw, 0.0F, 1.0F);
        charge *= charge;

        float baseFov;
        if (vanillaBow) {
            float vanillaBowScale = 1.0F - charge * 0.15F;
            baseFov = vanillaBowScale > 0.001F ? currentFov / vanillaBowScale : currentFov;
        } else {
            baseFov = currentFov;
        }

        float magify = wearingHawkeye ? 4.0F : 1.0F;
        return baseFov * (1.0F - charge * 0.15F * magify);
    }

    @SubscribeEvent
    public static void onComputeFov(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        if (!player.isUsingItem()) return;
        ItemStack useItem = player.getUseItem();
        boolean wearingHawkeye = EquipmentItem.isWearingMask(player, EquipmentItem.Gear.HAWKEYE_MASK);
        float updated = computeFovModifier(event.getFovModifier(), useItem, player.getTicksUsingItem(), wearingHawkeye);
        if (updated != event.getFovModifier()) {
            event.setNewFovModifier(updated);
        }
    }
}
