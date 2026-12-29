package zeldaswordskills_remastered.event;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.item.CeramicJarItem;
import zeldaswordskills_remastered.network.ZSSNetwork;
import zeldaswordskills_remastered.worldgen.SecretRoomBounds;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = ZeldaSwordSkills_Remastered.MOD_ID)
public final class SecretRoomRestrictions {
    public static final String CLIENT_FLAG = "zss_inside_secret_room";
    private record Location(BlockPos pos, boolean inside) {}
    private static final Map<ServerPlayer, Location> LAST_LOCATION = new WeakHashMap<>();

    private SecretRoomRestrictions() {}

    // The client only suppresses predictions. Every use is checked against the server's structure data.
    private static boolean inside(Player player) {
        return player.level().isClientSide
                ? player.getPersistentData().getBoolean(CLIENT_FLAG)
                : SecretRoomBounds.contains(player);
    }

    private static boolean zssItem(ItemStack stack) {
        return ZeldaSwordSkills_Remastered.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    private static boolean reject(Player player) {
        if (!inside(player)) return false;
        if (player instanceof ServerPlayer server) {
            server.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.secret_room.restricted")
                    .withStyle(ChatFormatting.RED), true);
        }
        return true;
    }

    // Called after block interaction, so holding building material never prevents opening a chest.
    public static boolean denyUseOn(Player player, ItemStack stack) {
        if (stack.getItem() instanceof CeramicJarItem && !player.isSecondaryUseActive()) return false;
        if (stack.getItem() instanceof BlockItem item) {
            if (player.isCreative()) return false;
            Block block = item.getBlock();
            if (block instanceof MechanismBlocks.Peg || block instanceof TorchBlock || block instanceof LanternBlock) {
                return false;
            }
            return reject(player);
        }
        // LiftItems.HeldBlock and all other ZSS tools use their own placement logic.
        return (!player.isCreative() && (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE))
                || stack.getItem() instanceof MinecartItem && !zssItem(stack)) && reject(player);
    }

    private static boolean riptide(ItemStack stack) {
        return stack.getItem() instanceof TridentItem && EnchantmentHelper.getRiptide(stack) > 0 && !zssItem(stack);
    }

    private static boolean mobilityItem(ItemStack stack) {
        if (stack.is(Items.ENDER_PEARL) || stack.is(Items.CHORUS_FRUIT) || riptide(stack)) return true;
        if (stack.getItem() instanceof BoatItem) return !zssItem(stack);
        if (!(stack.getItem() instanceof PotionItem) || zssItem(stack)) return false;
        return PotionUtils.getMobEffects(stack).stream().anyMatch(effect ->
                effect.getEffect() == MobEffects.JUMP || effect.getEffect() == MobEffects.MOVEMENT_SPEED
                        || effect.getEffect() == MobEffects.SLOW_FALLING || effect.getEffect() == MobEffects.LEVITATION
                        || effect.getEffect() == MobEffects.DOLPHINS_GRACE);
    }

    @SubscribeEvent
    public static void useItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        // Filled buckets and floating plants place blocks through Item.use, not ItemStack.useOn.
        boolean placesBlock = stack.getItem() instanceof PlaceOnWaterBlockItem
                || stack.getItem() instanceof BucketItem bucket && bucket.getFluid() != Fluids.EMPTY && !zssItem(stack);
        boolean drainsOutlet = stack.is(Items.BUCKET) && event.getEntity().pick(5, 1, true) instanceof BlockHitResult hit
                && MechanismBlocks.WeightSocket.isLavaOutlet(event.getLevel(), hit.getBlockPos());
        if ((placesBlock && !event.getEntity().isCreative() || drainsOutlet || mobilityItem(stack)) && reject(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void releaseTrident(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity() instanceof Player player && riptide(event.getItem()) && reject(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void pearlLanded(EntityTeleportEvent.EnderPearl event) {
        if (inside(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void frostWalker(BlockEvent.EntityPlaceEvent event) {
        // Forge fires this hook for Frost Walker before it changes a water source to ice.
        if (event.getEntity() instanceof Player player && event.getPlacedBlock().is(Blocks.WATER)
                && event.getBlockSnapshot().getReplacedBlock().is(Blocks.WATER) && inside(player)) {
            event.setCanceled(true);
        }
    }

    public static boolean denyGliding(Player player) {
        return !zssItem(player.getItemBySlot(EquipmentSlot.CHEST)) && inside(player);
    }

    static void sync(ServerPlayer player) {
        LAST_LOCATION.remove(player);
        updateLocation(player);
    }

    private static boolean updateLocation(ServerPlayer player) {
        Location last = LAST_LOCATION.get(player);
        BlockPos pos = player.blockPosition();
        if (last != null && last.pos().equals(pos)) return last.inside();
        boolean inside = SecretRoomBounds.contains(player);
        LAST_LOCATION.put(player, new Location(pos, inside));
        if (last == null || last.inside() != inside) ZSSNetwork.syncSecretRoom(player, inside);
        return inside;
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Player player = event.player;
        boolean restricted = player instanceof ServerPlayer server ? updateLocation(server) : inside(player);
        if (!restricted) return;
        if (player.isFallFlying() && !zssItem(player.getItemBySlot(EquipmentSlot.CHEST))) player.stopFallFlying();
        if (player.isUsingItem() && mobilityItem(player.getUseItem())) player.stopUsingItem();
    }
}
