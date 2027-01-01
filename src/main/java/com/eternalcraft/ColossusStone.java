package com.eternalcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraftforge.registries.ForgeRegistries;

/** Powered Ancient Stone: a redstone signal spends it and raises the Colossus above it. */
final class ColossusStone extends Block {
    ColossusStone(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block source,
                                   Orientation orientation, boolean movedByPiston) {
        if (!(world instanceof ServerLevel level) || !level.hasNeighborSignal(pos)) return;
        var spent = ForgeRegistries.BLOCKS.getValue(EternalCraft.BLOCKS.key("ancient_stone").identifier());
        var boss = ModMobs.TYPES.get(MobKind.COLOSSUS).get().spawn(level, pos.above(), EntitySpawnReason.TRIGGERED);
        // the stone only loses its charge if the Colossus really appeared
        if (boss == null) return;
        boss.setAnim(Anim.RISE);
        level.playSound(null, pos, ModMobs.sound("titan.smash", net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value()),
            net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 1.0F);
        level.setBlock(pos, spent.defaultBlockState(), Block.UPDATE_ALL);
    }
}
