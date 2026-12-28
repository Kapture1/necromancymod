package com.necromancy;

import com.necromancy.client.GrimoireScreen;
import com.necromancy.item.StaffItem;
import com.necromancy.menu.AltarMenu;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final String VERSION = "5";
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

    /** Cajado: cliente pede que os lacaios ataquem a entidade mirada. */
    public record Order(int targetId) {
        void encode(FriendlyByteBuf buffer) {
            buffer.writeVarInt(targetId);
        }

        static Order decode(FriendlyByteBuf buffer) {
            return new Order(buffer.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) StaffItem.order(player, player.serverLevel().getEntity(targetId));
            });
            context.setPacketHandled(true);
        }
    }

    /** Servidor manda o que o jogador ja descobriu e o cliente abre o livro. */
    public record OpenGrimoire(List<String> known) {
        void encode(FriendlyByteBuf buffer) {
            buffer.writeCollection(known, FriendlyByteBuf::writeUtf);
        }

        static OpenGrimoire decode(FriendlyByteBuf buffer) {
            return new OpenGrimoire(buffer.readList(FriendlyByteBuf::readUtf));
        }

        void handle(Supplier<NetworkEvent.Context> supplier) {
            supplier.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GrimoireScreen.open(known)));
            supplier.get().setPacketHandled(true);
        }
    }

    public static void openGrimoire(ServerPlayer player, List<String> known) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenGrimoire(known));
    }

    static void register() {
        CHANNEL.registerMessage(0, Reanimate.class, Reanimate::encode, Reanimate::decode, Reanimate::handle);
        CHANNEL.registerMessage(1, Order.class, Order::encode, Order::decode, Order::handle);
        CHANNEL.registerMessage(2, OpenGrimoire.class, OpenGrimoire::encode, OpenGrimoire::decode, OpenGrimoire::handle);
    }

    private Network() {}
}
