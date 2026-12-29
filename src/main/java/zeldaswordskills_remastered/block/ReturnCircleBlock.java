package zeldaswordskills_remastered.block;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import zeldaswordskills_remastered.ZeldaSwordSkills_Remastered;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = ZeldaSwordSkills_Remastered.MOD_ID)
public final class ReturnCircleBlock extends CarpetBlock implements EntityBlock {
    private static final int DURATION = 60;
    private static final double RADIUS = 0.32;
    private static final Map<ServerPlayer, Countdown> COUNTDOWNS = new WeakHashMap<>();

    private record Countdown(Destination circle, int started) {}

    public ReturnCircleBlock() {
        super(Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1, 3600000)
                .noOcclusion().lightLevel(state -> 10).sound(SoundType.EMPTY).pushReaction(PushReaction.BLOCK));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Destination(pos, state);
    }

    // Each generated circle knows its own entrance, including the actual height of the surface stairwell.
    public static final class Destination extends BlockEntity {
        private BlockPos entrance;

        public Destination(BlockPos pos, BlockState state) {
            super(ZSSRegistries.RETURN_CIRCLE_BLOCK_ENTITY.get(), pos, state);
        }

        public void bind(BlockPos entrance) {
            this.entrance = entrance.immutable();
            setChanged();
        }

        public BlockPos entrance() {
            return entrance;
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            entrance = tag.contains("Entrance") ? BlockPos.of(tag.getLong("Entrance")) : null;
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            if (entrance != null) tag.putLong("Entrance", entrance.asLong());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        double dx = player.getX() - pos.getX() - 0.5;
        double dz = player.getZ() - pos.getZ() - 0.5;
        if (!player.onGround() || !player.isAlive() || player.isPassenger() || player.isSpectator()
                || dx * dx + dz * dz > RADIUS * RADIUS
                || !level.getBlockState(pos).is(ZSSRegistries.RETURN_CIRCLE.get())
                || !(level.getBlockEntity(pos) instanceof Destination circle) || circle.entrance == null) {
            if (COUNTDOWNS.remove(player) != null) player.displayClientMessage(Component.empty(), true);
            return;
        }
        Countdown countdown = COUNTDOWNS.get(player);
        if (countdown == null || countdown.circle() != circle) {
            countdown = new Countdown(circle, player.tickCount);
            COUNTDOWNS.put(player, countdown);
        }
        int remaining = DURATION - (player.tickCount - countdown.started());
        if (remaining > 0) {
            if (remaining % 20 == 0) {
                player.displayClientMessage(Component.translatable("message.zeldaswordskills_remastered.return_circle",
                        remaining / 20).withStyle(ChatFormatting.AQUA), true);
            }
            return;
        }
        COUNTDOWNS.remove(player);
        player.displayClientMessage(Component.empty(), true);
        // A player may have placed a block at the entrance since the room was generated.
        for (BlockPos landing : BlockPos.withinManhattan(circle.entrance, 1, 0, 1)) {
            Vec3 feet = Vec3.atBottomCenterOf(landing);
            if (!level.getBlockState(landing.below()).isFaceSturdy(level, landing.below(), Direction.UP)
                    || !level.noCollision(player, player.getBoundingBox().move(feet.subtract(player.position())))) continue;
            player.teleportTo(level, feet.x, feet.y, feet.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            return;
        }
    }
}
