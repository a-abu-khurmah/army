package de.flugzeugmod.network;

import de.flugzeugmod.FlugzeugMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Server -> Client: Fahndungsstufe (0–6), ob die Polizei einen gerade sieht, und Fortschritt beim Abhängen (0–1). */
public record WantedPayload(int level, boolean seen, float escape) implements CustomPayload {
    public static final CustomPayload.Id<WantedPayload> ID = new CustomPayload.Id<>(FlugzeugMod.id("wanted"));
    public static final PacketCodec<RegistryByteBuf, WantedPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, WantedPayload::level,
            PacketCodecs.BOOLEAN, WantedPayload::seen,
            PacketCodecs.FLOAT, WantedPayload::escape,
            WantedPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
