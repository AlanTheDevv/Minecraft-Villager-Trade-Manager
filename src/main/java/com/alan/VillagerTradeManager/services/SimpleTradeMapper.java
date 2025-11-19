package com.alan.VillagerTradeManager.services;

import org.bukkit.Material;
import java.util.*;

public class SimpleTradeMapper {

        private static final Map<String, Map<String, String>> PROFESSION_ITEM_MAP = new HashMap<>();
        private static final Map<String, Map<String, String>> REVERSE_MAP = new HashMap<>();

        public static void initialize() {
                initializeMappings();
        }

        private static void initializeMappings() {
                // 1. Auto-generate standard mappings from TradeRegistry
                generateMappingsFromRegistry();

                // 2. Load special/extended mappings (Enchanted gear, Netherite, etc.)
                loadSpecialMappings();

                // 3. Build reverse lookup maps
                buildReverseMappings();
        }

        private static void generateMappingsFromRegistry() {
                for (String tradeId : TradeRegistry.getAllTradeIds()) {
                        TradeRegistry.TradeDefinition def = TradeRegistry.getTradeDefinition(tradeId);
                        if (def == null)
                                continue;

                        String simpleName = deriveSimpleName(def);
                        if (simpleName != null) {
                                addMapping(def.getProfession(), simpleName, tradeId);
                        }
                }
        }

        private static String deriveSimpleName(TradeRegistry.TradeDefinition def) {
                if (def.isEnchantedBook()) {
                        return def.getEnchantment().getKey().getKey().toLowerCase() + "_" + def.getEnchantmentLevel();
                }
                // Selling to villager (Input is Item, Output is Emerald) -> Simple Name = Input
                // Item
                if (def.getOutputMaterial() == Material.EMERALD) {
                        return def.getInputMaterial().name().toLowerCase();
                }
                // Buying from villager (Input is Emerald, Output is Item) -> Simple Name =
                // Output Item
                if (def.getInputMaterial() == Material.EMERALD) {
                        return def.getOutputMaterial().name().toLowerCase();
                }
                // Special case: Buying with Emerald + Item (e.g. Map) -> Simple Name = Output
                // Item
                // TradeDefinition.matchesContent checks for 2 ingredients where 2nd is Emerald.
                // So if input is NOT emerald but output IS item, it's likely a buy trade.
                // But let's stick to the safe heuristic: if output is NOT emerald, it's the
                // item we are getting.
                if (def.getOutputMaterial() != Material.EMERALD) {
                        return def.getOutputMaterial().name().toLowerCase();
                }

                return null;
        }

        private static void addMapping(String profession, String simpleName, String tradeId) {
                PROFESSION_ITEM_MAP.computeIfAbsent(profession.toLowerCase(), k -> new LinkedHashMap<>())
                                .put(simpleName.toLowerCase(), tradeId);
        }

        private static void loadSpecialMappings() {
                // Armorer - Enchanted & Netherite
                addMapping("armorer", "diamond_helmet_respiration_3",
                                "armorer_l5_emerald_30_diamond_helmet_respiration_3");
                addMapping("armorer", "diamond_helmet_aqua_affinity_1",
                                "armorer_l5_emerald_30_diamond_helmet_aqua_affinity_1");
                addMapping("armorer", "diamond_chestplate_protection_3",
                                "armorer_l5_emerald_30_diamond_chestplate_protection_3");
                addMapping("armorer", "diamond_chestplate_fire_protection_3",
                                "armorer_l5_emerald_30_diamond_chestplate_fire_protection_3");
                addMapping("armorer", "diamond_chestplate_blast_protection_3",
                                "armorer_l5_emerald_30_diamond_chestplate_blast_protection_3");
                addMapping("armorer", "diamond_chestplate_projectile_protection_3",
                                "armorer_l5_emerald_30_diamond_chestplate_projectile_protection_3");
                addMapping("armorer", "diamond_leggings_blast_protection_3",
                                "armorer_l5_emerald_30_diamond_leggings_blast_protection_3");
                addMapping("armorer", "diamond_leggings_fire_protection_3",
                                "armorer_l5_emerald_30_diamond_leggings_fire_protection_3");
                addMapping("armorer", "diamond_leggings_protection_3",
                                "armorer_l5_emerald_30_diamond_leggings_protection_3");
                addMapping("armorer", "diamond_leggings_projectile_protection_3",
                                "armorer_l5_emerald_30_diamond_leggings_projectile_protection_3");
                addMapping("armorer", "diamond_boots_feather_falling_3",
                                "armorer_l5_emerald_30_diamond_boots_feather_falling_3");
                addMapping("armorer", "diamond_boots_depth_strider_3",
                                "armorer_l5_emerald_30_diamond_boots_depth_strider_3");
                addMapping("armorer", "diamond_boots_frost_walker_2",
                                "armorer_l5_emerald_30_diamond_boots_frost_walker_2");
                addMapping("armorer", "diamond_boots_soul_speed_3", "armorer_l5_emerald_30_diamond_boots_soul_speed_3");
                addMapping("armorer", "netherite_helmet", "armorer_l5_emerald_13_netherite_helmet_1");
                addMapping("armorer", "netherite_chestplate", "armorer_l5_emerald_21_netherite_chestplate_1");
                addMapping("armorer", "netherite_leggings", "armorer_l5_emerald_19_netherite_leggings_1");
                addMapping("armorer", "netherite_boots", "armorer_l5_emerald_10_netherite_boots_1");

                // Cartographer - Special Maps
                addMapping("cartographer", "ocean_explorer_map", "cartographer_l3_emerald_12_ocean_explorer_map_1");
                addMapping("cartographer", "woodland_explorer_map",
                                "cartographer_l3_emerald_12_woodland_explorer_map_1");
                addMapping("cartographer", "trial_explorer_map", "cartographer_l5_emerald_12_trial_explorer_map_1");

                // Fletcher - Enchanted Bows/Crossbows/Tridents
                addMapping("fletcher", "bow_power_4", "fletcher_l5_emerald_2_bow_power_4");
                addMapping("fletcher", "bow_punch_2", "fletcher_l5_emerald_2_bow_punch_2");
                addMapping("fletcher", "bow_flame_1", "fletcher_l5_emerald_2_bow_flame_1");
                addMapping("fletcher", "bow_infinity_1", "fletcher_l5_emerald_2_bow_infinity_1");
                addMapping("fletcher", "crossbow_quick_charge_3", "fletcher_l5_emerald_2_crossbow_quick_charge_3");
                addMapping("fletcher", "crossbow_multishot_1", "fletcher_l5_emerald_2_crossbow_multishot_1");
                addMapping("fletcher", "crossbow_piercing_4", "fletcher_l5_emerald_2_crossbow_piercing_4");
                addMapping("fletcher", "trident_loyalty_3", "fletcher_l5_emerald_2_trident_loyalty_3");
                addMapping("fletcher", "trident_impaling_5", "fletcher_l5_emerald_2_trident_impaling_5");
                addMapping("fletcher", "trident_channeling_1", "fletcher_l5_emerald_2_trident_channeling_1");
                addMapping("fletcher", "trident_riptide_3", "fletcher_l5_emerald_2_trident_riptide_3");

                // Leatherworker - Enchanted Armor
                addMapping("leatherworker", "leather_helmet_protection_4",
                                "leatherworker_l5_emerald_7_leather_helmet_protection_4");
                addMapping("leatherworker", "leather_helmet_fire_protection_4",
                                "leatherworker_l5_emerald_7_leather_helmet_fire_protection_4");
                addMapping("leatherworker", "leather_helmet_blast_protection_4",
                                "leatherworker_l5_emerald_7_leather_helmet_blast_protection_4");
                addMapping("leatherworker", "leather_helmet_projectile_protection_4",
                                "leatherworker_l5_emerald_7_leather_helmet_projectile_protection_4");
                addMapping("leatherworker", "leather_helmet_thorns_3",
                                "leatherworker_l5_emerald_7_leather_helmet_thorns_3");
                addMapping("leatherworker", "leather_chestplate_protection_4",
                                "leatherworker_l5_emerald_7_leather_chestplate_protection_4");
                addMapping("leatherworker", "leather_chestplate_fire_protection_4",
                                "leatherworker_l5_emerald_7_leather_chestplate_fire_protection_4");
                addMapping("leatherworker", "leather_chestplate_blast_protection_4",
                                "leatherworker_l5_emerald_7_leather_chestplate_blast_protection_4");
                addMapping("leatherworker", "leather_chestplate_projectile_protection_4",
                                "leatherworker_l5_emerald_7_leather_chestplate_projectile_protection_4");
                addMapping("leatherworker", "leather_chestplate_thorns_3",
                                "leatherworker_l5_emerald_7_leather_chestplate_thorns_3");
                addMapping("leatherworker", "leather_leggings_protection_4",
                                "leatherworker_l5_emerald_4_leather_leggings_protection_4");
                addMapping("leatherworker", "leather_leggings_fire_protection_4",
                                "leatherworker_l5_emerald_4_leather_leggings_fire_protection_4");
                addMapping("leatherworker", "leather_leggings_blast_protection_4",
                                "leatherworker_l5_emerald_4_leather_leggings_blast_protection_4");
                addMapping("leatherworker", "leather_leggings_projectile_protection_4",
                                "leatherworker_l5_emerald_4_leather_leggings_projectile_protection_4");
                addMapping("leatherworker", "leather_leggings_thorns_3",
                                "leatherworker_l5_emerald_4_leather_leggings_thorns_3");
                addMapping("leatherworker", "leather_boots_protection_4",
                                "leatherworker_l5_emerald_4_leather_boots_protection_4");
                addMapping("leatherworker", "leather_boots_fire_protection_4",
                                "leatherworker_l5_emerald_4_leather_boots_fire_protection_4");
                addMapping("leatherworker", "leather_boots_blast_protection_4",
                                "leatherworker_l5_emerald_4_leather_boots_blast_protection_4");
                addMapping("leatherworker", "leather_boots_projectile_protection_4",
                                "leatherworker_l5_emerald_4_leather_boots_projectile_protection_4");
                addMapping("leatherworker", "leather_boots_feather_falling_4",
                                "leatherworker_l5_emerald_4_leather_boots_feather_falling_4");
                addMapping("leatherworker", "leather_boots_depth_strider_3",
                                "leatherworker_l5_emerald_4_leather_boots_depth_strider_3");
                addMapping("leatherworker", "leather_boots_frost_walker_2",
                                "leatherworker_l5_emerald_4_leather_boots_frost_walker_2");
                addMapping("leatherworker", "leather_boots_soul_speed_3",
                                "leatherworker_l5_emerald_4_leather_boots_soul_speed_3");

                // Toolsmith - Enchanted & Netherite
                addMapping("toolsmith", "diamond_pickaxe_efficiency_4",
                                "toolsmith_l5_emerald_36_diamond_pickaxe_efficiency_4");
                addMapping("toolsmith", "diamond_pickaxe_fortune_3",
                                "toolsmith_l5_emerald_36_diamond_pickaxe_fortune_3");
                addMapping("toolsmith", "diamond_axe_efficiency_4", "toolsmith_l5_emerald_36_diamond_axe_efficiency_4");
                addMapping("toolsmith", "diamond_axe_sharpness_4", "toolsmith_l5_emerald_36_diamond_axe_sharpness_4");
                addMapping("toolsmith", "diamond_shovel_efficiency_4",
                                "toolsmith_l5_emerald_36_diamond_shovel_efficiency_4");
                addMapping("toolsmith", "diamond_shovel_fortune_3", "toolsmith_l5_emerald_36_diamond_shovel_fortune_3");
                addMapping("toolsmith", "diamond_hoe_efficiency_4", "toolsmith_l5_emerald_36_diamond_hoe_efficiency_4");
                addMapping("toolsmith", "diamond_hoe_fortune_3", "toolsmith_l5_emerald_36_diamond_hoe_fortune_3");
                addMapping("toolsmith", "netherite_pickaxe", "toolsmith_l5_emerald_36_netherite_pickaxe_1");
                addMapping("toolsmith", "netherite_axe", "toolsmith_l5_emerald_36_netherite_axe_1");
                addMapping("toolsmith", "netherite_shovel", "toolsmith_l5_emerald_36_netherite_shovel_1");
                addMapping("toolsmith", "netherite_hoe", "toolsmith_l5_emerald_36_netherite_hoe_1");

                // Weaponsmith - Enchanted & Netherite
                addMapping("weaponsmith", "diamond_sword_sharpness_4",
                                "weaponsmith_l5_emerald_13_diamond_sword_sharpness_4");
                addMapping("weaponsmith", "diamond_sword_looting_3",
                                "weaponsmith_l5_emerald_13_diamond_sword_looting_3");
                addMapping("weaponsmith", "diamond_sword_fire_aspect_2",
                                "weaponsmith_l5_emerald_13_diamond_sword_fire_aspect_2");
                addMapping("weaponsmith", "diamond_sword_knockback_2",
                                "weaponsmith_l5_emerald_13_diamond_sword_knockback_2");
                addMapping("weaponsmith", "diamond_sword_sweeping_edge_3",
                                "weaponsmith_l5_emerald_13_diamond_sword_sweeping_edge_3");
                addMapping("weaponsmith", "diamond_axe_sharpness_4",
                                "weaponsmith_l5_emerald_13_diamond_axe_sharpness_4");
                addMapping("weaponsmith", "diamond_axe_efficiency_4",
                                "weaponsmith_l5_emerald_13_diamond_axe_efficiency_4");
                addMapping("weaponsmith", "diamond_axe_fortune_3", "weaponsmith_l5_emerald_13_diamond_axe_fortune_3");
                addMapping("weaponsmith", "netherite_sword", "weaponsmith_l5_emerald_13_netherite_sword_1");
                addMapping("weaponsmith", "netherite_axe", "weaponsmith_l5_emerald_13_netherite_axe_1");
        }

        private static void buildReverseMappings() {
                for (Map.Entry<String, Map<String, String>> professionEntry : PROFESSION_ITEM_MAP.entrySet()) {
                        String profession = professionEntry.getKey();
                        Map<String, String> itemMap = professionEntry.getValue();

                        Map<String, String> reverseMap = new HashMap<>();
                        for (Map.Entry<String, String> itemEntry : itemMap.entrySet()) {
                                reverseMap.put(itemEntry.getValue(), itemEntry.getKey());
                        }

                        REVERSE_MAP.put(profession, reverseMap);
                }
        }

        public static String getTechnicalId(String profession, String simpleName) {
                Map<String, String> professionMap = PROFESSION_ITEM_MAP.get(profession.toLowerCase());
                return professionMap != null ? professionMap.get(simpleName.toLowerCase()) : null;
        }

        public static String getSimpleName(String profession, String technicalId) {
                Map<String, String> reverseMap = REVERSE_MAP.get(profession.toLowerCase());
                return reverseMap != null ? reverseMap.get(technicalId) : null;
        }

        public static Set<String> getSimpleNames(String profession) {
                Map<String, String> professionMap = PROFESSION_ITEM_MAP.get(profession.toLowerCase());
                return professionMap != null ? professionMap.keySet() : Collections.emptySet();
        }

        public static Set<String> getAllProfessions() {
                return PROFESSION_ITEM_MAP.keySet();
        }

        public static boolean hasProfession(String profession) {
                return PROFESSION_ITEM_MAP.containsKey(profession.toLowerCase());
        }

        public static boolean hasSimpleName(String profession, String simpleName) {
                Map<String, String> professionMap = PROFESSION_ITEM_MAP.get(profession.toLowerCase());
                return professionMap != null && professionMap.containsKey(simpleName.toLowerCase());
        }

        public static Collection<String> getTechnicalIds(String profession) {
                Map<String, String> professionMap = PROFESSION_ITEM_MAP.get(profession.toLowerCase());
                return professionMap != null ? professionMap.values() : Collections.emptyList();
        }

        public static void clearAllStaticReferences() {
                PROFESSION_ITEM_MAP.clear();
                REVERSE_MAP.clear();
        }
}
