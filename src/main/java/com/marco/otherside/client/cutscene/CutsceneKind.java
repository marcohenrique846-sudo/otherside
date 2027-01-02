package com.marco.otherside.client.cutscene;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.BossIntro;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Per-boss settings of the intro cutscene: title art, framing and sounds. */
public enum CutsceneKind {
    AGENT_B75("agent_b75", BossIntro.AGENT_B75_TICKS, 1024, 179, 0.54F, 0.62F, 0xFF5A40,
            SoundEvents.BEACON_POWER_SELECT, SoundEvents.IRON_GOLEM_REPAIR),
    ANCIENT_BLADE("ancient_blade", BossIntro.ANCIENT_BLADE_TICKS, 1024, 105, 0.56F, 0.55F, 0x7FF4FF,
            SoundEvents.BELL_RESONATE, SoundEvents.ANVIL_LAND),
    PORTAL_GUARDIAN("portal_guardian", BossIntro.PORTAL_GUARDIAN_TICKS, 1024, 112, 0.58F, 0.62F, 0x5FE8FF,
            SoundEvents.IRON_GOLEM_REPAIR, SoundEvents.RAVAGER_ROAR),
    BONE_NIGHTMARE("bone_nightmare", BossIntro.BONE_NIGHTMARE_TICKS, 1024, 115, 0.58F, 0.5F, 0xFFB347,
            SoundEvents.SKELETON_HORSE_DEATH, SoundEvents.WITHER_SPAWN),
    LITTLE_ANGEL("little_angel", BossIntro.LITTLE_ANGEL_TICKS, 1024, 138, 0.5F, 0.6F, 0xFFE27A,
            SoundEvents.BELL_RESONATE, SoundEvents.TOTEM_USE, 2.3F, com.marco.otherside.entity.LittleAngelEntity.ARRIVE_OPEN),
    SILHOUETTE("silhouette", BossIntro.SILHOUETTE_TICKS, 1024, 117, 0.5F, 0.85F, 0xE8E8FF,
            SoundEvents.LIGHTNING_BOLT_THUNDER, SoundEvents.WARDEN_SONIC_BOOM),
    /** 1.99.0: four shots of her (her face as she wakes, her rising, her leap, her roar), see {@link BossCutscene#duneShot}. */
    DUNE_GUARDIAN("dune_guardian", BossIntro.DUNE_GUARDIAN_TICKS, 1024, 150, 0.52F, 0.62F, 0xFFD257,
            SoundEvents.BELL_RESONATE, SoundEvents.TOTEM_USE, 1.0F, com.marco.otherside.entity.DuneGuardianEntity.DESCEND_FALL, 100.0F / BossIntro.DUNE_GUARDIAN_TICKS, 0.9F),
    /** 1.106.0: the tank, the rat at its cows, what bursts out of it, and its name ({@link BossCutscene#fleshShot}). */
    FLESH_AMALGAM("flesh_amalgam", BossIntro.FLESH_AMALGAM_TICKS, 1024, 150, 0.56F, 0.7F, 0xE0404E,
            SoundEvents.WARDEN_HEARTBEAT, SoundEvents.RAVAGER_ROAR, 1.0F, com.marco.otherside.flesh.FleshAmalgamEntity.BURST, 149.0F / BossIntro.FLESH_AMALGAM_TICKS, 0.915F);

    public static final ResourceLocation BOSS_BADGE = tex("boss_badge");
    public static final int BADGE_WIDTH = 1024;
    public static final int BADGE_HEIGHT = 331;

    /** The boss's name in the cutscene files, and what the bestiary remembers once it has been watched. */
    public final String id;
    public final ResourceLocation title;
    public final String subtitleKey;
    public final int duration;
    public final int titleWidth;
    public final int titleHeight;
    /** Title width as a fraction of the screen width. */
    public final float titleScreenWidth;
    /** Point of the boss the camera looks at, as a fraction of its height. */
    public final float focusHeight;
    public final int accentColor;
    public final SoundEvent startSound;
    public final SoundEvent titleSound;

    /** How much farther off than usual the camera stands (1.74.0: a wide boss), and the tick its breaking free shakes it. */
    public final float cameraDistance;
    public final float impactTick;
    /** Fractions of the cutscene: the hard cut to the title's shot, the start of the return to the player. */
    public final float cutAt;
    public final float returnAt;

    CutsceneKind(String id, int duration, int titleWidth, int titleHeight, float titleScreenWidth, float focusHeight,
                 int accentColor, SoundEvent startSound, SoundEvent titleSound) {
        this(id, duration, titleWidth, titleHeight, titleScreenWidth, focusHeight, accentColor, startSound, titleSound, 1.0F, 30.0F);
    }

    CutsceneKind(String id, int duration, int titleWidth, int titleHeight, float titleScreenWidth, float focusHeight,
                 int accentColor, SoundEvent startSound, SoundEvent titleSound, float cameraDistance, float impactTick) {
        this(id, duration, titleWidth, titleHeight, titleScreenWidth, focusHeight, accentColor, startSound, titleSound, cameraDistance, impactTick, 0.42F, 0.86F);
    }

    CutsceneKind(String id, int duration, int titleWidth, int titleHeight, float titleScreenWidth, float focusHeight,
                 int accentColor, SoundEvent startSound, SoundEvent titleSound, float cameraDistance, float impactTick, float cutAt, float returnAt) {
        this.cutAt = cutAt;
        this.returnAt = returnAt;
        this.cameraDistance = cameraDistance;
        this.impactTick = impactTick;
        this.id = id;
        this.title = tex(id + "_title");
        this.subtitleKey = "cutscene.otherside." + id + ".subtitle";
        this.duration = duration;
        this.titleWidth = titleWidth;
        this.titleHeight = titleHeight;
        this.titleScreenWidth = titleScreenWidth;
        this.focusHeight = focusHeight;
        this.accentColor = accentColor;
        this.startSound = startSound;
        this.titleSound = titleSound;
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "textures/gui/cutscene/" + name + ".png");
    }
}
