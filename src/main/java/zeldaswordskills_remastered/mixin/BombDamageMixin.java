package zeldaswordskills_remastered.mixin;

import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import zeldaswordskills_remastered.entity.projectile.ZSSBombExplosion;

@Mixin(Explosion.class)
public abstract class BombDamageMixin {
    @Shadow @Final private ExplosionDamageCalculator damageCalculator;

    // Change the hit before shields, invulnerability frames, difficulty and armor. Leave blast physics intact.
    @ModifyArg(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), index = 1)
    private float zss$scaleBombDamage(float damage) {
        return damageCalculator instanceof ZSSBombExplosion.BombCalculator bomb ? bomb.scaleDamage(damage) : damage;
    }

    // Use the ordinary creeper's loot radius without changing blast reach or mobGriefing checks.
    @ModifyArg(method = "finalizeExplosion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getDrops(Lnet/minecraft/world/level/storage/loot/LootParams$Builder;)Ljava/util/List;"), index = 0)
    private LootParams.Builder zss$bombDrops(LootParams.Builder loot) {
        if (!(damageCalculator instanceof ZSSBombExplosion.BombCalculator)) return loot;
        boolean decay = loot.getLevel().getGameRules().getBoolean(GameRules.RULE_MOB_EXPLOSION_DROP_DECAY);
        return loot.withOptionalParameter(LootContextParams.EXPLOSION_RADIUS, decay ? 3.0F : null);
    }
}
