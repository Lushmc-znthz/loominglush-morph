package com.loominglush;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.UUID;

/** mobId = "" means "back to normal player". */
public record DisguisePayload(UUID player, String mobId) implements CustomPayload {
    public static final CustomPayload.Id<DisguisePayload> ID =
            new CustomPayload.Id<>(Identifier.of(LoomingLushMod.MOD_ID, "disguise"));

    public static final PacketCodec<RegistryByteBuf, DisguisePayload> CODEC = PacketCodec.tuple(
            Uuids.PACKET_CODEC, DisguisePayload::player,
            PacketCodecs.STRING, DisguisePayload::mobId,
            DisguisePayload::new);

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
