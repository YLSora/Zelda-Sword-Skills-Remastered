package zeldaswordskills_remastered.item;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks.CrystalSwitch;
import zeldaswordskills_remastered.block.entity.PuzzleControllerBlockEntity;
import zeldaswordskills_remastered.registry.ZSSRegistries;

/** The leaf sweeps a moving volume from the hand. It never fires a spell or deals impact damage. */
@Mod.EventBusSubscriber(modid = ZeldaSwordSkills_Remastered.MOD_ID)
public final class DekuLeafGust {
    private static final Map<ServerLevel, List<DekuLeafGust>> ACTIVE = new WeakHashMap<>();
    private final Set<Integer> pushed = new HashSet<>();
    private final Vec3 origin;
    private final Vec3 forward;
    private Vec3 position;
    private Vec3 velocity;
    private int age;

    private DekuLeafGust(ServerPlayer player) {
        origin = player.getEyePosition().add(0, -0.1, 0);
        forward = player.getLookAngle();
        position = origin;
        velocity = forward.scale(0.75);
        pushed.add(player.getId());
    }

    static void fan(ServerPlayer player) {
        var gust = new DekuLeafGust(player);
        if (gust.advance(player.serverLevel())) {
            ACTIVE.computeIfAbsent(player.serverLevel(), ignored -> new ArrayList<>()).add(gust);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        var gusts = ACTIVE.get(level);
        if (gusts == null) return;
        gusts.removeIf(gust -> !gust.advance(level));
        if (gusts.isEmpty()) ACTIVE.remove(level);
    }

    private boolean advance(ServerLevel level) {
        Vec3 end = position.add(velocity);
        if (!level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(end.x), SectionPos.blockToSectionCoord(end.z))) return false;
        var hit = trace(level, end);
        end = hit.getLocation();
        // Original 1 x 2 cyclone plus one block of reach on each side.
        var sweep = new AABB(position, end).inflate(1.5, 2, 1.5);
        for (var target : level.getEntitiesOfClass(Entity.class, sweep, e -> e.isAlive() && !e.isSpectator()
                && (e instanceof LivingEntity || e instanceof ItemEntity item && !PuzzleControllerBlockEntity.isWhipKey(item)))) {
            Vec3 center = target.getBoundingBox().getCenter();
            if (pushed.contains(target.getId()) || center.subtract(origin).dot(forward) <= 0
                    || trace(level, center).getType() != HitResult.Type.MISS) continue;
            if (target instanceof LivingEntity living) {
                pushed.add(target.getId());
                if (level.random.nextDouble() < living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) continue;
                living.setDeltaMovement(velocity.x * 1.8, velocity.y + 0.5, velocity.z * 1.8);
            } else {
                // Carry loose drops along without removing or recreating their item entities.
                target.setDeltaMovement(velocity);
            }
            target.hasImpulse = true;
            target.hurtMarked = true;
        }
        // Keep the first ring in front of the camera and the last one clear of the wall.
        Vec3 ring = position.lerp(end, 0.8);
        level.sendParticles(ZSSRegistries.DEKU_GUST.get(), ring.x, ring.y, ring.z, 0, velocity.x, velocity.y, velocity.z, 1);
        position = end;
        if (hit.getType() == HitResult.Type.BLOCK) {
            var state = level.getBlockState(hit.getBlockPos());
            if (state.getOptionalValue(CrystalSwitch.ANY_PROJECTILE).orElse(false)) {
                CrystalSwitch.toggle(level, hit.getBlockPos(), state);
                return false;
            }
            if (hit.getDirection() != Direction.UP || velocity.horizontalDistanceSqr() < 1.0E-6) return false;
            position = position.add(0, 0.001, 0);
            velocity = velocity.multiply(1, 0, 1);
        }
        velocity = velocity.scale(0.99).add(0, 0.01, 0);
        return ++age < 40;
    }

    private BlockHitResult trace(ServerLevel level, Vec3 end) {
        return level.clip(new ClipContext(position, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
    }
}
