package io.github.darkxwn.tecton.registry;

import io.github.darkxwn.tecton.item.DraftingCompassItem;
import io.github.darkxwn.tecton.item.GreeneryPouchItem;
import io.github.darkxwn.tecton.item.HardHatItem;
import io.github.darkxwn.tecton.item.MagnetItem;
import io.github.darkxwn.tecton.item.SpatulaItem;
import io.github.darkxwn.tecton.item.TapeMeasureItem;
import io.github.darkxwn.tecton.item.TrowelItem;
import io.github.darkxwn.tecton.item.WrenchItem;
import io.github.darkxwn.tecton.item.component.DraftingCompassData;
import io.github.darkxwn.tecton.item.component.GreeneryPouchData;
import io.github.darkxwn.tecton.item.component.TapeMeasureData;
import io.github.darkxwn.tecton.item.component.WrenchMode;
import io.github.darkxwn.tecton.platform.Services;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

public final class ModItems {
    private static final int COPPER_TOOL_DURABILITY = 320;
    private static final int IRON_TOOL_DURABILITY = 563;
    private static final int GOLD_TOOL_DURABILITY = 128;

    // Trowels
    public static final Supplier<TrowelItem> COPPER_TROWEL = registerTrowel("copper_trowel", ToolMaterial.COPPER, COPPER_TOOL_DURABILITY);
    public static final Supplier<TrowelItem> IRON_TROWEL = registerTrowel("iron_trowel", ToolMaterial.IRON, IRON_TOOL_DURABILITY);
    public static final Supplier<TrowelItem> GOLDEN_TROWEL = registerTrowel("golden_trowel", ToolMaterial.GOLD, GOLD_TOOL_DURABILITY);
    public static final Supplier<TrowelItem> DIAMOND_TROWEL = registerTrowel("diamond_trowel", ToolMaterial.DIAMOND, ToolMaterial.DIAMOND.durability());
    public static final Supplier<TrowelItem> NETHERITE_TROWEL = registerTrowel("netherite_trowel", ToolMaterial.NETHERITE, ToolMaterial.NETHERITE.durability());

    // Spatulas
    public static final Supplier<SpatulaItem> COPPER_SPATULA = registerSpatula("copper_spatula", ToolMaterial.COPPER, COPPER_TOOL_DURABILITY);
    public static final Supplier<SpatulaItem> IRON_SPATULA = registerSpatula("iron_spatula", ToolMaterial.IRON, IRON_TOOL_DURABILITY);
    public static final Supplier<SpatulaItem> GOLDEN_SPATULA = registerSpatula("golden_spatula", ToolMaterial.GOLD, GOLD_TOOL_DURABILITY);
    public static final Supplier<SpatulaItem> DIAMOND_SPATULA = registerSpatula("diamond_spatula", ToolMaterial.DIAMOND, ToolMaterial.DIAMOND.durability());
    public static final Supplier<SpatulaItem> NETHERITE_SPATULA = registerSpatula("netherite_spatula", ToolMaterial.NETHERITE, ToolMaterial.NETHERITE.durability());

    // Utility Tools
    public static final Supplier<TapeMeasureItem> TAPE_MEASURE = Services.PLATFORM.registerItem(
            "tape_measure",
            props -> new TapeMeasureItem(
                    props.component(ModDataComponents.TAPE_MEASURE_DATA.get(), TapeMeasureData.DEFAULT)
            ),
            new Item.Properties()
    );

    public static final Supplier<MagnetItem> MAGNET = Services.PLATFORM.registerItem(
            "magnet",
            props -> new MagnetItem(
                    props.component(ModDataComponents.MAGNET_ENABLED.get(), Boolean.FALSE)
            ),
            new Item.Properties()
    );

    public static final Supplier<HardHatItem> HARD_HAT = Services.PLATFORM.registerItem(
            "hard_hat",
            HardHatItem::new,
            new Item.Properties()
    );

    public static final Supplier<WrenchItem> WRENCH = Services.PLATFORM.registerItem(
            "wrench",
            props -> new WrenchItem(
                    props.component(ModDataComponents.WRENCH_MODE.get(), WrenchMode.ROTATE)
            ),
            new Item.Properties()
    );

    public static final Supplier<DraftingCompassItem> DRAFTING_COMPASS = Services.PLATFORM.registerItem(
            "drafting_compass",
            props -> new DraftingCompassItem(
                    props.component(ModDataComponents.DRAFTING_COMPASS_DATA.get(), DraftingCompassData.DEFAULT)
            ),
            new Item.Properties()
    );

    public static final Supplier<GreeneryPouchItem> GREENERY_POUCH = Services.PLATFORM.registerItem(
            "greenery_pouch",
            props -> new GreeneryPouchItem(
                    props.component(ModDataComponents.GREENERY_POUCH_DATA.get(), GreeneryPouchData.DEFAULT)
            ),
            new Item.Properties()
    );

    private ModItems() {
    }

    private static Supplier<TrowelItem> registerTrowel(String name, ToolMaterial material, int durability) {
        return Services.PLATFORM.registerItem(
                name,
                props -> new TrowelItem(material, durability, props),
                new Item.Properties()
        );
    }

    private static Supplier<SpatulaItem> registerSpatula(String name, ToolMaterial material, int durability) {
        return Services.PLATFORM.registerItem(
                name,
                props -> new SpatulaItem(material, durability, props),
                new Item.Properties()
        );
    }

    public static List<Supplier<TrowelItem>> trowels() {
        return List.of(COPPER_TROWEL, IRON_TROWEL, GOLDEN_TROWEL, DIAMOND_TROWEL, NETHERITE_TROWEL);
    }

    public static List<Supplier<SpatulaItem>> spatulas() {
        return List.of(COPPER_SPATULA, IRON_SPATULA, GOLDEN_SPATULA, DIAMOND_SPATULA, NETHERITE_SPATULA);
    }

    public static List<Supplier<? extends Item>> allItems() {
        return List.of(
                COPPER_TROWEL, IRON_TROWEL, GOLDEN_TROWEL, DIAMOND_TROWEL, NETHERITE_TROWEL,
                COPPER_SPATULA, IRON_SPATULA, GOLDEN_SPATULA, DIAMOND_SPATULA, NETHERITE_SPATULA,
                TAPE_MEASURE, MAGNET, HARD_HAT, WRENCH, DRAFTING_COMPASS, GREENERY_POUCH
        );
    }

    public static void init() {
        // Ensures static item registration executes during mod initialization.
    }
}
