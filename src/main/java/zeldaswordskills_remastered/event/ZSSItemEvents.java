package zeldaswordskills_remastered.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.combat.FlashAssault;
import zeldaswordskills_remastered.entity.ElementalDamage;
import zeldaswordskills_remastered.entity.projectile.SwordBeam;
import zeldaswordskills_remastered.entity.projectile.ZeldaArrow;
import zeldaswordskills_remastered.item.EquipmentItem;
import zeldaswordskills_remastered.item.SpecialItems;
import zeldaswordskills_remastered.item.ZeldaCombatItems;
import zeldaswordskills_remastered.item.ProgressionItem;
import zeldaswordskills_remastered.item.LiftItems;
import zeldaswordskills_remastered.progression.AcquisitionService;
import zeldaswordskills_remastered.registry.ZSSRegistries;
import zeldaswordskills_remastered.config.ZSSConfig;

/** Non-persistent equipment runtime. Fixed-duration effects avoid modifier accumulation across relogs. */
@Mod.EventBusSubscriber(modid = ZeldaSwordSkills_Remastered.MOD_ID)
public final class ZSSItemEvents {
    private ZSSItemEvents() {}

    @SubscribeEvent
    public static void jump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        // Adjust only the launch impulse so Jump Boost still contributes normally.
        double impulse = 0.0D;
        if (player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof EquipmentItem boots) {
            impulse += switch (boots.gear()) {
                case PEGASUS_BOOTS -> 0.13D;
                case HEAVY_BOOTS -> -0.115D; // 0.305 launch speed with 1.5x gravity peaks at ~0.55 blocks.
                default -> 0.0D;
            };
        }
        if (EquipmentItem.isWearingMask(player, EquipmentItem.Gear.BUNNY_HOOD)) {
            impulse += 0.30D;
        }
        if (impulse != 0.0D) player.setDeltaMovement(player.getDeltaMovement().add(0.0D, impulse, 0.0D));
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (EquipmentItem.isWearingMask(player, EquipmentItem.Gear.DEKU_MASK)) {
            event.setDistance(0.0F);
            event.setDamageMultiplier(0.0F);
            return;
        }
        if (EquipmentItem.isWearingMask(player, EquipmentItem.Gear.BUNNY_HOOD)) {
            event.setDistance(Math.max(0.0F, event.getDistance() - 5.0F));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void explosionDetonate(ExplosionEvent.Detonate event) {
        if (event.getExplosion().getDirectSourceEntity() instanceof Player player) {
            event.getAffectedEntities().remove(player);
        }
    }

    @SubscribeEvent
    public static void changeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof Player player
                && EquipmentItem.isWearingMask(player, EquipmentItem.Gear.SPOOKY_MASK)
                && event.getEntity().getLastHurtByMob() != player) {
            event.setNewTarget(null);
            if (!(event.getEntity() instanceof Mob mob && mob.getTarget() == player)) {
                event.setCanceled(true);
            }
        }
    }

    public static boolean isScentSoilBlock(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.FARMLAND);
    }

    public static ItemStack rollScentsMushroom(BlockState state, RandomSource random) {
        if (!isScentSoilBlock(state) || random.nextInt(32) != 0) return ItemStack.EMPTY;
        return new ItemStack(random.nextInt(4) == 0 ? Items.RED_MUSHROOM : Items.BROWN_MUSHROOM);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void blockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && !player.isCreative()
                && event.getLevel() instanceof ServerLevel server
                && EquipmentItem.isWearingMask(player, EquipmentItem.Gear.MASK_OF_SCENTS)) {
            ItemStack bonus = rollScentsMushroom(event.getState(), server.getRandom());
            if (!bonus.isEmpty()) Block.popResource(server, event.getPos(), bonus);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        consumeInventoryPickups(player);
        if (player.isAlive() && player.tickCount % 40 == 0) {
            ZSSCapabilities.get(player).ifPresent(data -> {
                if (!ZSSConfig.SERVER.masterMode.get() && data.restoreMagic(1.0F))
                    zeldaswordskills_remastered.network.ZSSNetwork.syncPlayerData(player);
            });
        }
        if (player.isAlive() && !player.isSpectator()
                && EquipmentItem.isWearingMask(player, EquipmentItem.Gear.DEKU_MASK)
                && !player.onGround() && !player.isInWaterOrBubble() && !player.isInLava()
                && !player.onClimbable() && !player.isPassenger()
                && !player.getAbilities().flying && !player.isFallFlying()) {
            MobEffectInstance slowFalling = player.getEffect(MobEffects.SLOW_FALLING);
            if (slowFalling == null || slowFalling.endsWithin(2)) {
                effect(player, MobEffects.SLOW_FALLING, 6, 0);
            }
            player.resetFallDistance();
        }
        if ((player.tickCount & 3) != 0) return;
        int goronPieces = 0;
        for (ItemStack stack : player.getArmorSlots()) {
            if (!(stack.getItem() instanceof EquipmentItem equipment)) continue;
            if (equipment.gear() == EquipmentItem.Gear.GORON) goronPieces++;
            apply(player, equipment.gear());
        }
        if (goronPieces == 4 && player.isOnFire()) player.clearFire();
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (player.tickCount % 64 == 0 && head.getItem() instanceof EquipmentItem equipment
                && equipment.gear() == EquipmentItem.Gear.COUPLES_MASK) {
            player.level().getEntitiesOfClass(net.minecraft.world.entity.npc.Villager.class, player.getBoundingBox().inflate(8.0D, 3.0D, 8.0D),
                    net.minecraft.world.entity.LivingEntity::isAlive).forEach(villager -> {
                        villager.getInventory().addItem(new ItemStack(net.minecraft.world.item.Items.BREAD, 3));
                        villager.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80));
                        if (player.level() instanceof net.minecraft.server.level.ServerLevel server)
                            server.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                                    villager.getX(), villager.getY() + 1.5D, villager.getZ(), 1, .2D, .2D, .2D, 0.0D);
                    });
        }
    }

    private static void consumeInventoryPickups(ServerPlayer player) {
        if (player.isCreative() || !player.isAlive()) return;
        boolean consumed = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            consumed |= ProgressionItem.consumeSmallHearts(player, player.getInventory().getItem(slot));
            consumed |= ProgressionItem.consumeSkulltulaTokens(player, player.getInventory().getItem(slot));
        }
        consumed |= ProgressionItem.consumeSmallHearts(player, player.containerMenu.getCarried());
        consumed |= ProgressionItem.consumeSkulltulaTokens(player, player.containerMenu.getCarried());
        if (consumed) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            if (player.containerMenu != player.inventoryMenu) player.inventoryMenu.broadcastChanges();
        }
    }

    private static void apply(ServerPlayer player, EquipmentItem.Gear gear) {
        switch (gear) {
            case GORON, GORON_MASK -> effect(player, MobEffects.FIRE_RESISTANCE, 10, 0);
            case ZORA, ZORA_MASK -> {
                effect(player, MobEffects.WATER_BREATHING, 10, 0);
                if (player.isInWater()) effect(player, MobEffects.DOLPHINS_GRACE, 10, 0);
                else effect(player, MobEffects.MOVEMENT_SLOWDOWN, 10, 0);
            }
            case HEAVY_BOOTS -> {
                effect(player, MobEffects.DAMAGE_RESISTANCE, 10, 0);
            }
            case MASK_OF_SCENTS -> effect(player, MobEffects.LUCK, 10, 0);
            case STONE_MASK -> effect(player, MobEffects.INVISIBILITY, 10, 0);
            case GERUDO_MASK -> effect(player, MobEffects.HERO_OF_THE_VILLAGE, 10, 0);
            case GIBDO_MASK -> { effect(player, MobEffects.DAMAGE_RESISTANCE, 10, 0); effect(player, MobEffects.MOVEMENT_SLOWDOWN, 10, 0); }
            case KEATON_MASK -> effect(player, MobEffects.LUCK, 10, 1);
            case SKULL_MASK -> effect(player, MobEffects.NIGHT_VISION, 220, 0);
            case MASK_OF_TRUTH -> player.level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                    player.getBoundingBox().inflate(12.0D), net.minecraft.world.entity.LivingEntity::isAlive)
                    .forEach(monster -> monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10, 0, true, false)));
            case DEKU_MASK -> effect(player, MobEffects.JUMP, 10, 1);
            case GIANTS_MASK -> {
                effect(player, MobEffects.DAMAGE_BOOST, 10, 1);
                effect(player, MobEffects.DAMAGE_RESISTANCE, 10, 1);
                effect(player, MobEffects.MOVEMENT_SLOWDOWN, 10, 0);
            }
            case FIERCE_DEITY_MASK -> {
                effect(player, MobEffects.DAMAGE_BOOST, 10, 2);
                refreshRegeneration(player, 1);
            }
            case MAJORA_MASK -> {
                effect(player, MobEffects.DAMAGE_BOOST, 10, 1);
                effect(player, MobEffects.MOVEMENT_SPEED, 10, 1);
            }
            default -> { }
        }
    }

    private static void effect(ServerPlayer player, net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, true, false, true));
    }

    private static void refreshRegeneration(ServerPlayer player, int amplifier) {
        int interval = Math.max(1, 50 >> amplifier);
        MobEffectInstance active = player.getEffect(MobEffects.REGENERATION);
        if (active == null || active.getAmplifier() < amplifier) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, interval * 2 - 1, amplifier, true, false, true));
        } else if (active.getAmplifier() == amplifier && active.getDuration() < interval) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, active.getDuration() + interval, amplifier, true, false, true));
        }
    }


    public static final float RUBBER_BOOTS_SHOCK_MULTIPLIER = 0.5F;

    public static boolean wearsRubberBoots(LivingEntity entity) {
        return EquipmentItem.isWearing(entity, EquipmentSlot.FEET, EquipmentItem.Gear.RUBBER_BOOTS);
    }

    public static int adjustShockStunDuration(LivingEntity target, int baseDuration) {
        return wearsRubberBoots(target) ? Math.max(1, baseDuration / 2) : baseDuration;
    }

    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSource().is(DamageTypes.LIGHTNING_BOLT)
                && player.getPersistentData().getLong("zss_yellow_protection_until") >= player.level().getGameTime()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void shieldBlocked(net.minecraftforge.event.entity.living.ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getBlockedDamage() <= 0
                || !(player.getUseItem().getItem() instanceof ZeldaCombatItems.Shield shield)) return;
        Entity direct = event.getDamageSource().getDirectEntity();
        if (shield.reflective() && direct instanceof Projectile projectile) {
            projectile.setOwner(player);
            projectile.setDeltaMovement(projectile.getDeltaMovement().scale(-1.15D));
            projectile.hurtMarked = true;
        }
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (wearsRubberBoots(event.getEntity())
                && (event.getSource().is(DamageTypes.LIGHTNING_BOLT)
                || ElementalDamage.from(event.getSource()) == ElementalDamage.Element.LIGHTNING)) {
            event.setAmount(event.getAmount() * RUBBER_BOOTS_SHOCK_MULTIPLIER);
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (FlashAssault.isMeleeAttack(event.getSource())
                && player.getMainHandItem().getItem() instanceof ZeldaCombatItems.Sword sword && sword.twoHanded()
                && !player.getOffhandItem().isEmpty()) event.setAmount(Math.min(1.0F, event.getAmount()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void fairyRevive(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && SpecialItems.FairyBottle.releaseFairy(player, event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LiftItems.HeldBlock.settleInventory(player);
        var source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer attacker
                && (FlashAssault.isMeleeAttack(source)
                || source.getDirectEntity() instanceof SwordBeam beam && beam.wasFiredFrom(attacker.getMainHandItem()))) {
            AcquisitionService.recordTemperedSwordKill(attacker, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void livingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer)) return;
        AcquisitionService.rollMobDrops(event.getEntity(), event.getEntity().getRandom())
                .forEach(stack -> event.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(
                        event.getEntity().level(), event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ(), stack)));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) LiftItems.HeldBlock.settleInventory(player);
    }

    @SubscribeEvent
    public static void destroyedItem(PlayerDestroyItemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getOriginal().getItem() instanceof ZeldaCombatItems.Sword sword)
                || sword.masterSword() || event.getOriginal().is(zeldaswordskills_remastered.registry.ZSSRegistries.BROKEN_SWORD.get())) return;
        ItemStack broken = new ItemStack(zeldaswordskills_remastered.registry.ZSSRegistries.BROKEN_SWORD.get());
        if (!player.getInventory().add(broken)) player.drop(broken, false);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void arrowLoose(ArrowLooseEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack bow = event.getBow();
        if (bow.is(Items.CROSSBOW) && bow.hasTag()) {
            // A crossbow charged before the ammo change skips vanilla's tag check when fired.
            var loaded = bow.getTag().getList("ChargedProjectiles", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < loaded.size(); i++) {
                ItemStack ammo = ItemStack.of(loaded.getCompound(i));
                if (!(ammo.getItem() instanceof ZeldaCombatItems.ElementArrow)) continue;
                event.setCanceled(true);
                CrossbowItem.setCharged(bow, false);
                bow.removeTagKey("ChargedProjectiles");
                // Multishot loads three copies but consumes only one arrow.
                if (!player.getAbilities().instabuild) player.getInventory().placeItemBackInInventory(ammo.copyWithCount(1), false);
                return;
            }
            return;
        }
        if (event.getCharge() < 0 || BowItem.getPowerForTime(event.getCharge()) < 0.1F) return;
        ItemStack ammo = player.getProjectile(bow);
        if (!(ammo.getItem() instanceof ZeldaCombatItems.ElementArrow arrow)) return;
        if (!(bow.getItem() instanceof ZeldaCombatItems.HeroBow)) {
            event.setCanceled(true);
            return;
        }
        float cost = switch (arrow.kind()) {
            case FIRE, ICE, LIGHT -> 10.0F;
            default -> 0.0F;
        };
        if (cost == 0.0F) return;
        boolean paid = ZSSCapabilities.get(player).map(data -> data.consumeMagic(cost)).orElse(false);
        if (!paid) {
            event.setCanceled(true);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.zeldaswordskills_remastered.arrow_magic_required", cost), true);
            return;
        }
        zeldaswordskills_remastered.network.ZSSNetwork.syncPlayerData(player);
    }

    @SubscribeEvent
    public static void arrowImpact(ProjectileImpactEvent event) {
        if (event.getImpactResult() != ProjectileImpactEvent.ImpactResult.DEFAULT
                && event.getImpactResult() != ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT) return;
        if (!(event.getProjectile() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow)
                || arrow.level().isClientSide || arrow.getPersistentData().getBoolean("zss_arrow_used")) return;
        // Forge posts this before ZeldaArrow checks armor reflection and applies shooter-owned damage.
        if (arrow instanceof ZeldaArrow && event.getRayTraceResult() instanceof EntityHitResult) return;
        String kind = arrow.getPersistentData().getString("zss_arrow");
        if (kind.isEmpty()) return;
        arrow.getPersistentData().putBoolean("zss_arrow_used", true);
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof net.minecraft.world.entity.LivingEntity living) {
            switch (kind) {
                case "fire" -> living.setSecondsOnFire(5);
                case "ice" -> living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                case "light" -> living.hurt(arrow.damageSources().magic(), 5.0F);
            }
        }
        if (event.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult blockHit
                && arrow.level() instanceof net.minecraft.server.level.ServerLevel server) {
            net.minecraft.core.BlockPos block = blockHit.getBlockPos();
            net.minecraft.core.BlockPos adjacent = block.relative(blockHit.getDirection());
            if (kind.equals("fire") && server.getBlockState(adjacent).canBeReplaced()
                    && net.minecraft.world.level.block.BaseFireBlock.canBePlacedAt(server, adjacent, blockHit.getDirection()))
                server.setBlockAndUpdate(adjacent, net.minecraft.world.level.block.BaseFireBlock.getState(server, adjacent));
            else if (kind.equals("ice") && server.getBlockState(block).is(net.minecraft.world.level.block.Blocks.WATER))
                server.setBlockAndUpdate(block, net.minecraft.world.level.block.Blocks.ICE.defaultBlockState());
        }
        // Forge fires this before onHit. ZeldaArrow owns its explosion there, after shield reflection.
        if (kind.endsWith("bomb") && !(arrow instanceof ZeldaArrow)) {
            ZeldaArrow.detonate(arrow, event.getRayTraceResult(), kind);
            if (event.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult) {
                // Avoid a second switch activation via the vanilla block hit callback.
                event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            }
        }
    }

    @SubscribeEvent
    public static void pickup(EntityItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getItem().getItem().getItem() instanceof ProgressionItem item)) return;
        ItemStack stack = event.getItem().getItem();
        if (!item.applyOnPickup(player, stack)) return;
        // Small hearts play their sound in the shared consumption path.
        if (item.kind() != ProgressionItem.Kind.SMALL_HEART) {
            player.playNotifySound(SoundEvents.ITEM_PICKUP,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.2F, 1.0F);
        }
        event.setCanceled(true);
        if (stack.isEmpty()) event.getItem().discard();
    }

    @SubscribeEvent
    public static void containerClosed(PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean found = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ZSSRegistries.getItem("skill_orb")) || !stack.getOrCreateTag().getBoolean(ProgressionItem.CHEST_SKILL_TAG)) continue;
            stack.getOrCreateTag().remove(ProgressionItem.CHEST_SKILL_TAG);
            found = true;
        }
        if (found) zeldaswordskills_remastered.progression.ZSSAdvancementService.skillOrbFromChest(player);
    }
}
