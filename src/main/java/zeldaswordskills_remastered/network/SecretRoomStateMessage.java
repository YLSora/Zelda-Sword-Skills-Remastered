package zeldaswordskills_remastered.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import zeldaswordskills_remastered.client.ZSSClientData;

import java.util.function.Supplier;

public record SecretRoomStateMessage(boolean inside) {
    public static void encode(SecretRoomStateMessage message, FriendlyByteBuf buffer) {
        buffer.writeBoolean(message.inside);
    }

    public static SecretRoomStateMessage decode(FriendlyByteBuf buffer) {
        return new SecretRoomStateMessage(buffer.readBoolean());
    }

    public static void handle(SecretRoomStateMessage message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ZSSClientData.setSecretRoom(message.inside)));
        context.setPacketHandled(true);
    }
}
