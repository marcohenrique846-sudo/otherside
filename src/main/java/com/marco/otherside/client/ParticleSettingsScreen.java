package com.marco.otherside.client;

import net.minecraft.client.Minecraft;
import com.marco.otherside.client.gui.Motion;
import com.marco.otherside.client.gui.MotionCycle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.List;

/**
 * "Particle settings": the screen where the player picks how the mod's visual effects look ({@link ParticleSettings}),
 * opened by a button beside "Video Settings..." in the Options screen (and at the top of the vanilla video settings).
 */
public final class ParticleSettingsScreen extends Screen {

    private static final Component TITLE = Component.translatable("options.otherside.particles.title");

    private final Screen parent;

    public ParticleSettingsScreen(Screen parent) {
        super(TITLE);
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        int y = this.height / 2 - 30;
        this.addRenderableWidget(new MotionCycle<>(x, y, 200, 20, Component.translatable("options.otherside.particles"), List.of(ParticleSettings.Level.values()),
                ParticleSettings.level(), ParticleSettings.Level::label, ParticleSettings.Level::tooltip, ParticleSettings::set));
        // 1.53.0: the cinematic look
        this.addRenderableWidget(new MotionCycle<>(x, y + 24, 200, 20, Component.translatable("options.otherside.cinematic"), List.of(ParticleSettings.Cinematic.values()),
                ParticleSettings.cinematic(), ParticleSettings.Cinematic::label, ParticleSettings.Cinematic::tooltip, ParticleSettings::setCinematic));
        // 1.54.0: the mod's own shader pack (with Iris installed)
        if (OtherSideShaderPack.irisLoaded()) {
            this.addRenderableWidget(new MotionCycle<>(x, y + 48, 200, 20, Component.translatable("options.otherside.shaderpack"), List.of(true, false),
                    OtherSideShaderPack.inUse(), on -> on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF,
                    on -> Component.translatable("options.otherside.shaderpack.tooltip"), OtherSideShaderPack::use));
        }
        this.addRenderableWidget(com.marco.otherside.client.gui.MotionButton.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(x, y + (OtherSideShaderPack.irisLoaded() ? 120 : 96), 200, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // leaves of light drifting behind, as thick as what is chosen; the title over a line growing out from under it
        int cx = this.width / 2;
        int cy = this.height / 2;
        float amount = Motion.ease("settings.amount", 0.0F, ParticleSettings.level().ordinal(), 3.0F);
        Motion.motes(graphics, cx - 150, cy - 80, cx + 150, cy + 110, 14 + Math.round(amount * 16.0F), -10.0F, mouseX, mouseY, 0.30F + 0.12F * amount, 0x8FE070, 0xC8FFA0, 0xFFE08A);
        float grown = Motion.ease("settings.title", 0.0F, 1.0F, 5.0F);
        graphics.drawCenteredString(this.font, this.title, cx, cy - 60, 0xFFFFFF);
        Motion.across(graphics, cx - 80 * grown, cy - 48, cx, cy - 47, 0x007FF09A, 0xFF7FF09A);
        Motion.across(graphics, cx, cy - 48, cx + 80 * grown, cy - 47, 0xFF7FF09A, 0x007FF09A);
        graphics.drawWordWrap(this.font, ParticleSettings.level().tooltip(), this.width / 2 - 100,
                this.height / 2 + (OtherSideShaderPack.irisLoaded() ? 44 : 20), 200, 0xA0A0A0);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parent);
    }

    /** Puts the button beside "Video Settings..." in the Options screen, and at the top left of the vanilla video settings. */
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (screen instanceof OptionsScreen) {
            for (var listener : event.getListenersList()) {
                if (listener instanceof AbstractWidget widget && widget.getMessage().getContents() instanceof TranslatableContents key
                        && "options.video".equals(key.getKey())) {
                    event.addListener(new OpenButton(widget.getX() - 24, widget.getY(), screen));
                    return;
                }
            }
        } else if (screen instanceof VideoSettingsScreen) {
            event.addListener(new OpenButton(6, 6, screen));
        }
    }

    /** A small button with a leaf on it that opens the particle settings. */
    private static final class OpenButton extends Button {
        OpenButton(int x, int y, Screen parent) {
            super(x, y, 20, 20, TITLE, button -> Minecraft.getInstance().setScreen(new ParticleSettingsScreen(parent)), DEFAULT_NARRATION);
            this.setTooltip(Tooltip.create(TITLE));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            Component message = this.getMessage();
            this.setMessage(Component.empty());
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            this.setMessage(message);
            TextureAtlasSprite leaf = LeafEffects.sprites() == null ? null : LeafEffects.sprites().get(0, 1);
            if (leaf != null) {
                graphics.setColor(0.45F, 0.78F, 0.3F, this.active ? 1.0F : 0.5F);
                graphics.blit(this.getX() + 2, this.getY() + 2, 0, 16, 16, leaf);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            } else {
                graphics.drawCenteredString(Minecraft.getInstance().font, "✦", this.getX() + 10, this.getY() + 6, 0x8FE070);
            }
        }
    }
}
