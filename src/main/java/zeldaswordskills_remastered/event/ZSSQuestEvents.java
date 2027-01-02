package zeldaswordskills_remastered.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.entity.NaviCreature;
import zeldaswordskills_remastered.entity.NaviDialogueService;
import zeldaswordskills_remastered.item.SpecialItems;
import zeldaswordskills_remastered.progression.AcquisitionService;
import zeldaswordskills_remastered.quest.QuestService;

@Mod.EventBusSubscriber(modid = ZeldaSwordSkills_Remastered.MOD_ID)
public final class ZSSQuestEvents {
    private ZSSQuestEvents() {
    }

    @SubscribeEvent
    public static void namedVillager(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Villager villager && !villager.level().isClientSide
                && villager.hasCustomName()) QuestService.convertNamedVillager(villager);
    }

    @SubscribeEvent
    public static void interactEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof NaviCreature navi) {
            if (event.getEntity().getItemInHand(event.getHand()).is(Items.GLASS_BOTTLE)) {
                InteractionResult result = event.getEntity() instanceof ServerPlayer player
                        ? SpecialItems.NaviBottle.capture(player, navi, event.getHand())
                        : InteractionResult.SUCCESS;
                event.setCancellationResult(result);
                event.setCanceled(true);
                return;
            }
            // Consume the main-hand click on the client too, before it tries the offhand item.
            if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity().isShiftKeyDown()
                    && event.getEntity().getMainHandItem().isEmpty()
                    && (event.getLevel().isClientSide || event.getEntity() instanceof ServerPlayer player
                    && NaviDialogueService.interact(player, navi))) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
                return;
            }
            if (!event.getEntity().getItemInHand(event.getHand()).isEmpty()) event.setCanceled(true);
            return;
        }
        if (event.getEntity().level().isClientSide && event.getTarget() instanceof Villager villager
                && (QuestService.isCursedMan(villager) || QuestService.isMaskShopVillager(villager))
                && !event.getEntity().getItemInHand(event.getHand()).is(Items.NAME_TAG)) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if (event.getEntity().level().isClientSide && event.getTarget() instanceof Villager villager
                && QuestService.isNamedSongTeacher(villager, event.getEntity().getItemInHand(event.getHand()))) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (AcquisitionService.interact(player, event.getTarget(), event.getHand())
                || event.getTarget() instanceof Villager villager && QuestService.interactVillager(player, villager, event.getHand())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void attackEntity(AttackEntityEvent event) {
        if (event.getTarget() instanceof NaviCreature) {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player && (QuestService.attackForTrade(player, event.getTarget())
                || AcquisitionService.repairGiantSword(player, event.getTarget()))) {
            event.setCanceled(true);
        }
    }
}
