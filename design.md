# Tetra-Reskilled Compatibility Mod

A Minecraft Forge mod that integrates Tetra's modular tool crafting with Reskillable's skill progression system, preventing players from using materials they haven't unlocked.

## Problem Statement

Tetra allows players to craft modular tools using any material from the start of the game. Reskillable gates items behind skill requirements, but has no awareness of Tetra's crafting system. A player with Mining 1 can walk up to a Tetra workbench and slap netherite onto their pickaxe, bypassing the entire progression system.

## Goals

1. Block Tetra crafting when the player lacks required skills for the materials involved
2. Show clear feedback about what skills are needed
3. Integrate with Reskillable's existing configuration patterns where possible
4. Minimize performance impact on the crafting flow

## Non-Goals

1. Modifying Tetra's internal data structures
2. Adding new skills to Reskillable
3. Restricting which schematics can be learned (only material usage)
4. Multiplayer anti-cheat (trust the server-side check)

## Architecture

### Mod Structure

```
org.sosly.tetrareskilled/
├── TetraReskilled.java           # Main mod class, registration
├── config/
│   └── MaterialSkillConfig.java  # Configuration loading and lookup
├── mixin/
│   └── BaseSchematicMixin.java   # Injection into canApplyUpgrade()
├── integration/
│   ├── TetraMaterialResolver.java    # Maps ItemStacks to material keys
│   └── ReskillableSkillChecker.java  # Wraps reskillable capability access
└── client/
    └── WorkbenchTooltipHandler.java  # Shows skill requirements in UI
```

### Core Flow

```
Player clicks "Craft" in Tetra workbench
    │
    ▼
WorkbenchTile.craft()
    │
    ▼
BaseSchematic.canApplyUpgrade()  ◄── MIXIN INJECTION POINT
    │
    ├── [Original validation: materials, tools, integrity, XP]
    │
    └── [Injected] checkMaterialSkillRequirements()
            │
            ├── For each material slot:
            │   ├── Resolve ItemStack → material key
            │   ├── Look up skill requirements from config
            │   └── Check player skills via SkillModel.get(player)
            │
            ├── If any requirement unmet:
            │   ├── Send warning message via Reskillable's NotifyWarning
            │   └── Return false (block craft)
            │
            └── Otherwise: proceed with original logic
```

### Mixin Target

**Class:** `se.mickelus.tetra.module.schematic.BaseSchematic`

**Method:** `canApplyUpgrade(Player, ItemStack, ItemStack[], String, Map<ToolAction, Integer>)`

**Injection:** `@Inject` at `HEAD` with `cancellable = true`

This method is called for every craft attempt and already returns `false` to block invalid crafts. We inject before all other checks to fail fast when skills are insufficient.

### Configuration Format

Location: `config/tetra-reskilled/material_locks.json`

```json
{
  "materials": {},
  "defaults": {
    "minecraft:netherite": ["mining:30"],
    "minecraft:diamond": ["mining:15"],
    "minecraft:iron": ["mining:5"],
    "minecraft:gold": ["mining:5"],
    "minecraft:stone": [],
    "minecraft:wood": []
  }
}
```

**Design decisions:**

1. **Tier-based by default.** Every Tetra material has a `toolLevel` that maps to a Minecraft tier (wood, stone, iron, diamond, netherite). We use this directly instead of maintaining per-material mappings.
2. **`defaults` uses Minecraft tier ResourceLocations** (e.g., `minecraft:iron`) matching what Tetra stores in `MaterialData.toolLevel`.
3. **`materials` section is optional** for overriding specific materials by their Tetra key (e.g., `"obsidian": ["mining:20"]`). Empty by default.
4. **Empty array** means no restriction (explicitly allowed).
5. **Missing tier** (toolLevel 0) has no requirements, covering basic materials like string, wool, and sticks.
6. **Requirements match Reskillable's defaults** (iron=5, diamond=15, netherite=30).

### Material Resolution

The tricky part: given an `ItemStack` in a material slot, figure out which Tetra material it represents.

**Approach:** Use Tetra's own `OutcomeMaterial.getPredicate()` system in reverse.

```java
public class TetraMaterialResolver {

    // Called once on data reload
    public void buildMaterialIndex() {
        // Iterate all loaded schematics
        // For each outcome, store: OutcomeMaterial → material key mapping
        // This lets us match ItemStacks to material keys at craft time
    }

    // Called per craft attempt
    public Optional<ResourceLocation> resolve(ItemStack stack, ConfigSchematic schematic) {
        // Find which outcome this stack satisfies
        // Return that outcome's material key
    }
}
```

**Fallback:** If we can't resolve to a known material, check the item's registry name against Reskillable's standard skill_locks.json. This handles edge cases where someone adds a custom material.

### Reskillable Integration

```java
public class ReskillableSkillChecker {

    public boolean hasRequiredSkills(Player player, Requirement[] requirements) {
        SkillModel model = SkillModel.get(player);
        if (model == null) {
            return true; // Fail open if reskillable data unavailable
        }

        for (Requirement req : requirements) {
            if (model.getSkillLevel(req.skill()) < req.level()) {
                return false;
            }
        }
        return true;
    }

    public void sendFailureMessage(Player player, Requirement[] unmet) {
        // Use Reskillable's existing NotifyWarning packet
        // Format: "Requires Mining 15, Attack 10"
    }
}
```

### Client-Side Tooltips

Hook into Tetra's workbench rendering to show skill requirements on material slots.

**Target:** Material slot tooltip rendering in workbench GUI

**Display:** Red text showing unmet requirements, green for met requirements

```
Diamond
Requires: Mining 15 ✗
```

This is lower priority than the core blocking functionality.

## Dependencies

| Mod | Version | Relationship |
|-----|---------|--------------|
| Minecraft Forge | 1.20.1-47.x | Platform |
| Tetra | 1.20.1-6.x | Required dependency |
| Reskillable Reimagined | 1.20.1-3.x | Required dependency |

## Implementation Order

### Phase 1: Core Blocking (MVP)

1. Set up Forge mod skeleton with dependencies
2. Implement mixin into `BaseSchematic.canApplyUpgrade()`
3. Create basic config loading (hardcoded material → skill mapping initially)
4. Integrate with `SkillModel.get()` for skill checking
5. Send failure messages to player

**Deliverable:** Crafting blocked when skills insufficient, player sees message.

### Phase 2: Configuration

1. Design and implement JSON config schema
2. Build material resolver using Tetra's data structures
3. Add config reload support via `/skills reload` or similar
4. Document configuration options

**Deliverable:** Server admins can customize material requirements.

### Phase 3: Client Polish

1. Add tooltip integration showing requirements
2. Visual feedback in workbench UI (grayed out materials, etc.)
3. Localization support

**Deliverable:** Players can see requirements before attempting craft.

## Open Questions

1. **Schematic-level restrictions?** Should we also allow restricting entire schematics (e.g., "double-headed axe requires Building 10")? This is scope creep but might be useful.

2. **Improvement materials?** Tetra has improvements applied via materials too. Should those be skill-gated separately?

3. **Honing/repair?** Should repairing tools also check material requirements, or only initial crafting?

4. **Config sync?** Should material requirements sync from server to client for tooltip display, or require client config too?

## Risks

1. **Tetra updates breaking mixin:** The `canApplyUpgrade` signature could change. Mitigation: version-lock dependency, test on updates.

2. **Material resolution accuracy:** Complex predicates might not reverse-resolve cleanly. Mitigation: fallback to item registry lookup.

3. **Performance:** Skill checks on every craft validation. Mitigation: cache player skills, fail fast on first unmet requirement.

## Testing Plan

1. **Unit:** Config parsing, requirement checking logic
2. **Integration:** Mixin injection actually blocks crafts
3. **Manual scenarios:**
   - Low-skill player blocked from diamond
   - High-skill player can use diamond
   - Message displays correctly
   - Config changes take effect on reload
   - Multiplayer: server-side check prevents client bypass
