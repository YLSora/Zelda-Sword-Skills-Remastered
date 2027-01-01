package zeldaswordskills_remastered.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import zeldaswordskills_remastered.capability.ZSSCapabilities;
import zeldaswordskills_remastered.combat.BasicSwordSkill;
import zeldaswordskills_remastered.combat.FatalStrike;
import zeldaswordskills_remastered.entity.DarknutCreature;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SwordBeam extends Projectile {
    public static final float HITBOX_WIDTH = SwordBeamGeometry.HITBOX_WIDTH;
    public static final float HITBOX_HEIGHT = SwordBeamGeometry.HITBOX_HEIGHT;
    public static final double FLIGHT_SPEED = SwordBeamGeometry.FLIGHT_SPEED;

    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(SwordBeam.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FIERCE_DEITY = SynchedEntityData.defineId(SwordBeam.class, EntityDataSerializers.BOOLEAN);

    private float damage;
    private float maximumRange;
    private float traveled;
    private boolean piercing;
    private boolean decayOnPierce = true;
    private boolean reflected;
    private ItemStack firingSword = ItemStack.EMPTY;
    private FatalStrike.Attempt focusAttempt;
    private final Set<Integer> hitEntities = new HashSet<>();

    public SwordBeam(EntityType<? extends SwordBeam> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public SwordBeam(Level level, ServerPlayer owner, float damage, float maximumRange, boolean piercing) {
        this(level, owner, damage, maximumRange, piercing, true, 1.0F, false);
    }

    public SwordBeam(Level level, ServerPlayer owner, float damage, float maximumRange, boolean piercing, boolean decayOnPierce) {
        this(level, owner, damage, maximumRange, piercing, decayOnPierce, 1.0F, false);
    }

    public SwordBeam(Level level, ServerPlayer owner, float damage, float maximumRange, boolean piercing, boolean decayOnPierce,
                     float scale, boolean fierceDeity) {
        super(ZSSRegistries.SWORD_BEAM.get(), level);
        setOwner(owner);
        firingSword = owner.getMainHandItem();
        setNoGravity(true);
        this.damage = Math.max(0.0F, damage);
        this.maximumRange = Math.max(1.0F, maximumRange);
        this.piercing = piercing;
        this.decayOnPierce = decayOnPierce;
        entityData.set(SCALE, Math.max(0.1F, scale));
        entityData.set(FIERCE_DEITY, fierceDeity);
        ZSSCapabilities.get(owner).ifPresent(data -> focusAttempt = FatalStrike.watchAttack(owner, data));

        Vec3 direction = owner.getLookAngle().normalize();
        Vec3 originCenter = owner.getEyePosition().add(0.0D, -0.15D, 0.0D);
        Vec3 forwardCenter = originCenter.add(direction.scale(0.35D));
        BlockHitResult spawnClip = level.clip(new ClipContext(originCenter, forwardCenter,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        Vec3 spawnCenter = spawnClip.getType() == HitResult.Type.MISS ? forwardCenter : originCenter;

        setPos(spawnCenter.x, spawnCenter.y - getBbHeight() * 0.5D, spawnCenter.z);
        setDeltaMovement(direction.scale(FLIGHT_SPEED));

        double horizontal = direction.horizontalDistance();
        float initialYaw = horizontal > 1.0E-4D
                ? (float) (Mth.atan2(direction.x, direction.z) * Mth.RAD_TO_DEG)
                : -owner.getYRot();
        float initialPitch = (float) (Mth.atan2(direction.y, horizontal) * Mth.RAD_TO_DEG);
        setYRot(initialYaw);
        setXRot(initialPitch);
        yRotO = initialYaw;
        xRotO = initialPitch;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SCALE, 1.0F);
        entityData.define(FIERCE_DEITY, false);
    }

    public float beamScale() {
        return entityData.get(SCALE);
    }

    public boolean isFierceDeity() {
        return entityData.get(FIERCE_DEITY);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double size = getBoundingBox().getSize() * 4.0D;
        if (Double.isNaN(size)) size = 4.0D;
        size *= 64.0D;
        return distance < size * size;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 velocity = getDeltaMovement();
        double step = velocity.length();
        if (!level().isClientSide) {
            if (getOwner() instanceof ServerPlayer player && ZSSCapabilities.get(player).map(data -> data.activeSkillLevel(
                    zeldaswordskills_remastered.registry.ZSSContentIds.SWORD_BEAM) <= 0).orElse(false)) {
                discard();
                return;
            }
            double remaining = maximumRange - traveled;
            int maxTicks = Math.max(80, (int) Math.ceil(maximumRange / FLIGHT_SPEED) + 20);
            if (remaining <= 0.0D || tickCount >= maxTicks || step < 1.0E-6D) {
                discard();
                return;
            }
            if (step > remaining) {
                velocity = velocity.scale(remaining / step);
                setDeltaMovement(velocity);
                step = remaining;
            }
        } else if (step < 1.0E-6D) {
            return;
        }

        Vec3 startCenter = center();
        Vec3 endCenter = startCenter.add(velocity);
        BlockHitResult blockHit = level().clip(new ClipContext(startCenter, endCenter,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean portalHit = false;
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            BlockPos hitPos = blockHit.getBlockPos();
            BlockState hitState = level().getBlockState(hitPos);
            if (hitState.is(Blocks.NETHER_PORTAL)) {
                handleInsidePortal(hitPos);
                portalHit = true;
            } else if (hitState.is(Blocks.END_GATEWAY)) {
                BlockEntity blockEntity = level().getBlockEntity(hitPos);
                if (blockEntity instanceof TheEndGatewayBlockEntity gateway && TheEndGatewayBlockEntity.canEntityTeleport(this)) {
                    TheEndGatewayBlockEntity.teleportEntity(level(), hitPos, hitState, this, gateway);
                }
                portalHit = true;
            } else {
                endCenter = blockHit.getLocation();
            }
        }

        boolean reflectedThisTick = false;
        if (!level().isClientSide) {
            SwordBeamGeometry.Basis basis = SwordBeamGeometry.basis(velocity, getYRot());
            for (EntityHitResult entityHit : findEntityHits(startCenter, endCenter, basis)) {
                Vec3 before = getDeltaMovement();
                if (!ForgeEventFactory.onProjectileImpact(this, entityHit)) {
                    onHit(entityHit);
                }
                if (isRemoved()) return;
                if (getDeltaMovement().dot(before) < 0.0D) {
                    reflected = true;
                    reflectedThisTick = true;
                    syncRotationToMovement();
                    break;
                }
            }
            if (!reflectedThisTick && !portalHit && blockHit.getType() == HitResult.Type.BLOCK) {
                if (!ForgeEventFactory.onProjectileImpact(this, blockHit)) {
                    onHit(blockHit);
                }
                if (isRemoved()) return;
            }
        }

        checkInsideBlocks();
        if (!reflectedThisTick) {
            setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        }
        syncRotationToMovement();
        if (level().isClientSide) {
            spawnTrailParticles(velocity);
        } else {
            traveled += (float) step;
            if (traveled >= maximumRange) discard();
        }
    }

    private Vec3 center() {
        return new Vec3(getX(), getY() + getBbHeight() * 0.5D, getZ());
    }

    private List<EntityHitResult> findEntityHits(Vec3 startCenter, Vec3 endCenter, SwordBeamGeometry.Basis basis) {
        Vec3 move = endCenter.subtract(startCenter);
        double moveLenSqr = move.lengthSqr();
        double scale = beamScale();
        AABB sweepBounds = SwordBeamGeometry.sweptBounds(startCenter, endCenter, basis, scale);
        List<Entity> candidates = level().getEntities(this, sweepBounds, this::canHitEntity);
        if (candidates.isEmpty()) return List.of();

        Vec3 f = basis.forward();
        record OrderedHit(EntityHitResult hit, double order) { }
        List<OrderedHit> ordered = new ArrayList<>();
        for (Entity entity : candidates) {
            AABB box = entity.getBoundingBox();
            if (!SwordBeamGeometry.intersectsSweptBlade(box, startCenter, endCenter, basis, scale)) continue;
            Vec3 entityCenter = box.getCenter();
            double t = moveLenSqr > 1.0E-12D
                    ? Mth.clamp(entityCenter.subtract(startCenter).dot(move) / moveLenSqr, 0.0D, 1.0D)
                    : 0.0D;
            Vec3 beamAtImpact = startCenter.add(move.scale(t));
            Vec3 hitPos = new Vec3(
                    Mth.clamp(beamAtImpact.x, box.minX, box.maxX),
                    Mth.clamp(beamAtImpact.y, box.minY, box.maxY),
                    Mth.clamp(beamAtImpact.z, box.minZ, box.maxZ));
            double halfForward = (box.maxX - box.minX) * 0.5D * Math.abs(f.x)
                    + (box.maxY - box.minY) * 0.5D * Math.abs(f.y)
                    + (box.maxZ - box.minZ) * 0.5D * Math.abs(f.z);
            double order = entityCenter.subtract(startCenter).dot(f) - halfForward;
            ordered.add(new OrderedHit(new EntityHitResult(entity, hitPos), order));
        }
        if (ordered.isEmpty()) return List.of();
        ordered.sort(Comparator.comparingDouble(OrderedHit::order));
        List<EntityHitResult> results = new ArrayList<>(ordered.size());
        for (OrderedHit entry : ordered) results.add(entry.hit());
        return results;
    }

    private void syncRotationToMovement() {
        Vec3 movement = getDeltaMovement();
        if (movement.lengthSqr() < 1.0E-12D) return;
        double horizontal = movement.horizontalDistance();
        if (horizontal > 1.0E-4D) {
            float targetYaw = (float) (Mth.atan2(movement.x, movement.z) * Mth.RAD_TO_DEG);
            setYRot(targetYaw);
            yRotO = targetYaw;
        }
        float targetPitch = (float) (Mth.atan2(movement.y, horizontal) * Mth.RAD_TO_DEG);
        setXRot(targetPitch);
        xRotO = targetPitch;
    }

    /** Keep the original stack identity so swapping swords mid-flight cannot transfer a kill. */
    public boolean wasFiredFrom(ItemStack sword) {
        return !reflected && firingSword == sword;
    }

    private void spawnTrailParticles(Vec3 velocity) {
        SwordBeamGeometry.Basis basis = SwordBeamGeometry.basis(velocity, getYRot());
        Vec3 center = center();
        double scale = beamScale();
        boolean fierce = isFierceDeity();
        for (int i = 0; i < 2; i++) {
            double side = (random.nextDouble() - 0.5D) * (HITBOX_WIDTH * scale * 0.85D);
            double back = -0.15D - random.nextDouble() * 0.25D;
            double lift = (random.nextDouble() - 0.5D) * (HITBOX_HEIGHT * scale * 0.4D);
            Vec3 pos = center.add(basis.right().scale(side))
                    .add(basis.forward().scale(back))
                    .add(basis.up().scale(lift));
            var particle = fierce
                    ? (i == 0 ? ParticleTypes.WITCH : ParticleTypes.ENCHANTED_HIT)
                    : (i == 0 ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.CRIT);
            level().addParticle(particle,
                    pos.x, pos.y, pos.z,
                    -velocity.x * 0.08D, -velocity.y * 0.08D, -velocity.z * 0.08D);
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!reflected && ownedBy(entity)) return false;
        return !hitEntities.contains(entity.getId()) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide || !hitEntities.add(hit.getEntity().getId())) return;
        if (hit.getEntity() instanceof DarknutCreature darknut && darknut.reflectBodyProjectile(this, hit.getLocation())) return;
        Entity owner = getOwner();
        if (owner instanceof ServerPlayer player) {
            float dealt = damage;
            boolean struck = hit.getEntity().hurt(player.damageSources().thrown(this, player), dealt);
            if (struck) {
                level().playSound(null, hit.getEntity().blockPosition(), ZSSRegistries.SWORD_CUT.get(),
                        SoundSource.PLAYERS, 0.45F, 1.0F + random.nextFloat() * 0.2F);
                if (hit.getEntity() instanceof LivingEntity living) {
                    ZSSCapabilities.get(player).ifPresent(data ->
                            BasicSwordSkill.recordComboHit(player, data, living, dealt));
                }
            }
            if (focusAttempt != null) focusAttempt.hit(struck);
            if (decayOnPierce) damage *= 0.8F;
        }
        if (!piercing) discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide) discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (focusAttempt != null) {
            focusAttempt.close();
            focusAttempt = null;
        }
        super.remove(reason);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        damage = Math.max(0.0F, tag.getFloat("damage"));
        maximumRange = Math.max(1.0F, tag.getFloat("maximum_range"));
        traveled = Math.max(0.0F, tag.getFloat("traveled"));
        piercing = tag.getBoolean("piercing");
        decayOnPierce = !tag.contains("decay_on_pierce") || tag.getBoolean("decay_on_pierce");
        reflected = tag.getBoolean("reflected");
        entityData.set(SCALE, tag.contains("scale") ? Math.max(0.1F, tag.getFloat("scale")) : 1.0F);
        entityData.set(FIERCE_DEITY, tag.getBoolean("fierce_deity"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("damage", damage);
        tag.putFloat("maximum_range", maximumRange);
        tag.putFloat("traveled", traveled);
        tag.putBoolean("piercing", piercing);
        tag.putBoolean("decay_on_pierce", decayOnPierce);
        tag.putBoolean("reflected", reflected);
        tag.putFloat("scale", beamScale());
        tag.putBoolean("fierce_deity", isFierceDeity());
    }
}
