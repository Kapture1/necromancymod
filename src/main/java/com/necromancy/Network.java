package com.necromancy;

import com.necromancy.menu.AltarMenu;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final String VERSION = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Necromancy.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** Cliente pede para reanimar com o nome digitado. */
    public record Reanimate(int containerId, String name) {
        void encode(FriendlyByteBuf buffer) {
            buffer.writeVarInt(containerId);
            buffer.writeUtf(name, 64);
        }

        static Reanimate decode(FriendlyByteBuf buffer) {
            return new Reanimate(buffer.readVarInt(), buffer.readUtf(64));
        }

        void handle(Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null && player.containerMenu instanceof AltarMenu menu && menu.containerId == containerId) {
                    menu.reanimate(player, name);
                }
            });
            context.setPacketHandled(true);
        }
    }

    static void register() {
        CHANNEL.registerMessage(0, Reanimate.class, Reanimate::encode, Reanimate::decode, Reanimate::handle);
    }

    private Network() {}
}
