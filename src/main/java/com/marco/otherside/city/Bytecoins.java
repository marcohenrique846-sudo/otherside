package com.marco.otherside.city;

import com.marco.otherside.OtherSide;
import com.marco.otherside.entity.PlazaMerchantEntity;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.Codec;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 1.83.0: Bytecoins (BC), the money of the retro-future city: a number each player carries (kept through death), shown in
 * the F6 screen. Scrap, found all over the worlds, is traded for them at the city's scrapper; its shops take only BC.
 */
public final class Bytecoins {

    /** What one piece of scrap is worth. */
    public static final int PER_SCRAP = 5;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<Integer>> BALANCE = ATTACHMENTS.register("bytecoins",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    /** A thing a shop sells for BC. */
    public record Ware(Supplier<ItemStack> stack, int price) {
    }

    /** Client: the balance the server told. */
    public static int clientBalance;
    public static Consumer<Open> clientOpen = p -> {
    };

    /** What each of the city's shops sells (the scrapper buys scrap instead). */
    public static List<Ware> wares(PlazaMerchantEntity.Shop shop) {
        return switch (shop) {
            case ARMORY -> List.of(
                    new Ware(() -> new ItemStack(OtherSide.ENERGY_CELL.get(), 16), 20),
                    new Ware(() -> new ItemStack(OtherSide.PULSE_PISTOL.get()), 150),
                    new Ware(() -> new ItemStack(OtherSide.SCATTER_BLASTER.get()), 320),
                    new Ware(() -> new ItemStack(OtherSide.PLASMA_RIFLE.get()), 600));
            case CLINIC -> List.of(
                    new Ware(() -> new ItemStack(OtherSide.SCANNER_EYE.get()), 800),
                    new Ware(() -> new ItemStack(OtherSide.REBIRTH_CORE.get()), 3000));
            default -> List.of();
        };
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    public record Sync(int balance) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("bytecoins"));
        public static final StreamCodec<FriendlyByteBuf, Sync> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.balance),
                b -> new Sync(b.readVarInt()));

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    public record Open(int shop, int balance) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(id("city_shop"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = CustomPacketPayload.codec((p, b) -> {
            b.writeVarInt(p.shop);
            b.writeVarInt(p.balance);
        }, b -> new Open(b.readVarInt(), b.readVarInt()));

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Client to server: buy ware {@code index} of the shop; at the scrapper, sell {@code index} scrap (0: all). */
    public record Deal(int shop, int index) implements CustomPacketPayload {
        public static final Type<Deal> TYPE = new Type<>(id("city_deal"));
        public static final StreamCodec<FriendlyByteBuf, Deal> CODEC = CustomPacketPayload.codec((p, b) -> {
            b.writeVarInt(p.shop);
            b.writeVarInt(p.index);
        }, b -> new Deal(b.readVarInt(), b.readVarInt()));

        @Override
        public Type<Deal> type() {
            return TYPE;
        }
    }

    private Bytecoins() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, c) -> clientBalance = p.balance);
            registrar.playToClient(Open.TYPE, Open.CODEC, (p, c) -> clientOpen.accept(p));
            registrar.playToServer(Deal.TYPE, Deal.CODEC, (p, c) -> {
                if (c.player() instanceof ServerPlayer player) {
                    PlazaMerchantEntity.Shop shop = PlazaMerchantEntity.Shop.of(p.shop);
                    if (!player.level().getEntitiesOfClass(PlazaMerchantEntity.class, player.getBoundingBox().inflate(8.0D), m -> m.shop() == shop).isEmpty()) {
                        deal(player, shop, p.index);
                    }
                }
            });
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> sync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> sync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> sync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(Bytecoins::onDrops);
        NeoForge.EVENT_BUS.addListener(Bytecoins::onBreak);
        NeoForge.EVENT_BUS.addListener(Bytecoins::onLootTable);
    }

    public static int balance(Player player) {
        return player.getData(BALANCE);
    }

    public static void set(ServerPlayer player, int amount) {
        player.setData(BALANCE, Math.max(0, amount));
        sync(player);
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer sp && sp.connection != null && sp.connection.hasChannel(Sync.TYPE)) {
            PacketDistributor.sendToPlayer(sp, new Sync(balance(sp)));
        }
    }

    /** Opens a city shop's window. */
    public static void open(ServerPlayer player, PlazaMerchantEntity.Shop shop) {
        if (player.connection != null && player.connection.hasChannel(Open.TYPE)) {
            PacketDistributor.sendToPlayer(player, new Open(shop.ordinal(), balance(player)));
        }
    }

    /** Buys a ware, or sells scrap to the scrapper. Returns whether anything changed hands. */
    public static boolean deal(ServerPlayer player, PlazaMerchantEntity.Shop shop, int index) {
        if (shop == PlazaMerchantEntity.Shop.SCRAPPER) {
            int have = player.getInventory().countItem(OtherSide.SCRAP.get());
            int sell = index <= 0 ? have : Math.min(index, have);
            if (sell <= 0) {
                return refuse(player, "message.otherside.no_scrap");
            }
            player.getInventory().clearOrCountMatchingItems(s -> s.is(OtherSide.SCRAP.get()), sell, player.inventoryMenu.getCraftSlots());
            set(player, balance(player) + sell * PER_SCRAP);
        } else {
            List<Ware> wares = wares(shop);
            if (index < 0 || index >= wares.size()) {
                return false;
            }
            Ware ware = wares.get(index);
            if (balance(player) < ware.price) {
                return refuse(player, "message.otherside.no_bytecoins");
            }
            ItemStack stack = ware.stack.get();
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
            set(player, balance(player) - ware.price);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.8F, 1.6F);
        return true;
    }

    private static boolean refuse(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.5F, 0.6F);
        return false;
    }

    // --- where scrap comes from: monsters, the ground dug anywhere, and chests ---------------------------------------

    private static void onDrops(LivingDropsEvent event) {
        var mob = event.getEntity();
        if (mob instanceof Enemy && mob.getRandom().nextFloat() < 0.25F) {
            event.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(),
                    new ItemStack(OtherSide.SCRAP.get(), 1 + mob.getRandom().nextInt(2))));
        }
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof Level level && !level.isClientSide && !event.getPlayer().isCreative()
                && natural(event.getState()) && level.random.nextFloat() < 0.01F) {
            Block.popResource(level, event.getPos(), new ItemStack(OtherSide.SCRAP.get()));
        }
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) || state.is(BlockTags.DIRT) || state.is(BlockTags.SAND)
                || state.is(Blocks.END_STONE) || state.is(Blocks.GRAVEL);
    }

    private static void onLootTable(LootTableLoadEvent event) {
        if (event.getName().getPath().startsWith("chests/")) {
            event.getTable().addPool(LootPool.lootPool().name("otherside_scrap")
                    .when(LootItemRandomChanceCondition.randomChance(0.6F))
                    .add(LootItem.lootTableItem(OtherSide.SCRAP.get()).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 4.0F))))
                    .build());
        }
    }

    /** {@code /ots bc add|set <amount> [targets]} (operators). */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("bc").requires(s -> s.hasPermission(2)).then(sub("add", true)).then(sub("set", false));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> sub(String name, boolean add) {
        return Commands.literal(name).then(Commands.argument("amount", IntegerArgumentType.integer(add ? -1000000 : 0, 1000000))
                .executes(c -> give(c.getSource(), List.of(c.getSource().getPlayerOrException()), IntegerArgumentType.getInteger(c, "amount"), add))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(c -> give(c.getSource(), EntityArgument.getPlayers(c, "targets"), IntegerArgumentType.getInteger(c, "amount"), add))));
    }

    private static int give(CommandSourceStack source, Collection<ServerPlayer> players, int amount, boolean add) {
        for (ServerPlayer player : players) {
            set(player, add ? balance(player) + amount : amount);
            source.sendSuccess(() -> Component.translatable("commands.otherside.bc", player.getDisplayName(), balance(player)), true);
        }
        return players.size();
    }
}
