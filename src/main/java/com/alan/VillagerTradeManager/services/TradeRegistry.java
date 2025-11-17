package com.alan.VillagerTradeManager.services;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionData;
import org.bukkit.potion.PotionType;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;


public class TradeRegistry {

    
    private static final Map<String, WeakReference<TradeDefinition>> TRADE_REGISTRY = new ConcurrentHashMap<>();
    private static final Map<String, List<String>> PROFESSION_TRADES = new ConcurrentHashMap<>();

    
    public static final String ARMORER = "armorer";
    public static final String BUTCHER = "butcher";
    public static final String CARTOGRAPHER = "cartographer";
    public static final String CLERIC = "cleric";
    public static final String FARMER = "farmer";
    public static final String FISHERMAN = "fisherman";
    public static final String FLETCHER = "fletcher";
    public static final String LEATHERWORKER = "leatherworker";
    public static final String LIBRARIAN = "librarian";
    public static final String MASON = "mason";
    public static final String SHEPHERD = "shepherd";
    public static final String TOOLSMITH = "toolsmith";
    public static final String WEAPONSMITH = "weaponsmith";

    static {
        initializeTradeRegistry();
    }

    
    private static void initializeTradeRegistry() {
        
        registerArmorTrades();

        
        registerButcherTrades();

        
        registerCartographerTrades();

        
        registerClericTrades();

        
        registerFarmerTrades();

        
        registerFishermanTrades();

        
        registerFletcherTrades();

        
        registerLeatherworkerTrades();

        
        registerLibrarianTrades();

        
        registerMasonTrades();

        
        registerShepherdTrades();

        
        registerToolsmithTrades();

        
        registerWeaponsmithTrades();
    }

    private static void registerArmorTrades() {
        List<String> armorerTrades = new ArrayList<>();

        
        armorerTrades.add(registerTrade(ARMORER, 1, Material.COAL, 15, Material.EMERALD, 1));
        armorerTrades.add(registerTrade(ARMORER, 1, Material.IRON_INGOT, 5, Material.EMERALD, 1));
        armorerTrades.add(registerTrade(ARMORER, 1, Material.LAPIS_LAZULI, 1, Material.EMERALD, 1));

        
        armorerTrades.add(registerTrade(ARMORER, 2, Material.EMERALD, 4, Material.IRON_BOOTS, 1));
        armorerTrades.add(registerTrade(ARMORER, 2, Material.EMERALD, 5, Material.IRON_HELMET, 1));
        armorerTrades.add(registerTrade(ARMORER, 2, Material.EMERALD, 4, Material.IRON_LEGGINGS, 1));
        armorerTrades.add(registerTrade(ARMORER, 2, Material.EMERALD, 7, Material.IRON_CHESTPLATE, 1));

        
        armorerTrades.add(registerTrade(ARMORER, 3, Material.EMERALD, 1, Material.BELL, 1));
        armorerTrades.add(registerTrade(ARMORER, 3, Material.EMERALD, 5, Material.CHAINMAIL_HELMET, 1));
        armorerTrades.add(registerTrade(ARMORER, 3, Material.EMERALD, 4, Material.CHAINMAIL_CHESTPLATE, 1));

        
        armorerTrades.add(registerTrade(ARMORER, 4, Material.EMERALD, 1, Material.SHIELD, 1));
        armorerTrades.add(registerTrade(ARMORER, 4, Material.EMERALD, 3, Material.CHAINMAIL_LEGGINGS, 1));
        armorerTrades.add(registerTrade(ARMORER, 4, Material.EMERALD, 1, Material.CHAINMAIL_BOOTS, 1));

        
        armorerTrades.add(registerTrade(ARMORER, 5, Material.EMERALD, 30, Material.DIAMOND_LEGGINGS, 1));
        armorerTrades.add(registerTrade(ARMORER, 5, Material.EMERALD, 13, Material.DIAMOND_BOOTS, 1));

        PROFESSION_TRADES.put(ARMORER, armorerTrades);
    }

    private static void registerButcherTrades() {
        List<String> butcherTrades = new ArrayList<>();

        
        butcherTrades.add(registerTrade(BUTCHER, 1, Material.CHICKEN, 14, Material.EMERALD, 1));
        butcherTrades.add(registerTrade(BUTCHER, 1, Material.PORKCHOP, 7, Material.EMERALD, 1));
        butcherTrades.add(registerTrade(BUTCHER, 1, Material.RABBIT, 4, Material.EMERALD, 1));
        butcherTrades.add(registerTrade(BUTCHER, 1, Material.COAL, 15, Material.EMERALD, 1));

        
        butcherTrades.add(registerTrade(BUTCHER, 2, Material.EMERALD, 1, Material.COOKED_CHICKEN, 8));
        butcherTrades.add(registerTrade(BUTCHER, 2, Material.EMERALD, 1, Material.COOKED_PORKCHOP, 5));
        butcherTrades.add(registerTrade(BUTCHER, 2, Material.EMERALD, 2, Material.COOKED_RABBIT, 1));

        
        butcherTrades.add(registerTrade(BUTCHER, 3, Material.COAL, 15, Material.EMERALD, 1));
        butcherTrades.add(registerTrade(BUTCHER, 3, Material.EMERALD, 1, Material.RABBIT_STEW, 1));

        
        butcherTrades.add(registerTrade(BUTCHER, 4, Material.EMERALD, 1, Material.COOKED_BEEF, 6));
        butcherTrades.add(registerTrade(BUTCHER, 4, Material.EMERALD, 1, Material.COOKED_MUTTON, 6));

        
        butcherTrades.add(registerTrade(BUTCHER, 5, Material.NETHER_WART, 1, Material.EMERALD, 1));

        PROFESSION_TRADES.put(BUTCHER, butcherTrades);
    }

    private static void registerCartographerTrades() {
        List<String> cartographerTrades = new ArrayList<>();

        
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 1, Material.PAPER, 24, Material.EMERALD, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 1, Material.COMPASS, 1, Material.EMERALD, 1));

        
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 2, Material.EMERALD, 7, Material.MAP, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 2, Material.EMERALD, 1, Material.FILLED_MAP, 1));

        
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 3, Material.EMERALD, 1, Material.FILLED_MAP, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 3, Material.EMERALD, 1, Material.FILLED_MAP, 1));

        
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 4, Material.EMERALD, 14, Material.ITEM_FRAME, 1));

        
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.WHITE_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.BLUE_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.LIGHT_BLUE_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.RED_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.PINK_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.GREEN_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.LIME_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.GRAY_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.BLACK_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.PURPLE_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.MAGENTA_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.CYAN_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.BROWN_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.ORANGE_BANNER, 1));
        cartographerTrades.add(registerTrade(CARTOGRAPHER, 5, Material.EMERALD, 8, Material.YELLOW_BANNER, 1));

        PROFESSION_TRADES.put(CARTOGRAPHER, cartographerTrades);
    }

    private static void registerClericTrades() {
        List<String> clericTrades = new ArrayList<>();

        
        clericTrades.add(registerTrade(CLERIC, 1, Material.ROTTEN_FLESH, 32, Material.EMERALD, 1));
        clericTrades.add(registerTrade(CLERIC, 1, Material.GOLD_INGOT, 3, Material.EMERALD, 1));

        
        clericTrades.add(registerTrade(CLERIC, 2, Material.EMERALD, 2, Material.REDSTONE, 1));
        clericTrades.add(registerTrade(CLERIC, 2, Material.EMERALD, 1, Material.LAPIS_LAZULI, 1));

        
        clericTrades.add(registerTrade(CLERIC, 3, Material.EMERALD, 4, Material.GLOWSTONE, 1));
        clericTrades.add(registerTrade(CLERIC, 3, Material.EMERALD, 1, Material.ENDER_PEARL, 1));

        
        clericTrades.add(registerTrade(CLERIC, 4, Material.EMERALD, 5, Material.EXPERIENCE_BOTTLE, 1));
        clericTrades.add(registerTrade(CLERIC, 4, Material.EMERALD, 1, Material.NETHER_WART, 1));

        
        clericTrades.add(registerTrade(CLERIC, 5, Material.EMERALD, 20, Material.BLAZE_ROD, 1));

        PROFESSION_TRADES.put(CLERIC, clericTrades);
    }

    private static void registerFarmerTrades() {
        List<String> farmerTrades = new ArrayList<>();

        
        farmerTrades.add(registerTrade(FARMER, 1, Material.WHEAT, 20, Material.EMERALD, 1));
        farmerTrades.add(registerTrade(FARMER, 1, Material.POTATO, 26, Material.EMERALD, 1));
        farmerTrades.add(registerTrade(FARMER, 1, Material.CARROT, 22, Material.EMERALD, 1));
        farmerTrades.add(registerTrade(FARMER, 1, Material.BEETROOT, 15, Material.EMERALD, 1));

        
        farmerTrades.add(registerTrade(FARMER, 2, Material.EMERALD, 1, Material.BREAD, 6));
        farmerTrades.add(registerTrade(FARMER, 2, Material.EMERALD, 1, Material.PUMPKIN, 6));
        farmerTrades.add(registerTrade(FARMER, 2, Material.EMERALD, 1, Material.MELON, 4));

        
        farmerTrades.add(registerTrade(FARMER, 3, Material.EMERALD, 1, Material.APPLE, 4));
        farmerTrades.add(registerTrade(FARMER, 3, Material.EMERALD, 1, Material.COOKIE, 18));

        
        farmerTrades.add(registerTrade(FARMER, 4, Material.EMERALD, 3, Material.CAKE, 1));
        farmerTrades.add(registerTrade(FARMER, 4, Material.EMERALD, 1, Material.GOLDEN_CARROT, 3));
        farmerTrades.add(registerTrade(FARMER, 4, Material.EMERALD, 1, Material.GLISTERING_MELON_SLICE, 3));

        
        farmerTrades.add(registerTrade(FARMER, 5, Material.EMERALD, 1, Material.SUSPICIOUS_STEW, 1));

        PROFESSION_TRADES.put(FARMER, farmerTrades);
    }

    private static void registerFishermanTrades() {
        List<String> fishermanTrades = new ArrayList<>();

        
        fishermanTrades.add(registerTrade(FISHERMAN, 1, Material.STRING, 20, Material.EMERALD, 1));
        fishermanTrades.add(registerTrade(FISHERMAN, 1, Material.COAL, 10, Material.EMERALD, 1));

        
        fishermanTrades.add(registerTrade(FISHERMAN, 2, Material.EMERALD, 6, Material.CAMPFIRE, 1));
        fishermanTrades.add(registerTrade(FISHERMAN, 2, Material.EMERALD, 1, Material.FISHING_ROD, 1));

        
        fishermanTrades.add(registerTrade(FISHERMAN, 3, Material.EMERALD, 20, Material.COD_BUCKET, 1));
        fishermanTrades.add(registerTrade(FISHERMAN, 3, Material.EMERALD, 10, Material.SALMON_BUCKET, 1));

        
        fishermanTrades.add(registerTrade(FISHERMAN, 4, Material.EMERALD, 1, Material.TROPICAL_FISH_BUCKET, 1));

        
        fishermanTrades.add(registerTrade(FISHERMAN, 5, Material.EMERALD, 1, Material.PUFFERFISH_BUCKET, 1));

        PROFESSION_TRADES.put(FISHERMAN, fishermanTrades);
    }

    private static void registerFletcherTrades() {
        List<String> fletcherTrades = new ArrayList<>();

        
        fletcherTrades.add(registerTrade(FLETCHER, 1, Material.STICK, 32, Material.EMERALD, 1));
        fletcherTrades.add(registerTrade(FLETCHER, 1, Material.STRING, 1, Material.EMERALD, 1));

        
        fletcherTrades.add(registerTrade(FLETCHER, 2, Material.EMERALD, 2, Material.ARROW, 16));
        fletcherTrades.add(registerTrade(FLETCHER, 2, Material.EMERALD, 1, Material.BOW, 1));

        
        fletcherTrades.add(registerTrade(FLETCHER, 3, Material.EMERALD, 13, Material.CROSSBOW, 1));
        fletcherTrades.add(registerTrade(FLETCHER, 3, Material.EMERALD, 2, Material.ARROW, 16));

        
        fletcherTrades.add(registerTrade(FLETCHER, 4, Material.EMERALD, 2, Material.TRIDENT, 1));

        
        fletcherTrades.add(registerTrade(FLETCHER, 5, Material.EMERALD, 2, Material.NAUTILUS_SHELL, 1));

        PROFESSION_TRADES.put(FLETCHER, fletcherTrades);
    }

    private static void registerLeatherworkerTrades() {
        List<String> leatherworkerTrades = new ArrayList<>();

        
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 1, Material.LEATHER, 6, Material.EMERALD, 1));

        
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 2, Material.EMERALD, 3, Material.LEATHER_LEGGINGS, 1));
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 2, Material.EMERALD, 7, Material.LEATHER_CHESTPLATE, 1));

        
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 3, Material.EMERALD, 8, Material.SADDLE, 1));
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 3, Material.FLINT, 26, Material.EMERALD, 1));

        
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 4, Material.EMERALD, 6, Material.LEATHER_HELMET, 1));
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 4, Material.EMERALD, 5, Material.LEATHER_BOOTS, 1));

        
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 5, Material.EMERALD, 7, Material.LEATHER_CHESTPLATE, 1));
        leatherworkerTrades.add(registerTrade(LEATHERWORKER, 5, Material.EMERALD, 4, Material.LEATHER_LEGGINGS, 1));

        PROFESSION_TRADES.put(LEATHERWORKER, leatherworkerTrades);
    }

    private static void registerLibrarianTrades() {
        List<String> librarianTrades = new ArrayList<>();

        
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 1, Enchantment.PROTECTION, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 1, Enchantment.SHARPNESS, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 1, Enchantment.EFFICIENCY, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 1, Enchantment.UNBREAKING, 1));

        
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.PROTECTION, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.SHARPNESS, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.EFFICIENCY, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.UNBREAKING, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.FORTUNE, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.LOOTING, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.POWER, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.PUNCH, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.FLAME, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 2, Enchantment.INFINITY, 1));

        
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.PROTECTION, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.SHARPNESS, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.EFFICIENCY, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.UNBREAKING, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.FORTUNE, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.LOOTING, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.POWER, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.THORNS, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.AQUA_AFFINITY, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 3, Enchantment.RESPIRATION, 1));

        
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.PROTECTION, 4));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.SHARPNESS, 4));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.EFFICIENCY, 4));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.UNBREAKING, 4));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.FORTUNE, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.LOOTING, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.POWER, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.THORNS, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.AQUA_AFFINITY, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.RESPIRATION, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.FROST_WALKER, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 4, Enchantment.MENDING, 1));

        
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.PROTECTION, 5));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.SHARPNESS, 5));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.EFFICIENCY, 5));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.UNBREAKING, 5));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.FORTUNE, 4));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.LOOTING, 4));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.POWER, 4));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.THORNS, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.AQUA_AFFINITY, 1));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.RESPIRATION, 3));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.FROST_WALKER, 2));
        librarianTrades.add(registerEnchantedBookTrade(LIBRARIAN, 5, Enchantment.MENDING, 1));

        PROFESSION_TRADES.put(LIBRARIAN, librarianTrades);
    }

    private static void registerMasonTrades() {
        List<String> masonTrades = new ArrayList<>();

        
        masonTrades.add(registerTrade(MASON, 1, Material.CLAY_BALL, 10, Material.EMERALD, 1));
        masonTrades.add(registerTrade(MASON, 1, Material.STONE, 20, Material.EMERALD, 1));

        
        masonTrades.add(registerTrade(MASON, 2, Material.EMERALD, 1, Material.BRICKS, 10));
        masonTrades.add(registerTrade(MASON, 2, Material.EMERALD, 1, Material.STONE_BRICKS, 4));

        
        masonTrades.add(registerTrade(MASON, 3, Material.EMERALD, 1, Material.STONE_BRICKS, 1));
        masonTrades.add(registerTrade(MASON, 3, Material.EMERALD, 1, Material.STONE_BRICKS, 1));
        masonTrades.add(registerTrade(MASON, 3, Material.EMERALD, 1, Material.STONE_BRICKS, 1));

        
        masonTrades.add(registerTrade(MASON, 4, Material.EMERALD, 1, Material.QUARTZ_PILLAR, 1));
        masonTrades.add(registerTrade(MASON, 4, Material.EMERALD, 1, Material.QUARTZ_BLOCK, 1));

        
        masonTrades.add(registerTrade(MASON, 5, Material.EMERALD, 1, Material.GILDED_BLACKSTONE, 1));

        PROFESSION_TRADES.put(MASON, masonTrades);
    }

    private static void registerShepherdTrades() {
        List<String> shepherdTrades = new ArrayList<>();

        
        shepherdTrades.add(registerTrade(SHEPHERD, 1, Material.WHITE_WOOL, 18, Material.EMERALD, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 1, Material.BROWN_WOOL, 18, Material.EMERALD, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 1, Material.BLACK_WOOL, 18, Material.EMERALD, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 1, Material.GRAY_WOOL, 18, Material.EMERALD, 1));

        
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 1, Material.SHEARS, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.WHITE_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.ORANGE_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.MAGENTA_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.LIGHT_BLUE_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.YELLOW_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.LIME_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.PINK_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.GRAY_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.LIGHT_GRAY_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.CYAN_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.PURPLE_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.BLUE_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.BROWN_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.GREEN_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.RED_WOOL, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 2, Material.EMERALD, 2, Material.BLACK_WOOL, 1));

        
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.WHITE_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.ORANGE_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.MAGENTA_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.LIGHT_BLUE_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.YELLOW_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.LIME_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.PINK_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.GRAY_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.LIGHT_GRAY_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.CYAN_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.PURPLE_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.BLUE_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.BROWN_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.GREEN_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.RED_CARPET, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 3, Material.EMERALD, 3, Material.BLACK_CARPET, 1));

        
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.WHITE_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.ORANGE_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.MAGENTA_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.LIGHT_BLUE_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.YELLOW_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.LIME_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.PINK_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.GRAY_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.LIGHT_GRAY_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.CYAN_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.PURPLE_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.BLUE_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.BROWN_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.GREEN_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.RED_BED, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 4, Material.EMERALD, 1, Material.BLACK_BED, 1));

        
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.WHITE_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.BLUE_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.LIGHT_BLUE_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.RED_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.PINK_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.GREEN_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.LIME_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.GRAY_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.BLACK_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.PURPLE_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.MAGENTA_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.CYAN_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.BROWN_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.ORANGE_BANNER, 1));
        shepherdTrades.add(registerTrade(SHEPHERD, 5, Material.EMERALD, 2, Material.YELLOW_BANNER, 1));

        PROFESSION_TRADES.put(SHEPHERD, shepherdTrades);
    }

    private static void registerToolsmithTrades() {
        List<String> toolsmithTrades = new ArrayList<>();

        
        toolsmithTrades.add(registerTrade(TOOLSMITH, 1, Material.COAL, 15, Material.EMERALD, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 1, Material.IRON_INGOT, 4, Material.EMERALD, 1));

        
        toolsmithTrades.add(registerTrade(TOOLSMITH, 2, Material.EMERALD, 1, Material.STONE_PICKAXE, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 2, Material.EMERALD, 1, Material.STONE_SHOVEL, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 2, Material.EMERALD, 3, Material.STONE_AXE, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 2, Material.EMERALD, 1, Material.STONE_HOE, 1));

        
        toolsmithTrades.add(registerTrade(TOOLSMITH, 3, Material.EMERALD, 30, Material.BELL, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 3, Material.EMERALD, 1, Material.IRON_SHOVEL, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 3, Material.EMERALD, 2, Material.IRON_PICKAXE, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 3, Material.EMERALD, 3, Material.IRON_AXE, 1));

        
        toolsmithTrades.add(registerTrade(TOOLSMITH, 4, Material.EMERALD, 4, Material.DIAMOND_SHOVEL, 1));
        toolsmithTrades.add(registerTrade(TOOLSMITH, 4, Material.EMERALD, 3, Material.DIAMOND_PICKAXE, 1));

        
        toolsmithTrades.add(registerTrade(TOOLSMITH, 5, Material.EMERALD, 36, Material.DIAMOND_HOE, 1));

        PROFESSION_TRADES.put(TOOLSMITH, toolsmithTrades);
    }

    private static void registerWeaponsmithTrades() {
        List<String> weaponsmithTrades = new ArrayList<>();

        
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 1, Material.COAL, 15, Material.EMERALD, 1));
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 1, Material.IRON_INGOT, 4, Material.EMERALD, 1));

        
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 2, Material.EMERALD, 3, Material.IRON_SWORD, 1));
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 2, Material.EMERALD, 1, Material.IRON_AXE, 1));

        
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 3, Material.EMERALD, 1, Material.FLINT_AND_STEEL, 1));
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 3, Material.EMERALD, 5, Material.DIAMOND_SWORD, 1));
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 3, Material.EMERALD, 2, Material.DIAMOND_AXE, 1));

        
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 4, Material.EMERALD, 2, Material.DIAMOND_SWORD, 1));

        
        weaponsmithTrades.add(registerTrade(WEAPONSMITH, 5, Material.EMERALD, 13, Material.NETHERITE_SWORD, 1));

        PROFESSION_TRADES.put(WEAPONSMITH, weaponsmithTrades);
    }

    
    private static String registerTrade(String profession, int level, Material input, int inputAmount, Material output, int outputAmount) {
        String tradeId = generateTradeId(profession, level, input, inputAmount, output, outputAmount);
        TradeDefinition definition = new TradeDefinition(profession, level, input, inputAmount, output, outputAmount);
        TRADE_REGISTRY.put(tradeId, new WeakReference<>(definition));
        return tradeId;
    }

    
    private static String registerEnchantedBookTrade(String profession, int level, Enchantment enchantment, int enchantmentLevel) {
        String tradeId = generateEnchantedBookTradeId(profession, level, enchantment, enchantmentLevel);
        TradeDefinition definition = new TradeDefinition(profession, level, enchantment, enchantmentLevel);
        TRADE_REGISTRY.put(tradeId, new WeakReference<>(definition));
        return tradeId;
    }

    
    private static String generateTradeId(String profession, int level, Material input, int inputAmount, Material output, int outputAmount) {
        return String.format("%s_l%d_%s_%d_%s_%d",
                profession, level,
                input.name().toLowerCase(), inputAmount,
                output.name().toLowerCase(), outputAmount);
    }

    
    private static String generateEnchantedBookTradeId(String profession, int level, Enchantment enchantment, int enchantmentLevel) {
        return String.format("%s_l%d_enchanted_book_%s_%d",
                profession, level,
                enchantment.getKey().getKey().toLowerCase(), enchantmentLevel);
    }

    
    public static Set<String> getAllProfessions() {
        return PROFESSION_TRADES.keySet();
    }

    
    public static List<String> getTradesForProfession(String profession) {
        return PROFESSION_TRADES.getOrDefault(profession, Collections.emptyList());
    }

    
    public static TradeDefinition getTradeDefinition(String tradeId) {
        WeakReference<TradeDefinition> ref = TRADE_REGISTRY.get(tradeId);
        return ref != null ? ref.get() : null;
    }

    
    public static String identifyTrade(String profession, ItemStack result, List<ItemStack> ingredients) {
        
        String contentHash = generateContentHash(result, ingredients);

        
        List<String> professionTrades = getTradesForProfession(profession);
        for (String tradeId : professionTrades) {
            TradeDefinition definition = getTradeDefinition(tradeId);
            if (definition != null && definition.matchesContent(result, ingredients)) {
                return tradeId;
            }
        }

        return null; 
    }

    
    private static String generateContentHash(ItemStack result, List<ItemStack> ingredients) {
        StringBuilder hash = new StringBuilder();

        
        hash.append(result.getType().name()).append(":").append(result.getAmount());

        
        if (result.getType() == Material.ENCHANTED_BOOK && result.hasItemMeta()) {
            EnchantmentStorageMeta meta = (EnchantmentStorageMeta) result.getItemMeta();
            if (meta.hasStoredEnchants()) {
                meta.getStoredEnchants().forEach((ench, level) ->
                    hash.append("_").append(ench.getKey().getKey()).append(":").append(level));
            }
        }

        
        hash.append("|");
        for (ItemStack ingredient : ingredients) {
            hash.append(ingredient.getType().name()).append(":").append(ingredient.getAmount()).append(",");
        }

        return hash.toString();
    }

    
    public static String getTradeDescription(String tradeId) {
        TradeDefinition definition = getTradeDefinition(tradeId);
        if (definition == null) return "Unknown trade";

        return definition.getDescription();
    }

    
    public static Set<String> getAllTradeIds() {
        return TRADE_REGISTRY.keySet();
    }

    
    public static boolean isValidProfession(String profession) {
        return PROFESSION_TRADES.containsKey(profession);
    }

    
    public static String getProfessionDisplayName(String profession) {
        switch (profession.toLowerCase()) {
            case ARMORER: return "Armorer";
            case BUTCHER: return "Butcher";
            case CARTOGRAPHER: return "Cartographer";
            case CLERIC: return "Cleric";
            case FARMER: return "Farmer";
            case FISHERMAN: return "Fisherman";
            case FLETCHER: return "Fletcher";
            case LEATHERWORKER: return "Leatherworker";
            case LIBRARIAN: return "Librarian";
            case MASON: return "Mason";
            case SHEPHERD: return "Shepherd";
            case TOOLSMITH: return "Toolsmith";
            case WEAPONSMITH: return "Weaponsmith";
            default: return profession;
        }
    }

    
    public static void clearAllStaticReferences() {
        TRADE_REGISTRY.clear();
        PROFESSION_TRADES.clear();
    }

    
    public static Map<String, Object> getMemoryStats() {
        Map<String, Object> stats = new HashMap<>();
        Runtime runtime = Runtime.getRuntime();

        
        stats.put("trade_registry_size", TRADE_REGISTRY.size());
        stats.put("profession_trades_size", PROFESSION_TRADES.size());

        
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        stats.put("used_memory_mb", usedMemory / (1024 * 1024));
        stats.put("total_memory_mb", totalMemory / (1024 * 1024));
        stats.put("free_memory_mb", freeMemory / (1024 * 1024));

        
        
        long estimatedRegistryMemory = TRADE_REGISTRY.size() * 1100L; 
        stats.put("estimated_registry_memory_kb", estimatedRegistryMemory / 1024);

        return stats;
    }

    
    public static void cleanupExpiredReferences() {
        TRADE_REGISTRY.entrySet().removeIf(entry -> entry.getValue().get() == null);
    }

    
    public static double getMemoryUsagePercentage() {
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        return (double) usedMemory / totalMemory * 100.0;
    }

    
    public static class TradeDefinition {
        private final String profession;
        private final int level;
        private final boolean isEnchantedBook;
        private final Material inputMaterial;
        private final int inputAmount;
        private final Material outputMaterial;
        private final int outputAmount;
        private final Enchantment enchantment;
        private final int enchantmentLevel;

        
        public TradeDefinition(String profession, int level, Material input, int inputAmount, Material output, int outputAmount) {
            this.profession = profession;
            this.level = level;
            this.isEnchantedBook = false;
            this.inputMaterial = input;
            this.inputAmount = inputAmount;
            this.outputMaterial = output;
            this.outputAmount = outputAmount;
            this.enchantment = null;
            this.enchantmentLevel = 0;
        }

        
        public TradeDefinition(String profession, int level, Enchantment enchantment, int enchantmentLevel) {
            this.profession = profession;
            this.level = level;
            this.isEnchantedBook = true;
            this.inputMaterial = Material.BOOK;
            this.inputAmount = 1;
            this.outputMaterial = Material.ENCHANTED_BOOK;
            this.outputAmount = 1;
            this.enchantment = enchantment;
            this.enchantmentLevel = enchantmentLevel;
        }

        public boolean matchesContent(ItemStack result, List<ItemStack> ingredients) {
            
            if (isEnchantedBook) {
                if (result.getType() != Material.ENCHANTED_BOOK) return false;
                if (!result.hasItemMeta()) return false;

                EnchantmentStorageMeta meta = (EnchantmentStorageMeta) result.getItemMeta();
                if (!meta.hasStoredEnchants()) return false;

                
                return meta.getStoredEnchants().containsKey(enchantment) &&
                       meta.getStoredEnchantLevel(enchantment) == enchantmentLevel;
            } else {
                if (result.getType() != outputMaterial || result.getAmount() != outputAmount) return false;
            }

            
            if (ingredients.size() != 2) return false; 

            
            ItemStack firstIngredient = ingredients.get(0);
            if (firstIngredient.getType() != inputMaterial || firstIngredient.getAmount() != inputAmount) {
                return false;
            }

            
            ItemStack secondIngredient = ingredients.get(1);
            return secondIngredient.getType() == Material.EMERALD;
        }

        public String getDescription() {
            if (isEnchantedBook) {
                return String.format("%s %d (Enchanted Book)",
                    enchantment.getKey().getKey().replace("_", " "),
                    enchantmentLevel);
            } else {
                return String.format("%d %s → %d %s",
                    inputAmount, inputMaterial.name().toLowerCase().replace("_", " "),
                    outputAmount, outputMaterial.name().toLowerCase().replace("_", " "));
            }
        }

        
        public String getProfession() { return profession; }
        public int getLevel() { return level; }
        public boolean isEnchantedBook() { return isEnchantedBook; }
        public Material getInputMaterial() { return inputMaterial; }
        public int getInputAmount() { return inputAmount; }
        public Material getOutputMaterial() { return outputMaterial; }
        public int getOutputAmount() { return outputAmount; }
        public Enchantment getEnchantment() { return enchantment; }
        public int getEnchantmentLevel() { return enchantmentLevel; }
    }
}

