package com.marco.otherside.world;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.MitEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * What Mit says and gives (1.68.0). Talking to her moves a player along:
 * <ol>
 * <li>{@link Stage#HELLO}: she says who she is and hands over the Astral Key, which opens the Void Castle in the Star Atlas;</li>
 * <li>{@link Stage#WAITING}: she points to The Silhouette, in the arena in the middle of the castle (a lost key is given again:
 * {@link Stage#AGAIN_CASTLE});</li>
 * <li>{@link Stage#VICTORY}: once he is beaten (everyone within 48 blocks of him when he comes apart counts), the Celestial Key
 * for the Sky Sanctuary, the angel's island (again if lost and the island is still sealed: {@link Stage#AGAIN_ANGEL});</li>
 * <li>{@link Stage#CHAT}: after that, a few things she says by turns.</li>
 * </ol>
 * The server decides and gives; the client is told which lines to show ({@link Talk}) and shows them in her dialogue box.
 */
public final class MitQuest {

    private static final String TAG = "otherside_mit";
    private static final String CASTLE_KEY = "castle_key";
    private static final String ANGEL_KEY = "angel_key";
    private static final String BEATEN = "silhouette_beaten";
    private static final String CHAT = "chat";

    /** How many lines each stage has (keys {@code dialogue.otherside.mit.<stage>.<n>}). */
    public enum Stage {
        HELLO(4), AGAIN_CASTLE(2), WAITING(3), VICTORY(4), AGAIN_ANGEL(2), CHAT(1);

        public final int lines;

        Stage(int lines) {
            this.lines = lines;
        }

        public String key() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** How many lines of small talk there are (stage CHAT, variant 0..). */
    public static final int CHATS = 5;

    /** 1.73.0: the sound of Mit saying the line of lang key {@code key} (voice.mit.&lt;stage&gt;_&lt;n&gt;, from tools/mit_voice.py). */
    public static ResourceLocation voice(String key) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "voice.mit." + key.substring("dialogue.otherside.mit.".length()).replace('.', '_'));
    }

    /** Client: shows Mit's lines (set by the client setup). */
    public static java.util.function.Consumer<Talk> clientTalk = t -> {
    };

    private MitQuest() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(Talk.TYPE, Talk.CODEC, (p, c) -> c.enqueueWork(() -> clientTalk.accept(p))));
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

    public static boolean beaten(Player player) {
        return data(player).getBoolean(BEATEN);
    }

    /** {@code player} was there when The Silhouette came apart. */
    public static void markBeaten(Player player) {
        data(player).putBoolean(BEATEN, true);
    }

    public static boolean gaveCastleKey(Player player) {
        return data(player).getBoolean(CASTLE_KEY);
    }

    public static boolean gaveAngelKey(Player player) {
        return data(player).getBoolean(ANGEL_KEY);
    }

    /** Where {@code player} is with Mit (what she would say now); does not change anything. */
    public static Stage stage(ServerPlayer player) {
        if (!gaveCastleKey(player)) {
            return Stage.HELLO;
        }
        if (!beaten(player)) {
            boolean lost = !StarAtlas.isOpen(player, StarAtlas.Place.VOID_CASTLE) && !has(player, OtherSide.ASTRAL_KEY.get());
            return lost ? Stage.AGAIN_CASTLE : Stage.WAITING;
        }
        if (!gaveAngelKey(player)) {
            return Stage.VICTORY;
        }
        boolean lost = !StarAtlas.isOpen(player, StarAtlas.Place.SKY_SANCTUARY) && !has(player, OtherSide.CELESTIAL_KEY.get());
        return lost ? Stage.AGAIN_ANGEL : Stage.CHAT;
    }

    private static boolean has(ServerPlayer player, Item item) {
        return player.getInventory().countItem(item) > 0;
    }

    /** {@code player} talks to {@code mit}: she says what she has to say and gives what she has to give. */
    public static Stage talk(ServerPlayer player, MitEntity mit) {
        Stage stage = stage(player);
        CompoundTag data = data(player);
        int variant = 0;
        switch (stage) {
            case HELLO, AGAIN_CASTLE -> {
                give(player, mit, new ItemStack(OtherSide.ASTRAL_KEY.get()));
                data.putBoolean(CASTLE_KEY, true);
            }
            case VICTORY, AGAIN_ANGEL -> {
                give(player, mit, new ItemStack(OtherSide.CELESTIAL_KEY.get()));
                data.putBoolean(ANGEL_KEY, true);
            }
            case CHAT -> {
                variant = data.getInt(CHAT) % CHATS;
                data.putInt(CHAT, variant + 1);
            }
            default -> {
            }
        }
        mit.startTalking(player);
        ServerLevel level = player.serverLevel();
        level.playSound(null, mit.getX(), mit.getY(), mit.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.5F, 1.4F); // (soft: her voice follows)
        if (player.connection != null && player.connection.hasChannel(Talk.TYPE)) {
            player.connection.send(new Talk(mit.getId(), stage.ordinal(), variant));
        }
        return stage;
    }

    private static void give(ServerPlayer player, MitEntity mit, ItemStack stack) {
        ServerLevel level = player.serverLevel();
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        level.sendParticles(WaterParticles.MIT_STAR.get(), mit.getX(), mit.getY() + 1.3D, mit.getZ(), 24, 0.3D, 0.4D, 0.3D, 0.03D); // (1.73.0: only her stars round her)
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0D, player.getZ(), 10, 0.3D, 0.5D, 0.3D, 0.0D);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    /** Server to client: Mit ({@code entity}) says the lines of {@code stage} (for small talk, line {@code variant}). */
    public record Talk(int entity, int stage, int variant) implements CustomPacketPayload {
        public static final Type<Talk> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "mit_talk"));
        public static final StreamCodec<FriendlyByteBuf, Talk> CODEC = CustomPacketPayload.codec(
                (p, buf) -> {
                    buf.writeVarInt(p.entity);
                    buf.writeVarInt(p.stage);
                    buf.writeVarInt(p.variant);
                }, buf -> new Talk(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        public Stage stageOf() {
            Stage[] all = Stage.values();
            return all[Math.floorMod(this.stage, all.length)];
        }

        /** The lang keys of the lines to show. */
        public java.util.List<String> lines() {
            Stage s = this.stageOf();
            java.util.List<String> out = new java.util.ArrayList<>();
            if (s == Stage.CHAT) {
                out.add("dialogue.otherside.mit.chat." + this.variant);
            } else {
                for (int i = 0; i < s.lines; i++) {
                    out.add("dialogue.otherside.mit." + s.key() + "." + i);
                }
            }
            return out;
        }

        @Override
        public Type<Talk> type() {
            return TYPE;
        }
    }
}
