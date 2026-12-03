package com.astralclasses.logic;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class SpellVfxHelper {

    public static DustParticleOptions dust(int hexColor, float scale) {
        float r = ((hexColor >> 16) & 0xFF) / 255.0f;
        float g = ((hexColor >> 8) & 0xFF) / 255.0f;
        float b = (hexColor & 0xFF) / 255.0f;
        return new DustParticleOptions(new Vector3f(r, g, b), scale);
    }

    public static void ring(ServerLevel level, Vec3 center, double radius, int points, ParticleOptions particle) {
        for (int i = 0; i < points; i++) {
            double angle = (2.0 * Math.PI * i) / points;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(particle, x, center.y, z, 1, 0, 0, 0, 0);
        }
    }

    public static void expandingRings(ServerLevel level, Vec3 center, double maxRadius, int layers,
                                      ParticleOptions primary, ParticleOptions accent) {
        for (int l = 1; l <= layers; l++) {
            double r = (maxRadius * l) / layers;
            int pts = Math.max(16, (int) (r * 10));
            ring(level, center.add(0, 0.15 * l, 0), r, pts, (l % 2 == 0) ? accent : primary);
        }
    }

    /**
     * Рисует на земле светящуюся магическую мандалу с 6-конечной звездой и руническими кольцами.
     */
    public static void arcaneMandala(ServerLevel level, Vec3 center, double radius, int hexPrimary, int hexAccent) {
        DustParticleOptions p1 = dust(hexPrimary, 1.5f);
        DustParticleOptions p2 = dust(hexAccent, 1.2f);
        Vec3 base = center.add(0, 0.15, 0);

        ring(level, base, radius, 48, p1);
        ring(level, base.add(0, 0.05, 0), radius * 0.65, 32, p2);
        ring(level, base.add(0, 0.10, 0), radius * 0.92, 24, ParticleTypes.END_ROD);

        // Два наложенных треугольника (гексаграмма)
        for (int tri = 0; tri < 2; tri++) {
            double offset = tri * (Math.PI / 3.0);
            Vec3[] verts = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                double a = offset + i * (2.0 * Math.PI / 3.0);
                verts[i] = base.add(Math.cos(a) * radius, 0.08, Math.sin(a) * radius);
                level.sendParticles(ParticleTypes.FIREWORK, verts[i].x, verts[i].y + 0.3, verts[i].z, 2, 0.05, 0.15, 0.05, 0.03);
            }
            for (int i = 0; i < 3; i++) {
                line(level, verts[i], verts[(i + 1) % 3], 14, p2);
            }
        }
    }

    /**
     * Двойная восходящая спираль-вихрь вокруг персонажа или цели.
     */
    public static void risingHelix(ServerLevel level, Vec3 base, double radius, double height, int steps,
                                   ParticleOptions p1, ParticleOptions p2) {
        for (int i = 0; i < steps; i++) {
            double t = (double) i / steps;
            double angle = t * Math.PI * 4.0;
            double y = base.y + t * height;
            double r = radius * (1.0 - t * 0.25);

            level.sendParticles(p1, base.x + Math.cos(angle) * r, y, base.z + Math.sin(angle) * r, 1, 0, 0, 0, 0);
            level.sendParticles(p2, base.x + Math.cos(angle + Math.PI) * r, y, base.z + Math.sin(angle + Math.PI) * r, 1, 0, 0, 0, 0);
        }
    }

    /**
     * Мощный вертикальный луч с неба (для Падающей звезды, Звёздного дождя, Рунного столба).
     */
    public static void celestialBeam(ServerLevel level, Vec3 impact, double height, int hexColor, ParticleOptions core) {
        DustParticleOptions aura = dust(hexColor, 1.8f);
        int steps = (int) (height * 2.5);
        for (int i = 0; i <= steps; i++) {
            double y = impact.y + (height * i) / steps;
            level.sendParticles(core, impact.x, y, impact.z, 1, 0.06, 0.06, 0.06, 0.01);
            if (i % 2 == 0) {
                double a = i * 0.55;
                level.sendParticles(aura, impact.x + Math.cos(a) * 0.65, y, impact.z + Math.sin(a) * 0.65, 1, 0, 0, 0, 0);
            }
        }
        level.sendParticles(ParticleTypes.FLASH, impact.x, impact.y + 0.6, impact.z, 1, 0, 0, 0, 0);
        expandingRings(level, impact, 3.8, 3, aura, core);
    }

    /**
     * Полная 3D-сфера (купол барьера для Хранителя Барьера).
     */
    public static void sphereDome(ServerLevel level, Vec3 center, double radius, int points,
                                  ParticleOptions primary, ParticleOptions accent) {
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < points; i++) {
            double y = 1.0 - (i / (double) (points - 1)) * 2.0;
            double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
            double theta = goldenAngle * i;
            double px = center.x + Math.cos(theta) * r * radius;
            double py = center.y + y * radius;
            double pz = center.z + Math.sin(theta) * r * radius;
            level.sendParticles((i % 4 == 0) ? accent : primary, px, py, pz, 1, 0, 0, 0, 0);
        }
    }

    /**
     * Зигзагообразный луч энергии/молнии между двумя точками.
     */
    public static void energyBeam(ServerLevel level, Vec3 from, Vec3 to, int steps,
                                  ParticleOptions primary, ParticleOptions accent, double jitter) {
        Vec3 diff = to.subtract(from);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            Vec3 p = from.add(diff.scale(t));
            if (jitter > 0 && i > 0 && i < steps) {
                p = p.add(
                        (level.random.nextDouble() - 0.5) * jitter,
                        (level.random.nextDouble() - 0.5) * jitter,
                        (level.random.nextDouble() - 0.5) * jitter
                );
            }
            level.sendParticles((i % 3 == 0) ? accent : primary, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    public static void line(ServerLevel level, Vec3 a, Vec3 b, int steps, ParticleOptions particle) {
        Vec3 diff = b.subtract(a);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.add(diff.scale((double) i / steps));
            level.sendParticles(particle, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }
}
