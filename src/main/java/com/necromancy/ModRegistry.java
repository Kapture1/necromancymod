package com.necromancy;

import com.necromancy.block.AltarBlock;
import com.necromancy.block.AltarBlockEntity;
import com.necromancy.entity.MinionEntity;
import com.necromancy.entity.MinionVex;
import net.minecraft.world.entity.monster.Vex;
import com.necromancy.item.BodyPartItem;
import com.necromancy.menu.AltarMenu;
import com.necromancy.menu.MinionMenu;
import com.necromancy.item.GrimoireItem;
import com.necromancy.item.HintItem;
import com.necromancy.item.ScytheItem;
import com.necromancy.item.StaffItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Necromancy.MODID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Necromancy.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Necromancy.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Necromancy.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Necromancy.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Necromancy.MODID);

    public static final Map<PartKind, RegistryObject<BodyPartItem>> PARTS = new EnumMap<>(PartKind.class);

    static {
        for (PartKind kind : PartKind.values()) {
            PARTS.put(kind, ITEMS.register(kind.id(), () -> new BodyPartItem(kind)));
        }
    }

    public static final RegistryObject<Item> BLOOD_FLASK =
            ITEMS.register("blood_flask", () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> STAFF = ITEMS.register("necro_staff", StaffItem::new);
    public static final RegistryObject<Item> SCYTHE = ITEMS.register("soul_scythe", ScytheItem::new);
    public static final RegistryObject<Item> GRIMOIRE = ITEMS.register("grimoire", GrimoireItem::new);
    public static final RegistryObject<Item> SOUL =
            ITEMS.register("soul", () -> new HintItem("tooltip.necromancy.soul", new Item.Properties()));

    public static final RegistryObject<Block> ALTAR = BLOCKS.register("altar", () -> new AltarBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5F, 6.0F)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops().noOcclusion().lightLevel(state -> 9)));

    public static final RegistryObject<Item> ALTAR_ITEM =
            ITEMS.register("altar", () -> new BlockItem(ALTAR.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<AltarBlockEntity>> ALTAR_ENTITY = BLOCK_ENTITIES.register("altar",
            () -> BlockEntityType.Builder.of(AltarBlockEntity::new, ALTAR.get()).build(null));

    public static final RegistryObject<MenuType<AltarMenu>> ALTAR_MENU = MENUS.register("altar",
            () -> IForgeMenuType.create((id, inventory, data) -> new AltarMenu(id, inventory, data.readBlockPos())));

    public static final RegistryObject<MenuType<MinionMenu>> MINION_MENU = MENUS.register("minion",
            () -> IForgeMenuType.create((id, inventory, data) -> new MinionMenu(id, inventory, data.readVarInt())));

    public static final RegistryObject<EntityType<MinionEntity>> MINION = ENTITIES.register("minion",
            () -> EntityType.Builder.of(MinionEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("minion"));

    public static final RegistryObject<EntityType<MinionVex>> MINION_VEX = ENTITIES.register("minion_vex",
            () -> EntityType.Builder.<MinionVex>of(MinionVex::new, MobCategory.MONSTER)
                    .sized(0.4F, 0.8F).fireImmune().clientTrackingRange(8).build("minion_vex"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.necromancy"))
            .icon(() -> new ItemStack(ALTAR_ITEM.get()))
            .displayItems((params, output) -> {
                output.accept(ALTAR_ITEM.get());
                output.accept(BLOOD_FLASK.get());
                output.accept(STAFF.get());
                output.accept(SCYTHE.get());
                output.accept(SOUL.get());
                output.accept(GRIMOIRE.get());
                Anatomy.all().forEach((mob, kinds) -> {
                    for (PartKind kind : kinds) output.accept(PARTS.get(kind).get().of(MobStats.type(mob)));
                });
            })
            .build());

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
    }

    static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(MINION.get(), MinionEntity.createAttributes().build());
        event.put(MINION_VEX.get(), Vex.createAttributes().build());
    }

    private ModRegistry() {}
}
