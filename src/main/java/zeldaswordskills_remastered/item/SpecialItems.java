package zeldaswordskills_remastered.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import zeldaswordskills_remastered.entity.NaviCreature;
import zeldaswordskills_remastered.entity.NaviService;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.world.MagicMirrorService;

import javax.annotation.Nullable;
import java.util.List;

public final class SpecialItems {
    private SpecialItems() {}

    public static final class MagicMirror extends Item {
        public MagicMirror(Properties properties) { super(properties.durability(256)); }
        @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
        @Override public int getUseDuration(ItemStack stack) { return MagicMirrorService.CHARGE_TICKS; }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (!MagicMirrorService.canUse(player)) return InteractionResultHolder.fail(player.getItemInHand(hand));
            player.startUsingItem(hand); return InteractionResultHolder.consume(player.getItemInHand(hand));
        }
        @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
            if (living instanceof ServerPlayer player && MagicMirrorService.canUse(player)) {
                MagicMirrorService.start(player);
                stack.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(player.getUsedItemHand()));
            }
            return stack;
        }
    }

    public static final class FairyBottle extends Item {
        public FairyBottle(Properties properties) { super(properties); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.getHealth() >= player.getMaxHealth()) return InteractionResultHolder.fail(stack);
            if (!level.isClientSide) {
                player.heal(10.0F);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
        public static boolean releaseFairy(ServerPlayer player, DamageSource source) {
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    || source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) return false;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!stack.isEmpty() && stack.getItem() instanceof FairyBottle) {
                    ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
                    stack.shrink(1);
                    if (stack.isEmpty()) player.getInventory().setItem(slot, empty);
                    else if (!player.getInventory().add(empty)) player.drop(empty, false);
                    player.setHealth(Math.min(player.getMaxHealth(), 10.0F));
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 9));
                    player.sendSystemMessage(Component.translatable("message.zeldaswordskills_remastered.fairy_revive"));
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * A bottle holding the player's Navi. Capturing the fairy stores nothing but the player's
     * stable Navi identity, so releasing it always restores the same fairy rather than a copy.
     * Right-clicking an owned Navi with an empty vanilla bottle fills this item; using the filled
     * bottle releases the fairy again.
     */
    public static final class NaviBottle extends Item {
        public NaviBottle(Properties properties) { super(properties); }

        /**
         * Bottles {@code navi} into the player's held hand. The fairy is only marked inactive; its
         * UUID survives on the player so the same Navi can be released later.
         */
        public static InteractionResult capture(ServerPlayer player, NaviCreature navi, InteractionHand hand) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.is(Items.GLASS_BOTTLE)) return InteractionResult.PASS;
            if (!navi.isAlive() || navi.level() != player.level()) return InteractionResult.FAIL;
            if (!player.getUUID().equals(navi.ownerUuid())
                    || !navi.getUUID().equals(NaviCreature.savedNaviId(player).orElse(null))) {
                player.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.navi_not_yours"), true);
                return InteractionResult.FAIL;
            }
            NaviService.markActive(player, false);
            navi.discard();
            ItemStack bottled = new ItemStack(ZSSRegistries.NAVI_BOTTLE.get());
            player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(held, player, bottled));
            player.level().playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return InteractionResult.CONSUME;
        }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
            if (NaviService.hasLoadedEntity(serverPlayer)) {
                serverPlayer.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.navi_already_out"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (NaviService.summon(serverPlayer) == null) {
                serverPlayer.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.navi_no_space"), true);
                return InteractionResultHolder.fail(stack);
            }
            level.playSound(null, serverPlayer.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.NEUTRAL, 1.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
                player.setItemInHand(hand, net.minecraft.world.item.ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("tooltip.zeldaswordskills_remastered.navi_bottle").withStyle(ChatFormatting.AQUA));
        }
    }

    public static final class LinksHouse extends Item {
        public LinksHouse(Properties properties) { super(properties); }
        @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("message.zeldaswordskills_remastered.house_space").withStyle(ChatFormatting.GRAY));
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
            if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.FAIL;
            if (!LinksTreeHouse.place(player, context.getClickedPos().relative(context.getClickedFace()),
                    context.getHorizontalDirection())) {
                player.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.house_space"), true);
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
            player.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.house_success"), true);
            return InteractionResult.CONSUME;
        }
    }
}
