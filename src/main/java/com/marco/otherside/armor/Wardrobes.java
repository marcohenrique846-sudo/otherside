package com.marco.otherside.armor;

import com.marco.otherside.OtherSide;
import com.marco.otherside.world.Senders;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The wardrobe (1.41.0), in a panel to the right of the inventory:
 * <ul>
 *   <li><b>sub-armor:</b> a light armor worn under the real one on each part (the {@code otherside:sub_armor} items:
 *       leather, chainmail and the {@link SubArmor} sets). It adds {@link #SUB_SHARE} of its protection to the armor's,
 *       wears out with the blows taken, and is drawn just under the armor;</li>
 *   <li><b>cosmetic armor</b> (as the Cosmetic Armor mods do): a piece in a cosmetic slot is what everyone sees on that
 *       part, while the real armor keeps protecting. Each part can also show the real armor, or nothing at all.</li>
 * </ul>
 * What is in it drops on death like the inventory (kept with keepInventory).
 */
public final class Wardrobes {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, OtherSide.MODID);
    public static final Supplier<AttachmentType<Wardrobe>> DATA = ATTACHMENTS.register("wardrobe",
            () -> AttachmentType.serializable(Wardrobe::new).copyOnDeath().build());
    public static final TagKey<Item> SUB_ARMOR = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, "sub_armor"));
    /** The share of a sub-armor's protection that counts under the armor. */
    public static final float SUB_SHARE = 0.6F;
    private static final List<Holder<Attribute>> PROTECTION = List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.KNOCKBACK_RESISTANCE);

    public static Consumer<Sync> clientSync = p -> {
    };

    private Wardrobes() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(OtherSide.MODID, path);
    }

    /** Server to clients: a player's wardrobe (sub-armor and cosmetic pieces) and how each part is shown. */
    public record Sync(int entityId, List<ItemStack> items, int modes) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(id("wardrobe_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sync::entityId,
                ItemStack.OPTIONAL_LIST_STREAM_CODEC, Sync::items,
                ByteBufCodecs.VAR_INT, Sync::modes,
                Sync::new);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** Client to server: clicked wardrobe slot {@code slot} (quick: shift-click, back to the inventory). */
    public record Click(int slot, boolean quick) implements CustomPacketPayload {
        public static final Type<Click> TYPE = new Type<>(id("wardrobe_click"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Click> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Click::slot, ByteBufCodecs.BOOL, Click::quick, Click::new);

        @Override
        public Type<Click> type() {
            return TYPE;
        }
    }

    /** Client to server, creative inventory only: the slot's new content. */
    public record CreativeSet(int slot, ItemStack stack) implements CustomPacketPayload {
        public static final Type<CreativeSet> TYPE = new Type<>(id("wardrobe_creative_set"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CreativeSet> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, CreativeSet::slot, ItemStack.OPTIONAL_STREAM_CODEC, CreativeSet::stack, CreativeSet::new);

        @Override
        public Type<CreativeSet> type() {
            return TYPE;
        }
    }

    /** Client to server: how part {@code row} (0 head .. 3 feet) is shown ({@link Wardrobe#COSMETIC}, REAL, HIDDEN). */
    public record Mode(int row, int mode) implements CustomPacketPayload {
        public static final Type<Mode> TYPE = new Type<>(id("wardrobe_mode"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Mode> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Mode::row, ByteBufCodecs.VAR_INT, Mode::mode, Mode::new);

        @Override
        public Type<Mode> type() {
            return TYPE;
        }
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        SubArmor.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Sync.TYPE, Sync.CODEC, (p, c) -> clientSync.accept(p));
            registrar.playToServer(Click.TYPE, Click.CODEC, Wardrobes::handleClick);
            registrar.playToServer(CreativeSet.TYPE, CreativeSet.CODEC, Wardrobes::handleCreativeSet);
            registrar.playToServer(Mode.TYPE, Mode.CODEC, Wardrobes::handleMode);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(Wardrobes::onDamage);
        NeoForge.EVENT_BUS.addListener(Wardrobes::onDrops);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> resync(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof Player target && e.getEntity() instanceof ServerPlayer watcher) {
                Senders.send(watcher, sync(target));
            }
        });
    }

    public static Wardrobe of(Player player) {
        return player.getData(DATA);
    }

    /** Whether {@code stack} goes in the sub-armor slot of {@code slot}: a sub-armor item for that part. */
    public static boolean fitsSub(EquipmentSlot slot, ItemStack stack) {
        return stack.is(SUB_ARMOR) && stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot;
    }

    /** Whether {@code stack} goes in the cosmetic slot of {@code slot}: armor for that part (the head also takes heads and pumpkins). */
    public static boolean fitsCosmetic(EquipmentSlot slot, ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armor) {
            return armor.getEquipmentSlot() == slot;
        }
        Equipable equipable = Equipable.get(stack);
        return slot == EquipmentSlot.HEAD && equipable != null && equipable.getEquipmentSlot() == EquipmentSlot.HEAD;
    }

    static void tick(ServerPlayer player) {
        Wardrobe wardrobe = of(player);
        if (player.tickCount % 10 == 0) {
            apply(player, wardrobe);
        }
        boolean same = wardrobe.sentModes == wardrobe.packedModes();
        for (int i = 0; i < Wardrobe.SLOTS && same; i++) {
            same = wardrobe.sent[i] != null && ItemStack.matches(wardrobe.sent[i], wardrobe.getStackInSlot(i));
        }
        if (!same) {
            for (int i = 0; i < Wardrobe.SLOTS; i++) {
                wardrobe.sent[i] = wardrobe.getStackInSlot(i).copy();
            }
            wardrobe.sentModes = wardrobe.packedModes();
            apply(player, wardrobe);
            Senders.broadcast(player, sync(player));
        }
    }

    static Sync sync(Player player) {
        Wardrobe wardrobe = of(player);
        List<ItemStack> items = new ArrayList<>(Wardrobe.SLOTS);
        for (int i = 0; i < Wardrobe.SLOTS; i++) {
            items.add(wardrobe.getStackInSlot(i).copy());
        }
        return new Sync(player.getId(), items, wardrobe.packedModes());
    }

    private static void resync(Player player) {
        Wardrobe wardrobe = of(player);
        Arrays.fill(wardrobe.sent, null);
        wardrobe.sentModes = -1;
    }

    /** The sub-armors' protection: {@link #SUB_SHARE} of each piece's armor, toughness and knockback resistance. */
    public static void apply(Player player, Wardrobe wardrobe) {
        for (EquipmentSlot slot : Wardrobe.PARTS) {
            ItemStack sub = wardrobe.sub(slot);
            for (Holder<Attribute> attribute : PROTECTION) {
                double[] sum = {0.0D};
                if (!sub.isEmpty()) {
                    sub.forEachModifier(slot, (attr, modifier) -> {
                        if (attr.equals(attribute) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                            sum[0] += modifier.amount();
                        }
                    });
                }
                AttributeInstance instance = player.getAttribute(attribute);
                if (instance == null) {
                    continue;
                }
                ResourceLocation id = id("sub_armor/" + slot.getName() + "/" + attribute.unwrapKey().map(k -> k.location().getPath()).orElse("x"));
                double amount = sum[0] * SUB_SHARE;
                if (amount == 0.0D) {
                    instance.removeModifier(id);
                } else {
                    AttributeModifier now = instance.getModifier(id);
                    if (now == null || now.amount() != amount) {
                        instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
                    }
                }
            }
        }
    }

    /** Taking a blow wears out the sub-armor too (as the armor wears out). */
    private static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F
                || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            return;
        }
        Wardrobe wardrobe = of(player);
        int wear = Math.max(1, (int) (event.getOriginalDamage() / 4.0F));
        for (int row = 0; row < Wardrobe.PARTS.length; row++) {
            ItemStack sub = wardrobe.getStackInSlot(Wardrobe.subSlot(row));
            if (!sub.isEmpty() && sub.isDamageableItem()) {
                ItemStack worn = sub.copy();
                worn.hurtAndBreak(wear, player.serverLevel(), player, item -> {
                });
                wardrobe.setStackInSlot(Wardrobe.subSlot(row), worn.isEmpty() ? ItemStack.EMPTY : worn);
            }
        }
    }

    private static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        Wardrobe wardrobe = of(player);
        for (int i = 0; i < Wardrobe.SLOTS; i++) {
            ItemStack stack = wardrobe.getStackInSlot(i);
            if (!stack.isEmpty()) {
                ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getEyeY() - 0.3D, player.getZ(), stack.copy());
                drop.setPickUpDelay(40);
                event.getDrops().add(drop);
                wardrobe.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    private static void handleClick(Click payload, IPayloadContext context) {
        Player player = context.player();
        AbstractContainerMenu menu = player.containerMenu;
        if (menu != player.inventoryMenu || player.isSpectator()) {
            return;
        }
        if (of(player).click(payload.slot(), payload.quick(), player, menu.getCarried(), menu::setCarried)) {
            menu.broadcastChanges();
        }
    }

    private static void handleCreativeSet(CreativeSet payload, IPayloadContext context) {
        Player player = context.player();
        int slot = payload.slot();
        ItemStack stack = payload.stack();
        Wardrobe wardrobe = of(player);
        if (!player.isCreative() || slot < 0 || slot >= Wardrobe.SLOTS || !stack.isEmpty() && !wardrobe.isItemValid(slot, stack)) {
            return;
        }
        wardrobe.setStackInSlot(slot, stack.copyWithCount(Math.min(1, stack.getCount())));
    }

    private static void handleMode(Mode payload, IPayloadContext context) {
        of(context.player()).setMode(payload.row(), payload.mode());
    }
}
