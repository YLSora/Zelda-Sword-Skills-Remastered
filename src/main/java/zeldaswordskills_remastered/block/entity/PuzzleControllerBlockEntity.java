package zeldaswordskills_remastered.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import zeldaswordskills_remastered.block.DungeonIronDoorBlock;
import zeldaswordskills_remastered.block.LockedChestBlock;
import zeldaswordskills_remastered.block.MechanismBlocks;
import zeldaswordskills_remastered.block.PuzzleMechanismBlocks;
import zeldaswordskills_remastered.registry.ZSSRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Event-driven, rotation-safe, explosion-proof Zelda puzzle controller stored in an unbreakable room keystone.
 *
 * <p>Replaces fragile vanilla redstone wiring with deterministic condition -&gt; action puzzle events:
 * exact multi-depth peg riddles, heavy rune sockets, crystal switches, whip levers, broken secret/quake walls,
 * Solar (Day/Night &amp; Sun's Song) crests, Hydro (Song of Storms &amp; flood/drain) basins, portcullis gates,
 * materializing Dungeon Key chests, and safe decoy traps.
 */
public final class PuzzleControllerBlockEntity extends BlockEntity {
    public static final int CHECK_INTERVAL_TICKS = 5;
    public static final String CHIME_ON_OPEN = "chime_on_open";
    private static final String WHIP_KEY_POS = "zeldaswordskills_remastered:whip_key_pos";
    private static final int NOTIFY_RADIUS = 24;

    public enum ConditionKind {
        PEG_EXACT,
        PEG_MIN,
        PEG_SHATTERED,
        PEG_CLEARED,
        WEIGHT_SOCKET,
        FORGE_SET,
        CONTROLLER_TRIGGERED,
        LEVER_ON,
        CRYSTAL,
        LINKED_CRYSTAL,
        GATE_OPEN,
        DOOR_UNLOCKED,
        CREST,
        TIME_BLOCK,
        BLOCK_AIR,
        WATER_PRESENT,
        NIGHT_OR_SOLAR
    }

    public enum ActionKind {
        SET_GATE_OPEN,
        EXTEND_PEG,
        CLEAR_VOLUME,
        FLOOD_WATER,
        DRAIN_WATER,
        SET_LAVA,
        QUENCH_WALL,
        SPAWN_KEY_CHEST,
        DROP_KEY,
        PLACE_BLOCK,
        REVEAL_INVISIBLE_CHEST,
        TRIGGER_TRAP,
        DISCHARGE_CREST,
        PERIODIC_TRAP
    }

    public record Condition(ConditionKind kind, int dx, int dy, int dz, int param, boolean flag) {
        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("k", kind.name());
            tag.putInt("x", dx);
            tag.putInt("y", dy);
            tag.putInt("z", dz);
            tag.putInt("p", param);
            tag.putBoolean("f", flag);
            return tag;
        }

        public static Condition load(CompoundTag tag) {
            ConditionKind kind;
            try {
                kind = ConditionKind.valueOf(tag.getString("k"));
            } catch (IllegalArgumentException e) {
                kind = ConditionKind.BLOCK_AIR;
            }
            return new Condition(kind, tag.getInt("x"), tag.getInt("y"), tag.getInt("z"),
                    tag.getInt("p"), tag.getBoolean("f"));
        }
    }

    public record Action(ActionKind kind, int x0, int y0, int z0, int x1, int y1, int z1,
                         boolean flag, String strParam, Direction facing) {
        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("k", kind.name());
            tag.putInt("x0", x0);
            tag.putInt("y0", y0);
            tag.putInt("z0", z0);
            tag.putInt("x1", x1);
            tag.putInt("y1", y1);
            tag.putInt("z1", z1);
            tag.putBoolean("f", flag);
            if (strParam != null && !strParam.isEmpty()) tag.putString("s", strParam);
            if (facing != null) tag.putString("d", facing.getName());
            return tag;
        }

        public static Action load(CompoundTag tag) {
            ActionKind kind;
            try {
                kind = ActionKind.valueOf(tag.getString("k"));
            } catch (IllegalArgumentException e) {
                kind = ActionKind.CLEAR_VOLUME;
            }
            Direction dir = tag.contains("d") ? Direction.byName(tag.getString("d")) : Direction.NORTH;
            if (dir == null) dir = Direction.NORTH;
            return new Action(kind, tag.getInt("x0"), tag.getInt("y0"), tag.getInt("z0"),
                    tag.getInt("x1"), tag.getInt("y1"), tag.getInt("z1"),
                    tag.getBoolean("f"), tag.getString("s"), dir);
        }
    }

    private final List<Condition> conditions = new ArrayList<>();
    private final List<Action> actions = new ArrayList<>();
    private boolean reversible;
    private boolean active;
    private boolean triggeredOnce;
    private boolean silent;
    // Only the armed state persists. Reloading a trap always gives a fresh warning.
    private int trapTicks;
    private SanctumTrap trapPattern;

    public PuzzleControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ZSSRegistries.PUZZLE_CONTROLLER_BLOCK_ENTITY.get(), pos, state);
    }

    public void configure(List<Condition> conds, List<Action> acts, boolean reversible, boolean silent) {
        configure(conds, acts, reversible, silent, false);
    }

    public void configure(List<Condition> conds, List<Action> acts, boolean reversible, boolean silent, boolean initiallyActive) {
        conditions.clear();
        conditions.addAll(conds);
        actions.clear();
        actions.addAll(acts);
        this.reversible = reversible;
        this.silent = silent;
        this.active = initiallyActive;
        this.triggeredOnce = false;
        trapTicks = 0;
        setChanged();
    }

    public boolean isActive() {
        return active;
    }

    public boolean hasTriggeredOnce() {
        return triggeredOnce;
    }

    public boolean canStartIntake(ServerPlayer player) {
        // The gold pump fills a shallow basin and opens its inner gate. Only
        // the water is confined to the basin; the song works in the whole room.
        if (actions.size() == 2 && actions.get(0).kind() == ActionKind.FLOOD_WATER
                && actions.get(1).kind() == ActionKind.SET_GATE_OPEN && actions.get(1).flag()) {
            return inPumpRoom(player.blockPosition(), actions.get(0), actions.get(1));
        }

        // The central shaft closes behind the player. Require them to be
        // inside the first flooded volume, with nobody standing in the gate.
        for (Action action : actions) {
            if (action.kind() == ActionKind.SET_GATE_OPEN && !action.flag()) {
                AABB gate = actionBounds(action);
                if (player.serverLevel().players().stream()
                        .anyMatch(p -> !p.isSpectator() && gate.intersects(p.getBoundingBox()))) return false;
            }
            if (action.kind() == ActionKind.FLOOD_WATER) {
                AABB well = actionBounds(action);
                AABB body = player.getBoundingBox();
                return well.contains(player.position()) && body.minX >= well.minX && body.maxX <= well.maxX
                        && body.minZ >= well.minZ && body.maxZ <= well.maxZ;
            }
        }
        return false;
    }

    private boolean inPumpRoom(BlockPos feet, Action basin, Action innerGate) {
        // The two saved offsets give the room axes even in mirrored and rotated saves.
        Direction intoRoom = directionToCenter(basin);
        Direction towardStairs = directionToCenter(innerGate);
        BlockPos near = worldPosition.above().relative(intoRoom).relative(towardStairs, -3);
        BlockPos far = worldPosition.above(7).relative(intoRoom, 4).relative(towardStairs, 6);
        return BoundingBox.fromCorners(near, far).isInside(feet);
    }

    private static Direction directionToCenter(Action a) {
        return Direction.getNearest(a.x0() + a.x1(), 0, a.z0() + a.z1());
    }

    private AABB actionBounds(Action action) {
        BlockPos start = worldPosition.offset(action.x0(), action.y0(), action.z0());
        BlockPos end = worldPosition.offset(action.x1(), action.y1(), action.z1());
        return new AABB(start, end).expandTowards(1, 1, 1);
    }

    /** Driven pegs are outputs. Only the adjacent controller moves them. */
    public boolean drivesPeg(BlockPos pos) {
        for (Action action : actions) {
            if (action.kind() == ActionKind.EXTEND_PEG
                    && worldPosition.offset(action.x0(), action.y0(), action.z0()).equals(pos)) return true;
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PuzzleControllerBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (be.conditions.isEmpty()) return;
        if (!be.reversible && be.triggeredOnce) {
            if (be.actions.size() == 1 && be.actions.get(0).kind() == ActionKind.PERIODIC_TRAP) {
                Action trap = be.actions.get(0);
                if (be.trapTicks % SanctumTrap.PERIOD == 0) {
                    be.trapPattern = SanctumTrap.choose(serverLevel, trap.strParam());
                }
                be.trapPattern.tick(serverLevel, pos, trap, be.trapTicks++);
            }
            return;
        }
        if ((serverLevel.getGameTime() + pos.asLong()) % CHECK_INTERVAL_TICKS != 0L) return;
        be.evaluate(serverLevel);
    }

    public static boolean isWhipKey(ItemEntity item) {
        return item.getItem().is(ZSSRegistries.getItem("dungeon_key")) && item.getPersistentData().contains(WHIP_KEY_POS);
    }

    /** A one-shot controller cannot issue a second key if a pull breaks off over the chasm. */
    public static void resetWhipKey(ItemEntity key) {
        BlockPos pos = BlockPos.of(key.getPersistentData().getLong(WHIP_KEY_POS));
        key.setPos(pos.getX() + 0.5D, pos.getY() + 0.4D, pos.getZ() + 0.5D);
        key.setDeltaMovement(Vec3.ZERO);
        key.setNeverPickUp();
    }

    /** Immediately evaluates a single controller (used by GameTests and direct trigger hooks). */
    public static void evaluateNow(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof PuzzleControllerBlockEntity controller) {
            controller.evaluate(level);
        }
    }

    /** Notifies all loaded controllers within range of a puzzle interaction for instant feedback. */
    public static void notifyNearby(ServerLevel level, BlockPos changedPos) {
        int minChunkX = (changedPos.getX() - NOTIFY_RADIUS) >> 4;
        int maxChunkX = (changedPos.getX() + NOTIFY_RADIUS) >> 4;
        int minChunkZ = (changedPos.getZ() - NOTIFY_RADIUS) >> 4;
        int maxChunkZ = (changedPos.getZ() + NOTIFY_RADIUS) >> 4;
        // Collect matching controllers first: evaluate() may spawn ChestBlockEntities in the same chunk!
        List<PuzzleControllerBlockEntity> targets = new ArrayList<>();
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                var chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof PuzzleControllerBlockEntity controller
                            && controller.getBlockPos().closerThan(changedPos, NOTIFY_RADIUS + 8)) {
                        targets.add(controller);
                    }
                }
            }
        }
        // Mirror an interaction before evaluating any gate. Writing the state directly
        // avoids a second toggle, regardless of the order controllers were loaded.
        BlockState source = level.getBlockState(changedPos);
        if (source.is(ZSSRegistries.CRYSTAL_SWITCH.get())) {
            for (PuzzleControllerBlockEntity controller : targets) {
                controller.syncLinkedCrystals(level, changedPos, source.getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE));
            }
        }
        for (PuzzleControllerBlockEntity controller : targets) {
            if (!controller.isRemoved()) {
                controller.evaluate(level);
            }
        }
    }

    private void syncLinkedCrystals(ServerLevel level, BlockPos changedPos, boolean on) {
        for (Condition input : conditions) {
            if (input.kind() != ConditionKind.LINKED_CRYSTAL
                    || !worldPosition.offset(input.dx(), input.dy(), input.dz()).equals(changedPos)) continue;
            for (Condition peer : conditions) {
                if (peer == input || peer.kind() != ConditionKind.LINKED_CRYSTAL) continue;
                BlockPos target = worldPosition.offset(peer.dx(), peer.dy(), peer.dz());
                BlockState state = level.getBlockState(target);
                if (state.is(ZSSRegistries.CRYSTAL_SWITCH.get())) {
                    level.setBlock(target, state.setValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE, on), Block.UPDATE_ALL);
                }
            }
            return;
        }
    }

    public void evaluate(ServerLevel level) {
        if (conditions.isEmpty()) return;
        if (!reversible && triggeredOnce) return;

        boolean met = true;
        for (Condition c : conditions) {
            BlockPos target = worldPosition.offset(c.dx(), c.dy(), c.dz());
            if (!level.isLoaded(target)) return; // Defer until all referenced chunks are loaded.
            if (!checkCondition(level, target, c)) {
                met = false;
                break;
            }
        }

        if (!reversible) {
            if (met) {
                active = true;
                triggeredOnce = true;
                executeActions(level, true);
                setChanged();
            }
        } else if (met != active) {
            if (ashWouldBuryPlayer(level, met)) return;
            active = met;
            executeActions(level, met);
            setChanged();
        }
    }

    // Defer the entire transfer until the receiving bank is clear. The normal
    // controller tick retries it, so the two sides can never both be empty.
    private boolean ashWouldBuryPlayer(ServerLevel level, boolean activating) {
        for (Action action : actions) {
            if (action.kind() != ActionKind.SET_GATE_OPEN || action.flag() == activating) continue;
            BlockPos start = worldPosition.offset(action.x0(), action.y0(), action.z0());
            if (!level.getBlockState(start).getOptionalValue(PuzzleMechanismBlocks.PuzzleGate.ASH).orElse(false)) continue;
            BlockPos end = worldPosition.offset(action.x1(), action.y1(), action.z1());
            AABB volume = new AABB(start, end).expandTowards(1, 1, 1);
            if (level.players().stream().anyMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(volume))) return true;
        }
        return false;
    }

    private boolean checkCondition(ServerLevel level, BlockPos pos, Condition c) {
        BlockState state = level.getBlockState(pos);
        return switch (c.kind()) {
            case PEG_EXACT -> state.getBlock() instanceof MechanismBlocks.Peg
                    && state.getValue(MechanismBlocks.Peg.HITS) == c.param();
            case PEG_MIN -> state.getBlock() instanceof MechanismBlocks.Peg
                    && state.getValue(MechanismBlocks.Peg.HITS) >= c.param();
            case PEG_SHATTERED -> !(state.getBlock() instanceof MechanismBlocks.Peg);
            case PEG_CLEARED -> state.isAir() || (state.getBlock() instanceof MechanismBlocks.Peg
                    && state.getValue(MechanismBlocks.Peg.HITS) == 3);
            case WEIGHT_SOCKET -> state.is(ZSSRegistries.WEIGHT_SOCKET.get())
                    && state.getValue(MechanismBlocks.WeightSocket.ACTIVE)
                    && (!c.flag() || level.getBlockState(pos.relative(state.getValue(MechanismBlocks.WeightSocket.FACING)))
                            .is(ZSSRegistries.HEAVY_BLOCK.get()));
            case FORGE_SET -> completeForgeSet(level, pos, c.param());
            case CONTROLLER_TRIGGERED -> level.getBlockEntity(pos) instanceof PuzzleControllerBlockEntity controller
                    && controller.hasTriggeredOnce();
            case LEVER_ON -> state.is(ZSSRegistries.LEVER_GIANT.get())
                    && state.getValue(MechanismBlocks.GiantLever.POWERED);
            case CRYSTAL, LINKED_CRYSTAL -> state.is(ZSSRegistries.CRYSTAL_SWITCH.get())
                    && state.getValue(PuzzleMechanismBlocks.CrystalSwitch.ACTIVE) == c.flag();
            case GATE_OPEN -> state.is(ZSSRegistries.PUZZLE_GATE.get())
                    && state.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN);
            case DOOR_UNLOCKED -> state.is(ZSSRegistries.DUNGEON_IRON_DOOR.get())
                    && state.getValue(DungeonIronDoorBlock.UNLOCKED);
            case CREST, NIGHT_OR_SOLAR -> state.is(ZSSRegistries.ANCIENT_CREST.get())
                    && PuzzleMechanismBlocks.AncientCrest.syncActive(level, pos, state) == c.flag();
            case TIME_BLOCK -> (state.is(ZSSRegistries.TIME_BLOCK.get()) || state.is(ZSSRegistries.ROYAL_BLOCK.get()))
                    && state.getValue(MechanismBlocks.TimeBlock.ETHEREAL) == c.flag();
            case BLOCK_AIR -> state.isAir();
            case WATER_PRESENT -> level.getFluidState(pos).is(FluidTags.WATER);
        };
    }

    // The three weights can be fitted in any order. Test both axes for rotated chambers.
    private static boolean completeForgeSet(ServerLevel level, BlockPos center, int spacing) {
        for (Direction axis : List.of(Direction.EAST, Direction.SOUTH)) {
            int seen = 0;
            for (int offset : new int[]{-spacing, 0, spacing}) {
                BlockState stone = level.getBlockState(center.relative(axis, offset));
                if (!stone.is(ZSSRegistries.HEAVY_BLOCK.get())) break;
                seen |= 1 << stone.getValue(MechanismBlocks.Heavy.FORGE_WEIGHT);
            }
            if (seen == 0b1110) return true;
        }
        return false;
    }

    private void executeActions(ServerLevel level, boolean nowActive) {
        BlockPos solvedAt = null;
        BlockPos closedAt = null;
        boolean announceSolution = !reversible;
        for (Action a : actions) {
            BlockPos p0 = worldPosition.offset(a.x0(), a.y0(), a.z0());
            BlockPos p1 = worldPosition.offset(a.x1(), a.y1(), a.z1());
            int minX = Math.min(p0.getX(), p1.getX());
            int minY = Math.min(p0.getY(), p1.getY());
            int minZ = Math.min(p0.getZ(), p1.getZ());
            int maxX = Math.max(p0.getX(), p1.getX());
            int maxY = Math.max(p0.getY(), p1.getY());
            int maxZ = Math.max(p0.getZ(), p1.getZ());

            switch (a.kind()) {
                case SET_GATE_OPEN -> {
                    boolean open = nowActive ? a.flag() : !a.flag();
                    for (BlockPos p : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
                        BlockState st = level.getBlockState(p);
                        if (st.is(ZSSRegistries.PUZZLE_GATE.get()) && st.getValue(PuzzleMechanismBlocks.PuzzleGate.OPEN) != open) {
                            level.setBlock(p, st.setValue(PuzzleMechanismBlocks.PuzzleGate.OPEN, open), Block.UPDATE_ALL);
                            if (open && solvedAt == null) {
                                if (CHIME_ON_OPEN.equals(a.strParam())) {
                                    announceSolution = true;
                                    solvedAt = new BlockPos((minX + maxX) >> 1, (minY + maxY) >> 1, (minZ + maxZ) >> 1);
                                } else {
                                    solvedAt = p0;
                                }
                            }
                            if (!open && closedAt == null) closedAt = p0;
                            boolean ash = st.getValue(PuzzleMechanismBlocks.PuzzleGate.ASH);
                            if (ash && p.equals(p0)) level.playSound(null, p, SoundEvents.SAND_BREAK,
                                    SoundSource.BLOCKS, 0.6F, open ? 0.7F : 1.1F);
                            level.sendParticles(ash ? (open ? ParticleTypes.WHITE_ASH : ParticleTypes.ASH) : ParticleTypes.ENCHANT,
                                    p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D,
                                    6, 0.3D, 0.3D, 0.3D, 0.05D);
                        }
                    }
                }
                case EXTEND_PEG -> {
                    BlockState peg = level.getBlockState(p0);
                    boolean extend = nowActive == a.flag();
                    int hits = extend ? 0 : 3;
                    if (!peg.is(ZSSRegistries.PEG_WOODEN.get()) || peg.getValue(MechanismBlocks.Peg.HITS) == hits) continue;
                    level.setBlock(p0, peg.setValue(MechanismBlocks.Peg.HITS, hits), Block.UPDATE_ALL);
                    level.updateNeighbourForOutputSignal(p0, peg.getBlock());
                    level.playSound(null, p0, extend ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE,
                            SoundSource.BLOCKS, 0.35F, 1.2F);
                    Vec3 tip = Vec3.atCenterOf(p0).relative(peg.getValue(MechanismBlocks.Peg.FACING), extend ? 0.32 : -0.25);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, peg),
                            tip.x, tip.y, tip.z, 4, 0.12, 0.12, 0.12, 0.02);
                }
                case CLEAR_VOLUME -> {
                    if (nowActive) {
                        for (BlockPos p : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
                            if (!level.getBlockState(p).isAir()) {
                                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                                level.sendParticles(ParticleTypes.POOF,
                                        p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D,
                                        4, 0.25D, 0.25D, 0.25D, 0.02D);
                            }
                        }
                    }
                }
                case FLOOD_WATER -> {
                    boolean flood = nowActive;
                    for (BlockPos p : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
                        BlockState st = level.getBlockState(p);
                        if (flood && st.isAir()) {
                            level.setBlock(p, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                        } else if (!flood && st.is(Blocks.WATER)) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                    level.playSound(null, p0,
                            flood ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL,
                            SoundSource.BLOCKS, 1.0F, 0.9F);
                    level.sendParticles(ParticleTypes.SPLASH,
                            (minX + maxX) * 0.5D + 0.5D, maxY + 0.6D, (minZ + maxZ) * 0.5D + 0.5D,
                            24, Math.max(0.5D, (maxX - minX) * 0.4D), 0.3D, Math.max(0.5D, (maxZ - minZ) * 0.4D), 0.06D);
                }
                case DRAIN_WATER -> {
                    boolean drain = nowActive;
                    for (BlockPos p : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
                        BlockState st = level.getBlockState(p);
                        if (drain && st.is(Blocks.WATER)) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        } else if (!drain && st.isAir()) {
                            level.setBlock(p, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                    level.playSound(null, p0,
                            drain ? SoundEvents.BUCKET_FILL : SoundEvents.BUCKET_EMPTY,
                            SoundSource.BLOCKS, 1.0F, 0.85F);
                }
                case DISCHARGE_CREST -> {
                    BlockState crest = level.getBlockState(p0);
                    if (!nowActive || !crest.is(ZSSRegistries.ANCIENT_CREST.get())
                            || !crest.getValue(PuzzleMechanismBlocks.AncientCrest.ACTIVE)) continue;
                    level.setBlock(p0, crest.setValue(PuzzleMechanismBlocks.AncientCrest.ACTIVE, false), Block.UPDATE_ALL);
                    level.players().stream().filter(player -> player.blockPosition().closerThan(p0, 18)
                                    && Math.abs(player.getBlockY() - p0.getY()) <= 5)
                            .forEach(player -> player.displayClientMessage(Component.translatable(a.strParam()), true));
                }
                case SET_LAVA -> {
                    boolean fill = nowActive == a.flag();
                    for (BlockPos cell : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
                        BlockState old = level.getBlockState(cell);
                        if (fill && old.isAir()) {
                            // Only the top is a source. Never overwrite a stone seated in its place.
                            BlockState lava = cell.getY() == maxY ? Blocks.LAVA.defaultBlockState()
                                    : Fluids.LAVA.getFlowing(8, true).createLegacyBlock();
                            level.setBlock(cell, lava, Block.UPDATE_ALL);
                        } else if (!fill && old.is(Blocks.LAVA)) {
                            level.setBlock(cell, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                    if (minY != maxY) {
                        level.playSound(null, p1, fill ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.LAVA_EXTINGUISH,
                                SoundSource.BLOCKS, 0.9F, 0.75F);
                        if (!fill) level.sendParticles(ParticleTypes.CLOUD, p1.getX() + 0.5, p1.getY() + 0.3,
                                p1.getZ() + 0.5, 18, 0.5, 0.5, 0.5, 0.02);
                    }
                }
                case QUENCH_WALL -> {
                    if (!nowActive) continue;
                    // Only the seam at striking height responds to the medallion. Before
                    // cooling there is no reactive stone for a through-wall shock to hit.
                    BlockState brick = ZSSRegistries.SECRET_STONE_NETHER_BRICKS.get().defaultBlockState()
                            .setValue(MechanismBlocks.SecretStone.UNBREAKABLE, true);
                    BlockState seam = ZSSRegistries.QUAKE_STONE.get().defaultBlockState()
                            .setValue(MechanismBlocks.QuakeStone.MEDALLION_ONLY, true)
                            .setValue(MechanismBlocks.QuakeStone.NETHER_BRICKS, true);
                    for (BlockPos cell : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
                        level.setBlock(cell, cell.getY() == (minY + maxY) / 2 ? seam : brick, Block.UPDATE_ALL);
                    }
                    level.players().stream().filter(player -> player.blockPosition().closerThan(worldPosition, 12))
                            .forEach(player -> player.displayClientMessage(Component.translatable(
                                    "message.zeldaswordskills_remastered.chamber.hint.magma_cooled"), true));
                }
                case SPAWN_KEY_CHEST -> {
                    if (nowActive) {
                        Direction facing = a.facing() != null && a.facing().getAxis().isHorizontal()
                                ? a.facing() : Direction.NORTH;
                        BlockState chestState = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
                        level.setBlock(p0, chestState, Block.UPDATE_ALL);
                        if (level.getBlockEntity(p0) instanceof ChestBlockEntity chest) {
                            chest.setItem(13, new ItemStack(ZSSRegistries.getItem("dungeon_key"), 1));
                            chest.setChanged();
                            if (solvedAt == null) solvedAt = p0;
                        }
                        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                                p0.getX() + 0.5D, p0.getY() + 0.9D, p0.getZ() + 0.5D,
                                20, 0.35D, 0.35D, 0.35D, 0.08D);
                    }
                }
                case DROP_KEY -> {
                    if (nowActive) {
                        ItemEntity key = new ItemEntity(level,
                                p0.getX() + 0.5D, p0.getY() + 0.4D, p0.getZ() + 0.5D,
                                new ItemStack(ZSSRegistries.getItem("dungeon_key"), 1));
                        // Only the displayed entity is special. A collected key remains an ordinary Dungeon Key.
                        key.getPersistentData().putLong(WHIP_KEY_POS, p0.asLong());
                        key.setUnlimitedLifetime();
                        key.setInvulnerable(true);
                        key.setNoGravity(true);
                        resetWhipKey(key);
                        if (level.addFreshEntity(key) && solvedAt == null) solvedAt = p0;
                        level.sendParticles(ParticleTypes.END_ROD,
                                p0.getX() + 0.5D, p0.getY() + 0.6D, p0.getZ() + 0.5D,
                                16, 0.25D, 0.25D, 0.25D, 0.04D);
                    }
                }
                case PLACE_BLOCK -> {
                    if (nowActive) {
                        Block block = a.strParam() != null && !a.strParam().isEmpty()
                                ? ForgeRegistries.BLOCKS.getValue(ResourceLocation.tryParse(a.strParam()))
                                : ZSSRegistries.HOOK_TARGET_ALL.get();
                        if (block == null || block == Blocks.AIR) block = ZSSRegistries.HOOK_TARGET_ALL.get();
                        BlockState placed = block.defaultBlockState();
                        Direction dir = a.facing() != null ? a.facing() : Direction.NORTH;
                        if (placed.hasProperty(DirectionalBlock.FACING)) {
                            placed = placed.setValue(DirectionalBlock.FACING, dir);
                        } else if (placed.hasProperty(HorizontalDirectionalBlock.FACING) && dir.getAxis().isHorizontal()) {
                            placed = placed.setValue(HorizontalDirectionalBlock.FACING, dir);
                        } else if (placed.hasProperty(RotatedPillarBlock.AXIS)) {
                            placed = placed.setValue(RotatedPillarBlock.AXIS, dir.getAxis());
                        }
                        level.setBlock(p0, placed, Block.UPDATE_ALL);
                        level.sendParticles(ParticleTypes.ENCHANT,
                                p0.getX() + 0.5D, p0.getY() + 0.5D, p0.getZ() + 0.5D,
                                14, 0.3D, 0.3D, 0.3D, 0.05D);
                    } else if (reversible) {
                        level.setBlock(p0, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
                case REVEAL_INVISIBLE_CHEST -> {
                    if (nowActive) {
                        BlockState st = level.getBlockState(p0);
                        if (st.is(ZSSRegistries.CHEST_INVISIBLE.get())) {
                            level.setBlock(p0, st.setValue(LockedChestBlock.VISIBLE, true)
                                    .setValue(LockedChestBlock.UNLOCKED, true), Block.UPDATE_ALL);
                            level.sendParticles(ParticleTypes.END_ROD,
                                    p0.getX() + 0.5D, p0.getY() + 0.8D, p0.getZ() + 0.5D,
                                    16, 0.3D, 0.3D, 0.3D, 0.05D);
                            if (!st.getValue(LockedChestBlock.VISIBLE) && solvedAt == null) solvedAt = p0;
                        }
                    }
                }
                case TRIGGER_TRAP -> {
                    if (nowActive) {
                        fireTrap(level, p0, a.facing(), a.strParam());
                    }
                }
            }
        }
        // Announce the complete transition once, even for a gate spanning many blocks.
        if (!silent && announceSolution && nowActive && solvedAt != null) {
            level.playSound(null, solvedAt, ZSSRegistries.SECRET_MEDLEY.get(), SoundSource.BLOCKS, 0.85F, 1.0F);
        } else if (!silent && closedAt != null) {
            level.playSound(null, closedAt, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.85F, 1.0F);
        }
    }

    private static void fireTrap(ServerLevel level, BlockPos origin, Direction facing, String trapKind) {
        Direction dir = facing != null ? facing : Direction.SOUTH;
        if ("LAVA_SPILL".equals(trapKind)) {
            level.setBlock(origin, Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, origin, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 0.85F);
            return;
        }
        if ("CHU_AMBUSH".equals(trapKind)) {
            for (int i = 0; i < 2; i++) {
                var chu = ZSSRegistries.CHU.get().create(level);
                if (chu != null) {
                    chu.moveTo(origin.getX() + 0.5D + (i == 0 ? -0.4D : 0.4D), origin.getY() + 0.1D, origin.getZ() + 0.5D, 0.0F, 0.0F);
                    level.addFreshEntity(chu);
                }
            }
            level.playSound(null, origin, SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.0F, 0.8F);
            return;
        }
        // Default: ARROW_VOLLEY — explosion-proof arrow burst fired cleanly in trap facing direction!
        for (int i = 0; i < 5; i++) {
            Arrow arrow = EntityType.ARROW.create(level);
            if (arrow == null) continue;
            double spread = (i - 2) * 0.08D;
            arrow.setPos(origin.getX() + 0.5D + dir.getStepX() * 0.6D,
                    origin.getY() + 0.65D,
                    origin.getZ() + 0.5D + dir.getStepZ() * 0.6D);
            arrow.shoot(dir.getStepX() + (dir.getStepZ() != 0 ? spread : 0.0D),
                    0.04D,
                    dir.getStepZ() + (dir.getStepX() != 0 ? spread : 0.0D),
                    1.35F, 2.0F);
            arrow.pickup = Arrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(arrow);
        }
        level.playSound(null, origin, SoundEvents.DISPENSER_LAUNCH, SoundSource.BLOCKS, 1.0F, 0.9F);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Reversible", reversible);
        tag.putBoolean("Active", active);
        tag.putBoolean("TriggeredOnce", triggeredOnce);
        tag.putBoolean("Silent", silent);
        ListTag condList = new ListTag();
        for (Condition c : conditions) condList.add(c.save());
        tag.put("Conditions", condList);
        ListTag actList = new ListTag();
        for (Action a : actions) actList.add(a.save());
        tag.put("Actions", actList);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        reversible = tag.getBoolean("Reversible");
        active = tag.getBoolean("Active");
        triggeredOnce = tag.getBoolean("TriggeredOnce");
        trapTicks = 0;
        silent = tag.getBoolean("Silent");
        conditions.clear();
        ListTag condList = tag.getList("Conditions", Tag.TAG_COMPOUND);
        for (int i = 0; i < condList.size(); i++) {
            conditions.add(Condition.load(condList.getCompound(i)));
        }
        actions.clear();
        ListTag actList = tag.getList("Actions", Tag.TAG_COMPOUND);
        for (int i = 0; i < actList.size(); i++) {
            actions.add(Action.load(actList.getCompound(i)));
        }
    }
}
