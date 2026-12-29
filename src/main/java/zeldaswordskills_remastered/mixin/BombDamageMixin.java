package zeldaswordskills_remastered.mixin;

import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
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
}
