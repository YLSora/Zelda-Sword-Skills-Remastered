package zeldaswordskills_remastered.entity.projectile;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import zeldaswordskills_remastered.block.entity.StageNineBlockEntities;
import zeldaswordskills_remastered.registry.ZSSRegistries;

public final class ThrownJar extends ThrowableItemProjectile {
    public ThrownJar(EntityType<? extends ThrownJar> type, Level level) {
        super(type, level);
    }

    public ThrownJar(Level level, LivingEntity owner, ItemStack jar) {
        super(ZSSRegistries.THROWN_JAR.get(), owner, level);
        setItem(jar);
    }

    @Override protected Item getDefaultItem() { return ZSSRegistries.CERAMIC_JAR_ITEM.get(); }
    @Override protected float getGravity() { return 0.05F; }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level) || isRemoved()) return;
        Vec3 impact = hit.getLocation();
        if (hit instanceof EntityHitResult target) {
            target.getEntity().hurt(damageSources().thrown(this, getOwner()), 2F);
        } else if (hit instanceof BlockHitResult block) {
            // Keep the drop on the near side of the wall or ceiling.
            impact = impact.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.3D));
        }
        setPos(impact);
        var state = ZSSRegistries.CERAMIC_JAR.get().defaultBlockState();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, 0.8F, 1F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY(), getZ(),
                20, 0.15D, 0.15D, 0.15D, 0.08D);
        CompoundTag tag = getItem().getTagElement("BlockEntityTag");
        if (tag != null) {
            // Use the same one-slot container for both saved items and unopened, seeded loot.
            var storage = new StageNineBlockEntities.Storage(blockPosition(), state);
            storage.load(tag);
            storage.setLevel(level);
            storage.prepareJarLoot(getOwner());
            spawnAtLocation(storage.takeJarContents());
        }
        discard();
    }
}
