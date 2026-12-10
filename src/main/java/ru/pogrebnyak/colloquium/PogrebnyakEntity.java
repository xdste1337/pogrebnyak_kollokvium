package ru.pogrebnyak.colloquium;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

public class PogrebnyakEntity extends PathAwareEntity {
    public PogrebnyakEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected void initGoals() {
        // No AI goals: encounter code controls when and where the teacher appears.
    }

    @Override
    public void tick() {
        super.tick();
        // Invulnerable instances are the exam boss; regular teachers have no aura.
        if (!isInvulnerable() || !(getWorld() instanceof ServerWorld serverWorld)) return;

        double yaw = Math.toRadians(getYaw());
        double sideX = Math.cos(yaw);
        double sideZ = Math.sin(yaw);
        double backX = Math.sin(yaw);
        double backZ = -Math.cos(yaw);

        // Approximate a vertical rune halo with portal and witch particles behind the boss's head.
        if (age % 8 == 0) {
            double cx = getX() + backX * 0.28;
            double cy = getY() + 2.45;
            double cz = getZ() + backZ * 0.28;
            for (int i = 0; i < 24; i++) {
                double angle = Math.PI * 2.0 * i / 24.0;
                double radius = 0.82 + (i % 6 == 0 ? 0.12 : 0.0);
                double px = cx + sideX * Math.cos(angle) * radius;
                double py = cy + Math.sin(angle) * radius;
                double pz = cz + sideZ * Math.cos(angle) * radius;
                serverWorld.spawnParticles(i % 3 == 0 ? ParticleTypes.WITCH : ParticleTypes.PORTAL,
                        px, py, pz, 1, 0.015, 0.015, 0.015, 0.005);
            }
        }

        // Bright eye sparks add the glowing violet effect from the reference.
        if (age % 4 == 0) {
            double forwardX = -Math.sin(yaw);
            double forwardZ = Math.cos(yaw);
            for (int side : new int[]{-1, 1}) {
                double ex = getX() + forwardX * 0.34 + sideX * side * 0.13;
                double ez = getZ() + forwardZ * 0.34 + sideZ * side * 0.13;
                serverWorld.spawnParticles(ParticleTypes.END_ROD, ex, getY() + 2.48, ez,
                        1, 0.015, 0.015, 0.015, 0.0);
            }
        }
    }
}
