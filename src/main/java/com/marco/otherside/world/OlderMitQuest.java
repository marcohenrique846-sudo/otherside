package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.MitOlderEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1.91.0: what the older Mit says and does. To one without a Star Atlas she says to bring it ({@link Stage#NO_ATLAS}); to one
 * who has it she tells who she is and asks for it ({@link Stage#OFFER}, briefly for another one: {@link Stage#AGAIN}). When
 * those lines end the player's client says so ({@link Ready}) and she takes the atlas and improves it before them
 * ({@link AtlasRite}, watched in {@code client.cutscene.AtlasRiteCutscene}): in the flash the Star Atlas in the player's
 * inventory becomes the Radiant Atlas, in the same slot. (It never leaves the inventory, so nothing is lost if they leave
 * halfway.) Then {@link Stage#DONE}, and after that small talk.
 */
public final class OlderMitQuest {

    private static final String TAG = "otherside_mit_older";
    private static final String IMPROVED = "improved";
    private static final String CHAT = "chat";
    public static final String PREFIX = "dialogue.otherside.mit_older.";
    /** How far before her the one she does it for stands (blocks). */
    public static final double BEFORE = 3.0D;

    /** How many lines each stage has (keys {@code dialogue.otherside.mit_older.<stage>.<n>}). */
    public enum Stage {
        NO_ATLAS(3), OFFER(4), AGAIN(1), DONE(3), CHAT(1);

        public final int lines;

        Stage(int lines) {
            this.lines = lines;
        }

        public String key() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        /** Whether she takes the atlas once these lines are over. */
        public boolean asks() {
            return this == OFFER || this == AGAIN;
        }
    }

    public static final int CHATS = 5;

    /** Client: shows her lines (set by the client setup). */
    public static java.util.function.Consumer<Say> clientSay = s -> {
    };

    private OlderMitQuest() {
    }

    /** The languages she speaks, each with a voice of its own (1.91.1); in any other the text is English, and so is she. */
    public static final java.util.List<String> LANGUAGES = java.util.List.of("pt_br", "en_us");

    /** The sound of her saying the line of lang key {@code key} in the game's language {@code language} (tools/mit_voice.py). */
    public static ResourceLocation voice(String key, String language) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "voice.mit_older." + (LANGUAGES.contains(language) ? language : "en_us") + "." + key.substring(PREFIX.length()).replace('.', '_'));
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Say.TYPE, Say.CODEC, (p, c) -> c.enqueueWork(() -> clientSay.accept(p)));
            registrar.playToServer(Ready.TYPE, Ready.CODEC, OlderMitQuest::handleReady);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e) -> {
            CompoundTag old = e.getOriginal().getPersistentData();
            if (old.contains(TAG)) {
                e.getEntity().getPersistentData().put(TAG, old.getCompound(TAG).copy());
            }
        });
    }

    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(TAG)) {
            root.put(TAG, new CompoundTag());
        }
        return root.getCompound(TAG);
    }

    public static boolean improved(Player player) {
        return data(player).getBoolean(IMPROVED);
    }

    /** The slot of {@code player}'s inventory with a Star Atlas not improved yet (the hand's first), or -1. */
    private static int slot(Player player) {
        var inventory = player.getInventory();
        if (inventory.getSelected().is(OtherSide.STAR_ATLAS.get())) {
            return inventory.selected;
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(OtherSide.STAR_ATLAS.get())) {
                return i;
            }
        }
        return -1;
    }

    /** What she would say to {@code player} now. */
    public static Stage stage(Player player) {
        if (StarAtlas.carriesRadiant(player)) {
            return Stage.CHAT;
        }
        return slot(player) < 0 ? Stage.NO_ATLAS : improved(player) ? Stage.AGAIN : Stage.OFFER;
    }

    /** {@code player} talks to her; null while she is busy with an atlas. */
    @javax.annotation.Nullable
    public static Stage talk(ServerPlayer player, MitOlderEntity mit) {
        if (mit.inRite()) {
            return null;
        }
        Stage stage = stage(player);
        int variant = 0;
        if (stage == Stage.CHAT) {
            CompoundTag data = data(player);
            variant = data.getInt(CHAT) % CHATS;
            data.putInt(CHAT, variant + 1);
        }
        say(player, mit, stage, variant);
        return stage;
    }

    private static void say(ServerPlayer player, MitOlderEntity mit, Stage stage, int variant) {
        mit.startTalking(player);
        player.serverLevel().playSound(null, mit.getX(), mit.getY(), mit.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.5F, 0.9F);
        if (player.connection != null && player.connection.hasChannel(Say.TYPE)) {
            player.connection.send(new Say(mit.getId(), stage.ordinal(), variant));
        }
    }

    /** She takes the atlas: {@code player} is set before her, facing her. False when there is none to improve, or she is busy. */
    public static boolean begin(ServerPlayer player, MitOlderEntity mit) {
        if (mit.inRite() || !stage(player).asks() || player.distanceToSqr(mit) > 64.0D || !player.isAlive()) {
            return false;
        }
        Vec3 at = mit.position().add(Vec3.directionFromRotation(0.0F, MitOlderEntity.YAW).scale(BEFORE));
        if (player.connection != null) {
            player.stopRiding();
            player.connection.teleport(at.x, at.y, at.z, MitOlderEntity.YAW + 180.0F, 0.0F);
        }
        player.setDeltaMovement(Vec3.ZERO);
        mit.startRite(player);
        return true;
    }

    /** The Star Atlas in {@code player}'s inventory becomes the Radiant Atlas, where it is. */
    public static boolean improve(ServerPlayer player, MitOlderEntity mit) {
        int slot = slot(player);
        if (slot < 0) {
            return false;
        }
        ItemStack atlas = player.getInventory().getItem(slot);
        player.getInventory().setItem(slot, atlas.transmuteCopy(OtherSide.RADIANT_ATLAS.get(), 1));
        data(player).putBoolean(IMPROVED, true);
        StarAtlas.sync(player, -1);
        return true;
    }

    /** It is over: she gives the book back and says what it is now. */
    public static void finished(ServerPlayer player, MitOlderEntity mit) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.4F);
        if (StarAtlas.carriesRadiant(player)) {
            say(player, mit, Stage.DONE, 0);
        }
    }

    private static void handleReady(Ready p, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.level().getEntity(p.entity) instanceof MitOlderEntity mit) {
                if (p.skip) {
                    mit.skipRite(player);
                } else {
                    begin(player, mit);
                }
            }
        });
    }

    /** Server to client: the older Mit ({@code entity}) says the lines of {@code stage} (small talk: line {@code variant}). */
    public record Say(int entity, int stage, int variant) implements CustomPacketPayload {
        public static final Type<Say> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mit_older_say"));
        public static final StreamCodec<FriendlyByteBuf, Say> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeVarInt(p.stage);
                    buf.writeVarInt(p.variant);
                }, buf -> new Say(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        public Stage stageOf() {
            Stage[] all = Stage.values();
            return all[Math.floorMod(this.stage, all.length)];
        }

        /** The lang keys of the lines to show. */
        public List<String> lines() {
            Stage s = this.stageOf();
            List<String> out = new ArrayList<>();
            for (int i = 0; i < s.lines; i++) {
                out.add(PREFIX + s.key() + "." + (s == Stage.CHAT ? this.variant : i));
            }
            return out;
        }

        @Override
        public Type<Say> type() {
            return TYPE;
        }
    }

    /** Client to server: her lines are over, she may take the atlas; or ({@code skip}) no need to watch the rest. */
    public record Ready(int entity, boolean skip) implements CustomPacketPayload {
        public static final Type<Ready> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mit_older_ready"));
        public static final StreamCodec<FriendlyByteBuf, Ready> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeBoolean(p.skip);
                }, buf -> new Ready(buf.readVarInt(), buf.readBoolean()));

        @Override
        public Type<Ready> type() {
            return TYPE;
        }
    }
}
