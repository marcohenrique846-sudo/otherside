package com.marco.otherside.client.clockwork;

import com.marco.otherside.OtherSide;
import com.marco.otherside.clockwork.Clockwork;
import com.marco.otherside.clockwork.KineticBlockEntity;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** 1.94.0: the player's side of the clockwork: the parts that turn (models of their own), who draws them, and the screens. */
public final class ClockClient {

    private static final String[] PARTS = {"rod", "small_gear", "large_gear", "pinion", "clutch_disc", "crank", "wheel", "sail", "sail_hub", "piston", "drum_wood", "drum_copper", "drum_steel", "drum_alloy",
            "spool", "rope", "hook", "escape_wheel", "pendulum_rod", "bob", "cylinder", "pin", "arm_post", "arm_boom", "arm_claw", "blade", "runner", "heddle", "warp_beam", "hammer", "press_plate", "screw"};
    private static final Map<String, ModelResourceLocation> MODELS = new HashMap<>();

    static {
        for (String part : PARTS) {
            MODELS.put(part, ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "block/clockwork/part_" + part)));
        }
    }

    private ClockClient() {
    }

    static ModelResourceLocation part(String name) {
        return MODELS.get(name);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterAdditional event) -> MODELS.values().forEach(event::register));
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(Clockwork.MACHINE_MENU.get(), ClockMachineScreen::new);
            event.register(Clockwork.CAM_MENU.get(), CamScreen::new);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            List<Supplier<? extends BlockEntityType<? extends KineticBlockEntity>>> all = List.of(Clockwork.SHAFT_ENTITY, Clockwork.CRANK_ENTITY, Clockwork.WHEEL_ENTITY, Clockwork.MILL_ENTITY, Clockwork.FURNACE_ENTITY,
                    Clockwork.WEIGHT_ENTITY, Clockwork.STAND_ENTITY, Clockwork.ESCAPEMENT_ENTITY, Clockwork.CAMS_ENTITY, Clockwork.BELT_ENTITY, Clockwork.ARM_ENTITY, Clockwork.MACHINE_ENTITY);
            for (var type : all) {
                event.registerBlockEntityRenderer(type.get(), context -> new ClockRenderer());
            }
        });
    }
}
