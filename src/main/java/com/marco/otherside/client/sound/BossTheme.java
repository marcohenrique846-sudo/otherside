package com.marco.otherside.client.sound;

import com.marco.otherside.OtherSide;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.function.Supplier;

/** Boss themes: an intro played once, then a seamless loop (files built by tools/make_boss_theme.py). */
public enum BossTheme {
    ANCIENT_BLADE("ancient_blade", OtherSide.ANCIENT_BLADE_MUSIC::get),
    AGENT_B75("agent_b75", OtherSide.AGENT_B75_MUSIC::get),
    SAF_BOSS("saf_boss", OtherSide.SAF_BOSS_MUSIC::get),
    LITTLE_ANGEL("little_angel", OtherSide.LITTLE_ANGEL_MUSIC::get),
    /** "The Flesh Awakens". */
    FLESH_AMALGAM("flesh_amalgam", OtherSide.FLESH_AMALGAM_MUSIC::get);

    public final ResourceLocation intro;
    public final ResourceLocation loop;
    final Supplier<SoundEvent> event;

    BossTheme(String name, Supplier<SoundEvent> event) {
        this.intro = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sounds/music/" + name + "_intro.ogg");
        this.loop = ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sounds/music/" + name + "_loop.ogg");
        this.event = event;
    }
}
