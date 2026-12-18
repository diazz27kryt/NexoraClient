package dev.nexora.client.module;

import dev.nexora.client.core.Category;
import dev.nexora.client.core.Module;
import dev.nexora.client.core.ModuleManager;
import dev.nexora.client.core.Setting;
import dev.nexora.client.util.Combat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Комбо-лок: после первого удара держит цель в комбо. Бьёт в момент, когда у цели
 * кончилась неуязвимость после прошлого удара, и перед каждым ударом делает сброс спринта (W-tap).
 * Первый удар делает игрок сам (или TriggerBot/AutoClicker).
 */
public final class AutoCombo extends Module {
    private final Setting range = add(Setting.num("range", "Дальность", 3.0, 2, 6, 0.5));
    private final Setting hold = add(Setting.num("hold", "Держать комбо (сек без удара)", 2, 1, 5, 1));
    private final Setting wtap = add(Setting.bool("wtap", "Сброс спринта (W-tap)", true));
    private final Setting hurtWait = add(Setting.bool("hurtWait", "Бить после конца неуязвимости цели", true));
    private final Setting aim = add(Setting.bool("aim", "Включать AimAssist на цель", true));
    private final Setting players = add(Setting.bool("players", "Игроки", true));
    private final Setting mobs = add(Setting.bool("mobs", "Мобы", false));

    private LivingEntity locked;
    private int idle;

    public AutoCombo() {
        super("AutoCombo", "Держит цель в комбо: бьёт без пауз", Category.COMBAT);
    }

    @Override
    protected void onDisable() {
        locked = null;
        idle = 0;
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return;
        }
        // комбо начинается с удара по цели в прицеле
        Entity cross = Combat.crosshair(mc);
        if (locked == null && cross instanceof LivingEntity le
                && Combat.validTarget(p, le, players.asBool(), mobs.asBool())
                && mc.options.keyAttack.isDown()) {
            locked = le;
            idle = 0;
        }
        if (locked == null) {
            return;
        }
        if (!locked.isAlive() || locked.isRemoved() || p.distanceTo(locked) > range.asDouble() + 1.5) {
            locked = null;
            return;
        }
        if (++idle > hold.asFloat() * 20) {
            locked = null;
            return;
        }
        if (p.distanceTo(locked) > range.asDouble() || !p.hasLineOfSight(locked)) {
            return;
        }
        if (aim.asBool()) {
            ModuleManager.get(AimAssist.class).onAttack(locked);
        }
        if (p.getAttackStrengthScale(0.5f) < 1f) {
            return;
        }
        // у цели ещё идут кадры неуязвимости: удар пропадёт зря
        if (hurtWait.asBool() && locked.invulnerableTime > 10) {
            return;
        }
        if (wtap.asBool() && p.isSprinting() && mc.getConnection() != null) {
            mc.getConnection().send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
            mc.getConnection().send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
        }
        mc.gameMode.attack(p, locked);
        p.swing(InteractionHand.MAIN_HAND);
        idle = 0;
    }
}
