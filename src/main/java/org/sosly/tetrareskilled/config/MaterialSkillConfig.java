package org.sosly.tetrareskilled.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.bandit.reskillable.common.commands.skills.Requirement;
import net.bandit.reskillable.common.commands.skills.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Tier;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.fml.loading.FMLPaths;
import org.sosly.tetrareskilled.TetraReskilled;
import se.mickelus.tetra.util.TierHelper;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MaterialSkillConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_DIR = "tetra-reskilled";
    private static final String CONFIG_FILE = "material_locks.json";

    private static Map<String, Requirement[]> materialRequirements = new HashMap<>();
    private static Map<String, Requirement[]> tierDefaults = new HashMap<>();

    public static void load() {
        Path configDir = FMLPaths.CONFIGDIR.get().resolve(CONFIG_DIR);
        Path configFile = configDir.resolve(CONFIG_FILE);

        try {
            Files.createDirectories(configDir);
        } catch (IOException e) {
            TetraReskilled.LOGGER.error("Failed to create config directory: {}", e.getMessage());
            return;
        }

        if (!Files.exists(configFile)) {
            createDefaultConfig(configFile);
        }

        loadConfig(configFile);
    }

    private static void createDefaultConfig(Path configFile) {
        ConfigData defaults = new ConfigData();

        defaults.defaults.put("minecraft:netherite", List.of("mining:30"));
        defaults.defaults.put("minecraft:diamond", List.of("mining:15"));
        defaults.defaults.put("minecraft:iron", List.of("mining:5"));
        defaults.defaults.put("minecraft:gold", List.of("mining:5"));
        defaults.defaults.put("minecraft:stone", List.of());
        defaults.defaults.put("minecraft:wood", List.of());

        try (Writer writer = Files.newBufferedWriter(configFile)) {
            GSON.toJson(defaults, writer);
            TetraReskilled.LOGGER.info("Created default config at {}", configFile);
        } catch (IOException e) {
            TetraReskilled.LOGGER.error("Failed to create default config: {}", e.getMessage());
        }
    }

    private static void loadConfig(Path configFile) {
        try (Reader reader = Files.newBufferedReader(configFile)) {
            Type type = new TypeToken<ConfigData>() {}.getType();
            ConfigData data = GSON.fromJson(reader, type);

            if (data == null) {
                TetraReskilled.LOGGER.warn("Config file was empty or invalid, using defaults");
                return;
            }

            materialRequirements = parseRequirements(data.materials, "materials");
            tierDefaults = parseRequirements(data.defaults, "defaults");

            TetraReskilled.LOGGER.info("Loaded {} material requirements and {} tier defaults",
                    materialRequirements.size(), tierDefaults.size());
        } catch (IOException e) {
            TetraReskilled.LOGGER.error("Failed to load config: {}", e.getMessage());
        }
    }

    private static Map<String, Requirement[]> parseRequirements(Map<String, List<String>> raw, String section) {
        Map<String, Requirement[]> result = new HashMap<>();

        if (raw == null) {
            return result;
        }

        for (Map.Entry<String, List<String>> entry : raw.entrySet()) {
            String key = entry.getKey();
            List<String> reqStrings = entry.getValue();

            if (reqStrings == null || reqStrings.isEmpty()) {
                result.put(key, new Requirement[0]);
                continue;
            }

            List<Requirement> parsed = new ArrayList<>();
            for (String reqString : reqStrings) {
                Requirement req = parseRequirement(reqString, section, key);
                if (req != null) {
                    parsed.add(req);
                }
            }

            result.put(key, parsed.toArray(new Requirement[0]));
        }

        return result;
    }

    private static Requirement parseRequirement(String reqString, String section, String key) {
        String[] parts = reqString.split(":");
        if (parts.length != 2) {
            TetraReskilled.LOGGER.warn("Invalid requirement format '{}' for {} in {}", reqString, key, section);
            return null;
        }

        String skillName = parts[0].toUpperCase();
        int level;

        try {
            level = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            TetraReskilled.LOGGER.warn("Invalid level '{}' for {} in {}", parts[1], key, section);
            return null;
        }

        try {
            Skill skill = Skill.valueOf(skillName);
            return new Requirement(skill, level);
        } catch (IllegalArgumentException e) {
            TetraReskilled.LOGGER.warn("Unknown skill '{}' for {} in {}", skillName, key, section);
            return null;
        }
    }

    public static Requirement[] getRequirements(String materialKey, int toolLevel) {
        if (materialRequirements.containsKey(materialKey)) {
            return materialRequirements.get(materialKey);
        }

        String tierKey = getTierKey(toolLevel);
        if (tierKey != null && tierDefaults.containsKey(tierKey)) {
            return tierDefaults.get(tierKey);
        }

        return new Requirement[0];
    }

    private static String getTierKey(int toolLevel) {
        if (toolLevel <= 0) {
            return null;
        }

        Tier tier = TierHelper.getTier(toolLevel - 1);
        if (tier == null) {
            return null;
        }

        ResourceLocation tierName = TierSortingRegistry.getName(tier);
        if (tierName == null) {
            return null;
        }

        return tierName.toString();
    }

    private static class ConfigData {
        Map<String, List<String>> materials = new HashMap<>();
        Map<String, List<String>> defaults = new HashMap<>();
    }
}
