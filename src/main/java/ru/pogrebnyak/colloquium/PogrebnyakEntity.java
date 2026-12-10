package ru.pogrebnyak.colloquium;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

public class PogrebnyakEntity extends PathAwareEntity {
    private static final int TEACHER_LIFETIME_TICKS = 60 * 20;
    private static final int BOSS_LIFETIME_TICKS = 5 * 60 * 20;
    // Invulnerability is server-side; this tracked flag tells every client to render the boss form.
    private static final TrackedData<Boolean> BOSS_FIGHT =
            DataTracker.registerData(PogrebnyakEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    public PogrebnyakEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(BOSS_FIGHT, false);
    }

    public boolean isBossFight() {
        return getDataTracker().get(BOSS_FIGHT);
    }

    public void setBossFight(boolean bossFight) {
        getDataTracker().set(BOSS_FIGHT, bossFight);
    }

    @Override
    protected void initGoals() {
        // No AI goals: encounter code controls when and where the teacher appears.
    }

    @Override
    public void tick() {
        super.tick();
        // A hard lifetime is a safety net for entities left behind by a server restart or bug.
        if (getWorld() instanceof ServerWorld serverWorld) {
            int lifetime = isBossFight() ? BOSS_LIFETIME_TICKS : TEACHER_LIFETIME_TICKS;
            if (age >= lifetime) {
                discard();
                return;
            }
        }
        // Only the boss receives an aura; this is server-side but the flag is synced to clients too.
        if (!isBossFight() || !(getWorld() instanceof ServerWorld serverWorld)) return;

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
