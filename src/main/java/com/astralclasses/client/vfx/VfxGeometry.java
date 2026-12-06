package com.astralclasses.client.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Процедурный 3D-генератор геометрии для шейдерных эффектов (молнии, ледяные кристаллы,
 * вращающиеся рунические мандалы, небесные лучи, сферы-купола, рубящие дуги и осколки).
 */
public class VfxGeometry {

    public static float r(int hex) { return ((hex >> 16) & 0xFF) / 255.0f; }
    public static float g(int hex) { return ((hex >> 8) & 0xFF) / 255.0f; }
    public static float b(int hex) { return (hex & 0xFF) / 255.0f; }

    public static void quad(VertexConsumer vc, Matrix4f mat,
                            Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
                            float u0, float v0, float u1, float v1,
                            float r, float g, float b, float a) {
        float ca = Math.max(0.0f, Math.min(1.0f, a));
        if (ca <= 0.004f) return;
        float cr = Math.max(0.0f, Math.min(1.0f, r));
        float cg = Math.max(0.0f, Math.min(1.0f, g));
        float cb = Math.max(0.0f, Math.min(1.0f, b));
        vc.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(u0, v0).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(u1, v0).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(u1, v1).setColor(cr, cg, cb, ca);
        vc.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(u0, v1).setColor(cr, cg, cb, ca);
    }

    /**
     * Рисует объёмную 3D-ленту (две перпендикулярные плоскости) между точками a и b.
     */
    public static void crossedBeam(VertexConsumer vc, Matrix4f mat,
                                   Vec3 a, Vec3 b, double halfWidth,
                                   float vStart, float vEnd,
                                   float r, float g, float bl, float alpha) {
        Vec3 dir = b.subtract(a);
        double len = dir.length();
        if (len < 1e-4) return;
        dir = dir.scale(1.0 / len);

        Vec3 up = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side1 = dir.cross(up).normalize().scale(halfWidth);
        Vec3 side2 = dir.cross(side1).normalize().scale(halfWidth);

        quad(vc, mat, a.subtract(side1), a.add(side1), b.add(side1), b.subtract(side1),
                0f, vStart, 1f, vEnd, r, g, bl, alpha);
        quad(vc, mat, a.subtract(side2), a.add(side2), b.add(side2), b.subtract(side2),
                0f, vStart, 1f, vEnd, r, g, bl, alpha);
    }

    /**
     * Процедурная фрактальная молния с ветвлениями, белым ядром и цветной короной.
     */
    public static void drawProceduralLightning(VertexConsumer vc, Matrix4f mat,
                                               Vec3 start, Vec3 end,
                                               int primaryHex, int coreHex,
                                               float width, float alpha, long seed) {
        Random rand = new Random(seed);
        List<Vec3> mainPath = buildJaggedPath(start, end, 4, start.distanceTo(end) * 0.24, rand);

        // Внешняя цветная аура + яркое белое ядро
        drawRibbonChain(vc, mat, mainPath, width * 2.2, primaryHex, alpha * 0.72f);
        drawRibbonChain(vc, mat, mainPath, width * 0.75, coreHex, alpha);

        // Фрактальные боковые ветви (2-4 ответвления от середины молнии)
        int branches = 2 + rand.nextInt(3);
        for (int i = 0; i < branches; i++) {
            int idx = 2 + rand.nextInt(Math.max(1, mainPath.size() - 4));
            Vec3 branchStart = mainPath.get(idx);
            Vec3 mainDir = end.subtract(start).normalize();
            Vec3 branchOffset = mainDir.scale(1.2 + rand.nextDouble() * 2.4).add(
                    (rand.nextDouble() - 0.5) * 3.0,
                    (rand.nextDouble() - 0.5) * 2.2,
                    (rand.nextDouble() - 0.5) * 3.0
            );
            List<Vec3> branchPath = buildJaggedPath(branchStart, branchStart.add(branchOffset), 3, 0.55, rand);
            drawRibbonChain(vc, mat, branchPath, width * 1.15, primaryHex, alpha * 0.55f);
            drawRibbonChain(vc, mat, branchPath, width * 0.42, coreHex, alpha * 0.85f);
        }
    }

    private static List<Vec3> buildJaggedPath(Vec3 start, Vec3 end, int subdivisions, double initialJitter, Random rand) {
        List<Vec3> pts = new ArrayList<>();
        pts.add(start);
        pts.add(end);
        double jitter = initialJitter;
        for (int s = 0; s < subdivisions; s++) {
            List<Vec3> next = new ArrayList<>(pts.size() * 2);
            for (int i = 0; i < pts.size() - 1; i++) {
                Vec3 a = pts.get(i);
                Vec3 b = pts.get(i + 1);
                next.add(a);
                Vec3 mid = a.add(b).scale(0.5).add(
                        (rand.nextDouble() - 0.5) * jitter,
                        (rand.nextDouble() - 0.5) * jitter,
                        (rand.nextDouble() - 0.5) * jitter
                );
                next.add(mid);
            }
            next.add(pts.get(pts.size() - 1));
            pts = next;
            jitter *= 0.52;
        }
        return pts;
    }

    private static void drawRibbonChain(VertexConsumer vc, Matrix4f mat, List<Vec3> pts,
                                        double halfWidth, int hex, float alpha) {
        float cr = r(hex), cg = g(hex), cb = b(hex);
        for (int i = 0; i < pts.size() - 1; i++) {
            float v0 = i * 0.35f;
            float v1 = (i + 1) * 0.35f;
            crossedBeam(vc, mat, pts.get(i), pts.get(i + 1), halfWidth, v0, v1, cr, cg, cb, alpha);
        }
    }

    /**
     * Светящееся горизонтальное кольцо на земле (ударная волна или контур мандалы).
     */
    public static void drawFlatRing(VertexConsumer vc, Matrix4f mat, Vec3 center,
                                    double innerR, double outerR, int segments,
                                    double rotationRad, int hex, float alpha) {
        float cr = r(hex), cg = g(hex), cb = b(hex);
        for (int i = 0; i < segments; i++) {
            double a0 = rotationRad + (2.0 * Math.PI * i) / segments;
            double a1 = rotationRad + (2.0 * Math.PI * (i + 1)) / segments;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);

            Vec3 p0 = center.add(c0 * innerR, 0, s0 * innerR);
            Vec3 p1 = center.add(c0 * outerR, 0, s0 * outerR);
            Vec3 p2 = center.add(c1 * outerR, 0, s1 * outerR);
            Vec3 p3 = center.add(c1 * innerR, 0, s1 * innerR);

            float v0 = (float) i / segments * 4.0f;
            float v1 = (float) (i + 1) / segments * 4.0f;
            quad(vc, mat, p0, p1, p2, p3, 0f, v0, 1f, v1, cr, cg, cb, alpha);
        }
    }

    /**
     * Вертикальный светящийся цилиндр-стенка (для ударных волн и столбов энергии).
     */
    public static void drawVerticalCylinder(VertexConsumer vc, Matrix4f mat, Vec3 base,
                                            double bottomR, double topR, double height,
                                            int segments, double rotationRad, int hex, float alpha) {
        float cr = r(hex), cg = g(hex), cb = b(hex);
        for (int i = 0; i < segments; i++) {
            double a0 = rotationRad + (2.0 * Math.PI * i) / segments;
            double a1 = rotationRad + (2.0 * Math.PI * (i + 1)) / segments;
            double c0 = Math.cos(a0), s0 = Math.sin(a0);
            double c1 = Math.cos(a1), s1 = Math.sin(a1);

            Vec3 b0 = base.add(c0 * bottomR, 0, s0 * bottomR);
            Vec3 b1 = base.add(c1 * bottomR, 0, s1 * bottomR);
            Vec3 t1 = base.add(c1 * topR, height, s1 * topR);
            Vec3 t0 = base.add(c0 * topR, height, s0 * topR);

            quad(vc, mat, b0, t0, t1, b1, 0f, (float) i / segments * 3f, 1f, (float) (i + 1) / segments * 3f,
                    cr, cg, cb, alpha);
        }
    }

    /**
     * Вращающаяся 3D магическая мандала с двойным кольцом, гексаграммой и руническими лучами.
     */
    public static void drawArcaneMandala(VertexConsumer vc, Matrix4f mat, Vec3 center,
                                         double radius, double timeSec, int primaryHex, int secondaryHex, float alpha) {
        Vec3 c = center.add(0, 0.08, 0);
        // Внешнее и внутреннее кольца вращаются в разные стороны
        drawFlatRing(vc, mat, c, radius * 0.86, radius * 1.02, 40, timeSec * 1.1, primaryHex, alpha);
        drawFlatRing(vc, mat, c.add(0, 0.03, 0), radius * 0.56, radius * 0.68, 32, -timeSec * 1.6, secondaryHex, alpha * 0.9f);
        drawFlatRing(vc, mat, c.add(0, 0.05, 0), radius * 0.22, radius * 0.30, 24, timeSec * 2.2, primaryHex, alpha * 0.8f);

        // Шестиконечная звезда (2 встречных треугольника)
        float sr = r(secondaryHex), sg = g(secondaryHex), sb = b(secondaryHex);
        for (int tri = 0; tri < 2; tri++) {
            double rot = timeSec * (tri == 0 ? 0.9 : -0.9) + tri * (Math.PI / 3.0);
            Vec3[] verts = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                double a = rot + i * (2.0 * Math.PI / 3.0);
                verts[i] = c.add(Math.cos(a) * radius * 0.88, 0.06, Math.sin(a) * radius * 0.88);
            }
            for (int i = 0; i < 3; i++) {
                crossedBeam(vc, mat, verts[i], verts[(i + 1) % 3], radius * 0.045, 0f, 3.0f, sr, sg, sb, alpha * 0.95f);
            }
        }
    }

    /**
     * Полная 3D-сфера (для Зеркального купола, Лунного купола, взрыва Сверхновой).
     */
    public static void drawSphereDome(VertexConsumer vc, Matrix4f mat, Vec3 center,
                                      double radius, int latSteps, int lonSteps,
                                      int hex, float alpha) {
        float cr = r(hex), cg = g(hex), cb = b(hex);
        for (int lat = 0; lat < latSteps; lat++) {
            double theta0 = Math.PI * lat / latSteps;
            double theta1 = Math.PI * (lat + 1) / latSteps;
            double y0 = Math.cos(theta0) * radius;
            double y1 = Math.cos(theta1) * radius;
            double r0 = Math.sin(theta0) * radius;
            double r1 = Math.sin(theta1) * radius;

            float v0 = (float) lat / latSteps;
            float v1 = (float) (lat + 1) / latSteps;

            for (int lon = 0; lon < lonSteps; lon++) {
                double phi0 = 2.0 * Math.PI * lon / lonSteps;
                double phi1 = 2.0 * Math.PI * (lon + 1) / lonSteps;
                float u0 = (float) lon / lonSteps;
                float u1 = (float) (lon + 1) / lonSteps;

                Vec3 p0 = center.add(Math.cos(phi0) * r0, y0, Math.sin(phi0) * r0);
                Vec3 p1 = center.add(Math.cos(phi1) * r0, y0, Math.sin(phi1) * r0);
                Vec3 p2 = center.add(Math.cos(phi1) * r1, y1, Math.sin(phi1) * r1);
                Vec3 p3 = center.add(Math.cos(phi0) * r1, y1, Math.sin(phi0) * r1);

                quad(vc, mat, p0, p1, p2, p3, u0, v0, u1, v1, cr, cg, cb, alpha);
            }
        }
    }

    /**
     * Заострённый 3D кристалл / ледяной шип (шестигранная призма с острой вершиной),
     * направленный вдоль вектора dir.
     */
    public static void drawCrystalSpike(VertexConsumer vc, Matrix4f mat, Vec3 base, Vec3 dir,
                                        double length, double baseRadius, int sides,
                                        int hex, float alpha) {
        Vec3 axis = dir.normalize();
        Vec3 ref = Math.abs(axis.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 uAxis = axis.cross(ref).normalize();
        Vec3 vAxis = axis.cross(uAxis).normalize();

        double midLen = length * 0.62;
        double midRadius = baseRadius * 0.72;
        Vec3 tip = base.add(axis.scale(length));
        float cr = r(hex), cg = g(hex), cb = b(hex);

        for (int i = 0; i < sides; i++) {
            double a0 = (2.0 * Math.PI * i) / sides;
            double a1 = (2.0 * Math.PI * (i + 1)) / sides;

            Vec3 dir0 = uAxis.scale(Math.cos(a0)).add(vAxis.scale(Math.sin(a0)));
            Vec3 dir1 = uAxis.scale(Math.cos(a1)).add(vAxis.scale(Math.sin(a1)));

            Vec3 b0 = base.add(dir0.scale(baseRadius));
            Vec3 b1 = base.add(dir1.scale(baseRadius));
            Vec3 m0 = base.add(axis.scale(midLen)).add(dir0.scale(midRadius));
            Vec3 m1 = base.add(axis.scale(midLen)).add(dir1.scale(midRadius));

            float u0 = (float) i / sides;
            float u1 = (float) (i + 1) / sides;

            // Нижняя грань кристалла
            quad(vc, mat, b0, b1, m1, m0, u0, 0.0f, u1, 0.65f, cr, cg, cb, alpha);
            // Заострённая вершина (вырожденный квад в остриё)
            quad(vc, mat, m0, m1, tip, tip, u0, 0.65f, u1, 1.0f, cr, cg, cb, alpha);
        }
    }

    /**
     * Полная 3D ледяная тюрьма вокруг замороженного моба:
     * центральная гранёная глыба + 6 наклонных острых кристаллов вокруг основания.
     */
    public static void drawEntityIcePrison(VertexConsumer vc, Matrix4f mat,
                                           double bbWidth, double bbHeight,
                                           float alpha, long seed) {
        double radius = Math.max(0.55, bbWidth * 0.78);
        double height = Math.max(1.25, bbHeight * 1.15);

        // Центральный вертикальный кристалл, полностью сковывающий существо
        drawCrystalSpike(vc, mat, new Vec3(0, -0.05, 0), new Vec3(0, 1, 0),
                height, radius, 6, 0x7CE8FF, alpha);

        // Кольцо из 6 острых боковых кристаллов под разными углами
        Random rand = new Random(seed);
        int spikeCount = 6;
        for (int i = 0; i < spikeCount; i++) {
            double angle = (2.0 * Math.PI * i) / spikeCount + (rand.nextDouble() - 0.5) * 0.25;
            double tilt = 0.35 + rand.nextDouble() * 0.30;
            Vec3 spikeDir = new Vec3(Math.cos(angle) * tilt, 1.0, Math.sin(angle) * tilt).normalize();
            Vec3 basePos = new Vec3(Math.cos(angle) * radius * 0.45, -0.05, Math.sin(angle) * radius * 0.45);
            double spikeLen = height * (0.55 + rand.nextDouble() * 0.35);
            double spikeRad = radius * (0.34 + rand.nextDouble() * 0.14);
            drawCrystalSpike(vc, mat, basePos, spikeDir, spikeLen, spikeRad, 5, 0xA5F3FC, alpha * 0.92f);
        }
    }

    /**
     * Рубящая 3D-дуга клинка (для Самурая и Мастера клинка).
     */
    public static void drawSlashArc(VertexConsumer vc, Matrix4f mat, Vec3 center, Vec3 forward,
                                    double radius, double arcWidth, double sweepRad,
                                    int segments, int hex, float alpha) {
        Vec3 fwd = new Vec3(forward.x, 0, forward.z);
        if (fwd.lengthSqr() < 1e-4) fwd = new Vec3(0, 0, 1);
        fwd = fwd.normalize();
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);

        float cr = r(hex), cg = g(hex), cb = b(hex);
        for (int i = 0; i < segments; i++) {
            double t0 = (double) i / segments;
            double t1 = (double) (i + 1) / segments;
            double a0 = (t0 - 0.5) * sweepRad;
            double a1 = (t1 - 0.5) * sweepRad;

            Vec3 d0 = fwd.scale(Math.cos(a0)).add(right.scale(Math.sin(a0)));
            Vec3 d1 = fwd.scale(Math.cos(a1)).add(right.scale(Math.sin(a1)));

            double inner0 = radius - arcWidth * Math.sin(t0 * Math.PI);
            double inner1 = radius - arcWidth * Math.sin(t1 * Math.PI);

            Vec3 p0 = center.add(d0.scale(inner0)).add(0, (t0 - 0.5) * 0.45, 0);
            Vec3 p1 = center.add(d0.scale(radius)).add(0, (t0 - 0.5) * 0.45, 0);
            Vec3 p2 = center.add(d1.scale(radius)).add(0, (t1 - 0.5) * 0.45, 0);
            Vec3 p3 = center.add(d1.scale(inner1)).add(0, (t1 - 0.5) * 0.45, 0);

            quad(vc, mat, p0, p1, p2, p3, 0f, (float) t0 * 3f, 1f, (float) t1 * 3f, cr, cg, cb, alpha);
        }
    }

    /**
     * Двойная восходящая спираль-лента (для лучей, огненных и рунических вихрей).
     */
    public static void drawHelixRibbon(VertexConsumer vc, Matrix4f mat, Vec3 base,
                                       double radius, double height, double turns,
                                       double phaseRad, double ribbonHalfWidth,
                                       int segments, int hex, float alpha) {
        float cr = r(hex), cg = g(hex), cb = b(hex);
        for (int i = 0; i < segments; i++) {
            double t0 = (double) i / segments;
            double t1 = (double) (i + 1) / segments;
            double a0 = phaseRad + t0 * turns * 2.0 * Math.PI;
            double a1 = phaseRad + t1 * turns * 2.0 * Math.PI;
            double r0 = radius * (1.0 - t0 * 0.15);
            double r1 = radius * (1.0 - t1 * 0.15);

            Vec3 p0 = base.add(Math.cos(a0) * r0, t0 * height, Math.sin(a0) * r0);
            Vec3 p1 = base.add(Math.cos(a1) * r1, t1 * height, Math.sin(a1) * r1);
            crossedBeam(vc, mat, p0, p1, ribbonHalfWidth, (float) t0 * 4f, (float) t1 * 4f, cr, cg, cb, alpha);
        }
    }

    /**
     * Камеро-ориентированное объёмное облако пыли/дыма/ветра (для CLOUD_VOLUMETRIC).
     */
    public static void drawBillboardPuff(VertexConsumer vc, Matrix4f mat, Vec3 center, Vec3 camPos,
                                         double halfSize, double rollRad, int hex, float alpha) {
        Vec3 toCam = camPos.subtract(center);
        double distSq = toCam.lengthSqr();
        if (distSq < 1e-4) return;
        toCam = toCam.scale(1.0 / Math.sqrt(distSq));

        Vec3 worldUp = Math.abs(toCam.y) > 0.96 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = toCam.cross(worldUp).normalize();
        Vec3 up = right.cross(toCam).normalize();

        double c = Math.cos(rollRad);
        double s = Math.sin(rollRad);
        Vec3 rVec = right.scale(c).add(up.scale(s)).scale(halfSize);
        Vec3 uVec = up.scale(c).subtract(right.scale(s)).scale(halfSize);

        Vec3 p0 = center.subtract(rVec).subtract(uVec);
        Vec3 p1 = center.add(rVec).subtract(uVec);
        Vec3 p2 = center.add(rVec).add(uVec);
        Vec3 p3 = center.subtract(rVec).add(uVec);

        quad(vc, mat, p0, p1, p2, p3, 0f, 0f, 1f, 1f, r(hex), g(hex), b(hex), alpha);
    }

    /**
     * Объёмный 3D язык ревущего пламени (две перекрещенные плоскости с UV [0..1] от основания к острию).
     * Предназначен для шейдера FIRE_VOLUMETRIC.
     */
    public static void drawFlameTongue(VertexConsumer vc, Matrix4f mat, Vec3 base, Vec3 dir,
                                       double height, double halfWidth, double yawRad, int hex, float alpha) {
        Vec3 axis = dir.normalize();
        Vec3 ref = Math.abs(axis.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u0 = axis.cross(ref).normalize();
        Vec3 v0 = axis.cross(u0).normalize();

        double c = Math.cos(yawRad);
        double s = Math.sin(yawRad);
        Vec3 side1 = u0.scale(c).add(v0.scale(s)).scale(halfWidth);
        Vec3 side2 = v0.scale(c).subtract(u0.scale(s)).scale(halfWidth);

        Vec3 top = base.add(axis.scale(height));
        float cr = r(hex), cg = g(hex), cb = b(hex);

        quad(vc, mat, base.subtract(side1), base.add(side1), top.add(side1), top.subtract(side1),
                0f, 0f, 1f, 1f, cr, cg, cb, alpha);
        quad(vc, mat, base.subtract(side2), base.add(side2), top.add(side2), top.subtract(side2),
                0f, 0f, 1f, 1f, cr, cg, cb, alpha);
    }

    /**
     * Объёмная стена пламени по окружности (для FIRE_VOLUMETRIC).
     */
    public static void drawFlameWallRing(VertexConsumer vc, Matrix4f mat, Vec3 center,
                                         double bottomR, double topR, double height,
                                         int segments, double rotRad, int hex, float alpha) {
        float cr = r(hex), cg = g(hex), cb = b(hex);
        for (int i = 0; i < segments; i++) {
            double a0 = rotRad + (2.0 * Math.PI * i) / segments;
            double a1 = rotRad + (2.0 * Math.PI * (i + 1)) / segments;
            Vec3 b0 = center.add(Math.cos(a0) * bottomR, 0, Math.sin(a0) * bottomR);
            Vec3 b1 = center.add(Math.cos(a1) * bottomR, 0, Math.sin(a1) * bottomR);
            Vec3 t1 = center.add(Math.cos(a1) * topR, height, Math.sin(a1) * topR);
            Vec3 t0 = center.add(Math.cos(a0) * topR, height, Math.sin(a0) * topR);

            // Каждый сегмент — полноценный язык огня (UV.x 0..1, UV.y 0..1 от земли вверх)
            quad(vc, mat, b0, b1, t1, t0, 0f, 0f, 1f, 1f, cr, cg, cb, alpha);
        }
    }

    /**
     * Угловатый 3D каменный валун/обломок (двойная пирамида / октаэдр) для STONE_SOLID.
     */
    public static void drawRockBoulder(VertexConsumer vc, Matrix4f mat, Vec3 center, Vec3 axisDir,
                                       double radius, int hex, float alpha) {
        Vec3 axis = axisDir.normalize();
        Vec3 ref = Math.abs(axis.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 uAxis = axis.cross(ref).normalize();
        Vec3 vAxis = axis.cross(uAxis).normalize();

        Vec3 top = center.add(axis.scale(radius * 1.25));
        Vec3 bottom = center.subtract(axis.scale(radius * 0.95));
        float cr = r(hex), cg = g(hex), cb = b(hex);

        int sides = 5;
        for (int i = 0; i < sides; i++) {
            double a0 = (2.0 * Math.PI * i) / sides;
            double a1 = (2.0 * Math.PI * (i + 1)) / sides;
            double r0 = radius * (i % 2 == 0 ? 1.05 : 0.85);
            double r1 = radius * ((i + 1) % 2 == 0 ? 1.05 : 0.85);

            Vec3 m0 = center.add(uAxis.scale(Math.cos(a0) * r0)).add(vAxis.scale(Math.sin(a0) * r0));
            Vec3 m1 = center.add(uAxis.scale(Math.cos(a1) * r1)).add(vAxis.scale(Math.sin(a1) * r1));

            quad(vc, mat, m0, m1, top, top, 0f, 0.4f, 1f, 1f, cr, cg, cb, alpha);
            quad(vc, mat, m1, m0, bottom, bottom, 0f, 0.0f, 1f, 0.4f, cr, cg, cb, alpha);
        }
    }
}
