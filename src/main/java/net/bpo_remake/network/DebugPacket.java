package net.bpo_remake.network;

import java.util.function.Supplier;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraftforge.network.NetworkEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;

public class DebugPacket {

    private final BlockPos pos;

    public DebugPacket(BlockPos pos) {
        this.pos = pos;
    }

    public DebugPacket(FriendlyByteBuf buffer) {
        this.pos = buffer.readBlockPos();
    }

    public void encoder(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
    }

    public static DebugPacket decoder(FriendlyByteBuf buffer) {
        return new DebugPacket(buffer);
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            ClientLevel w = (ClientLevel) minecraft.player.level();
            w.addParticle(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 0, 0.06, 0);
            w.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
        }
        context.get().setPacketHandled(true);
    }
}