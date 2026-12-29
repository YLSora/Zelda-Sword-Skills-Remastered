package zeldaswordskills_remastered.item;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Shared by vanilla movement and skills that convert a distance to a horizontal impulse. */
public interface HoverBoots {
    float ICE_FRICTION = 0.98F;

    boolean zss$isHovering();

    static boolean hovering(Player player) {
        return ((HoverBoots) player).zss$isHovering() && wornBy(player);
    }

    static boolean wornBy(LivingEntity entity) {
        return entity instanceof Player && entity.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof EquipmentItem boots
                && boots.gear() == EquipmentItem.Gear.HOVER_BOOTS;
    }

    static float friction(LivingEntity entity) {
        if (wornBy(entity)) return ICE_FRICTION;
        var pos = entity.getOnPos();
        return entity.level().getBlockState(pos).getFriction(entity.level(), pos, entity);
    }
}
