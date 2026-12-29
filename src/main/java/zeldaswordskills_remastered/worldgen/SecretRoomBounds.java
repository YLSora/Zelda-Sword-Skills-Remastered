package zeldaswordskills_remastered.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;

public final class SecretRoomBounds {
    private SecretRoomBounds() {}

    public static boolean contains(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        BlockPos pos = player.blockPosition();
        RoyalCastleSite castle = RoyalCastleWorldData.get(level);
        if (castle != null && RoyalCrestCrypt.contains(castle, pos)) return true;

        for (var start : level.structureManager().startsForStructure(new ChunkPos(pos),
                structure -> structure instanceof PuzzleChamberStructure)) {
            for (var piece : start.getPieces()) {
                if (piece instanceof PuzzleChamberPiece chamber && chamber.containsInterior(pos)) return true;
            }
        }
        return false;
    }
}
