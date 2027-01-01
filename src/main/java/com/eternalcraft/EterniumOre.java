package com.eternalcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Sparkles on its exposed faces. */
final class EterniumOre extends Block {
    EterniumOre(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (Direction side : Direction.values()) {
            if (random.nextInt(3) != 0 || level.getBlockState(pos.relative(side)).isSolidRender()) continue;
            // a point just outside this face
            double x = side.getStepX() == 0 ? random.nextDouble() : 0.5 + 0.55 * side.getStepX();
            double y = side.getStepY() == 0 ? random.nextDouble() : 0.5 + 0.55 * side.getStepY();
            double z = side.getStepZ() == 0 ? random.nextDouble() : 0.5 + 0.55 * side.getStepZ();
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + x, pos.getY() + y, pos.getZ() + z, 0.0, 0.005, 0.0);
        }
    }
}
