package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Setting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * ESP: зелёный контур игроков и мобов (виден сквозь стены) плюс полупрозрачная зелёная заливка.
 * Контур делает штатная механика свечения (EntityMixin), заливка рисуется поверх экрана как
 * проекция габаритов цели, поэтому не зависит от шейдеров и работает за стенами.
 */
public final class Esp extends Module {
    public static final int COLOR_RGB = 0x00FF00;
    private static final int FILL = 0x4000FF00;
    private static final int EDGE = 0xFF00FF00;

    private final Setting outline = add(Setting.bool("outline", "Контур", true));
    private final Setting fill = add(Setting.bool("fill", "Заливка", true));
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", true));
    private final Setting maxDist = add(Setting.num("dist", "Дальность", 48, 8, 128, 8));

    public Esp() {
        super("ESP", "Зелёный контур и заливка сквозь стены", Category.VISUAL);
    }

    private boolean accepts(Entity e) {
        Minecraft mc = Minecraft.getInstance();
        if (e == mc.player || !(e instanceof LivingEntity) || e instanceof ArmorStand || !e.isAlive()) {
            return false;
        }
        if (e instanceof Player) {
            return players.asBool();
        }
        return mobs.asBool() && e instanceof Mob;
    }

    /** Вызывается из EntityMixin: нужно ли подсветить сущность контуром. */
    public static boolean shouldGlow(Entity e) {
        Esp m = ModuleManager.get(Esp.class);
        return m.isEnabled() && m.outline.asBool() && m.accepts(e);
    }

    /** Вызывается из HUD-слоя: рисует заливку. */
    public static void renderFill(GuiGraphics g, DeltaTracker dt) {
        Esp m = ModuleManager.get(Esp.class);
        if (!m.isEnabled() || !m.fill.asBool()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        float pt = dt.getGameTimeDeltaPartialTick(false);
        Vec3 cam = mc.player.getEyePosition(pt);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt));
        double pitch = Math.toRadians(mc.player.getViewXRot(pt));

        // базис камеры: вперёд, вправо, вверх
        double fx = -Math.sin(yaw) * Math.cos(pitch);
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw);
        double rz = -Math.sin(yaw);
        double ux = -fy * rz;                 // r x f, ry = 0
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;

        int sw = g.guiWidth();
        int sh = g.guiHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double aspect = (double) mc.getWindow().getWidth() / (double) mc.getWindow().getHeight();
        double maxSq = m.maxDist.asDouble() * m.maxDist.asDouble();

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!m.accepts(e) || e.distanceToSqr(cam) > maxSq) {
                continue;
            }
            double ox = Mth.lerp(pt, e.xo, e.getX()) - e.getX();
            double oy = Mth.lerp(pt, e.yo, e.getY()) - e.getY();
            double oz = Mth.lerp(pt, e.zo, e.getZ()) - e.getZ();
            AABB box = e.getBoundingBox().move(ox, oy, oz);

            double minX = Double.MAX_VALUE;
            double minY = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double maxY = -Double.MAX_VALUE;
            boolean visible = true;
            for (int i = 0; i < 8 && visible; i++) {
                double px = (i & 1) == 0 ? box.minX : box.maxX;
                double py = (i & 2) == 0 ? box.minY : box.maxY;
                double pz = (i & 4) == 0 ? box.minZ : box.maxZ;
                double dx = px - cam.x;
                double dy = py - cam.y;
                double dz = pz - cam.z;
                double zc = dx * fx + dy * fy + dz * fz;
                if (zc <= 0.05) {
                    visible = false;
                    break;
                }
                double xc = dx * rx + dz * rz;
                double yc = dx * ux + dy * uy + dz * uz;
                double sx = (xc / (zc * tanHalf * aspect) * 0.5 + 0.5) * sw;
                double sy = (0.5 - yc / (zc * tanHalf) * 0.5) * sh;
                minX = Math.min(minX, sx);
                maxX = Math.max(maxX, sx);
                minY = Math.min(minY, sy);
                maxY = Math.max(maxY, sy);
            }
            if (!visible) {
                continue;
            }
            int x1 = Mth.clamp((int) Math.floor(minX), 0, sw);
            int x2 = Mth.clamp((int) Math.ceil(maxX), 0, sw);
            int y1 = Mth.clamp((int) Math.floor(minY), 0, sh);
            int y2 = Mth.clamp((int) Math.ceil(maxY), 0, sh);
            if (x2 - x1 < 2 || y2 - y1 < 2) {
                continue;
            }
            g.fill(x1, y1, x2, y2, FILL);
            g.fill(x1, y1, x2, y1 + 1, EDGE);
            g.fill(x1, y2 - 1, x2, y2, EDGE);
            g.fill(x1, y1, x1 + 1, y2, EDGE);
            g.fill(x2 - 1, y1, x2, y2, EDGE);
        }
    }
}
