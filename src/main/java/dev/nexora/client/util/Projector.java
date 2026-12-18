package dev.nexora.client.util;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Проекция точек мира на экран для HUD-слоя (Tracers, Nametags, XRay). Камера: игрок или FreeCam. */
public final class Projector {
    public final Vec3 cam;
    public final int sw;
    public final int sh;
    private final double fx;
    private final double fy;
    private final double fz;
    private final double rx;
    private final double rz;
    private final double ux;
    private final double uy;
    private final double uz;
    private final double tanHalf;
    private final double aspect;

    private Projector(Vec3 cam, double yaw, double pitch, int sw, int sh, double fov, double aspect) {
        this.cam = cam;
        this.sw = sw;
        this.sh = sh;
        this.fx = -Math.sin(yaw) * Math.cos(pitch);
        this.fy = -Math.sin(pitch);
        this.fz = Math.cos(yaw) * Math.cos(pitch);
        this.rx = -Math.cos(yaw);
        this.rz = -Math.sin(yaw);
        this.ux = -fy * rz;
        this.uy = rz * fx - rx * fz;
        this.uz = rx * fy;
        this.tanHalf = Math.tan(Math.toRadians(fov) / 2.0);
        this.aspect = aspect;
    }

    /** null, если рисовать нельзя (нет мира, скрыт интерфейс, вид от третьего лица). */
    public static Projector create(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        Entity ce = mc.getCameraEntity();
        if (mc.player == null || mc.level == null || ce == null || mc.options.hideGui
                || !mc.options.getCameraType().isFirstPerson()) {
            return null;
        }
        float pt = dt.getGameTimeDeltaPartialTick(false);
        return new Projector(ce.getEyePosition(pt),
                Math.toRadians(ce.getViewYRot(pt)), Math.toRadians(ce.getViewXRot(pt)),
                g.guiWidth(), g.guiHeight(), mc.options.fov().get(),
                (double) mc.getWindow().getWidth() / (double) mc.getWindow().getHeight());
    }

    /** {x, y} в экранных координатах GUI или null, если точка позади камеры. */
    public double[] project(double x, double y, double z) {
        double dx = x - cam.x;
        double dy = y - cam.y;
        double dz = z - cam.z;
        double zc = dx * fx + dy * fy + dz * fz;
        if (zc <= 0.05) {
            return null;
        }
        double xc = dx * rx + dz * rz;
        double yc = dx * ux + dy * uy + dz * uz;
        return new double[] {
                (xc / (zc * tanHalf * aspect) * 0.5 + 0.5) * sw,
                (0.5 - yc / (zc * tanHalf) * 0.5) * sh};
    }

    /** Линия из точки в точку маленькими квадратами (достаточно для тонких трассеров). */
    public static void line(GuiGraphics g, double x1, double y1, double x2, double y2, int color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        int steps = (int) Math.min(900, Math.max(1, Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)))));
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            int px = (int) Math.round(x1 + dx * t);
            int py = (int) Math.round(y1 + dy * t);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }
}
