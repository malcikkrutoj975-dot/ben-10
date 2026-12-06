package com.ben10;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.joml.Vector3f;

public class PedestalBlock extends Block {
    public PedestalBlock(Settings settings) {
        super(settings);
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random r) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.85, z = pos.getZ() + 0.5;
        for (int i = 0; i < 3; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            world.addParticle(new DustParticleEffect(new Vector3f(0.2f, 1f, 0.25f), 1.1f),
                    x + Math.cos(a) * 0.5, y + r.nextDouble() * 0.6, z + Math.sin(a) * 0.5, 0, 0, 0);
        }
        world.addParticle(ParticleTypes.END_ROD, x, y + 0.2, z, 0, 0.04, 0);
        if (r.nextInt(5) == 0) world.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y + 0.3, z, 0, 0, 0);
    }
}
