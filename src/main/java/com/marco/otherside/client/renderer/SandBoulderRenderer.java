package com.marco.otherside.client.renderer;

import com.marco.otherside.entity.SandBoulderEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/** Renders the boulder as an oversized chiseled sandstone block. */
public class SandBoulderRenderer extends ThrownItemRenderer<SandBoulderEntity> {
    public SandBoulderRenderer(EntityRendererProvider.Context context) {
        super(context, 3.0F, false);
    }
}
