package com.nightydead.lordofmysteries.client;

import com.nightydead.lordofmysteries.skills.ModSkills;
import com.nightydead.lordofmysteries.skills.ModSkills.SkillEntry;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 纯客户端设置。轮盘只保存技能 ID，实际解锁列表始终由当前身份决定。 */
public final class ClientPreferences {
    public static final int SLOTS = 4;
    public static final int MIN_SCALE = 50;
    public static final int MAX_SCALE = 150;
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue QUICK = BUILDER.define("castOnRelease", true);
    private static final ModConfigSpec.IntValue SCALE = BUILDER.defineInRange("hudScale", 100, MIN_SCALE, MAX_SCALE);
    private static final ModConfigSpec.DoubleValue X = BUILDER.defineInRange("hudX", 0.0, 0.0, 1.0);
    private static final ModConfigSpec.DoubleValue Y = BUILDER.defineInRange("hudY", 0.0, 0.0, 1.0);
    private static final ModConfigSpec.ConfigValue<List<? extends String>> WHEELS = BUILDER
            .comment("One entry per pathway, clockwise from the top. Empty slots are allowed.")
            .defineListAllowEmpty("wheels", List.<String>of(), () -> "", value -> value instanceof String);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private ClientPreferences() {}

    public record Layout(double x, double y, int scale) {
        public static final Layout DEFAULT = new Layout(0, 0, 100);

        public void save() {
            X.set(x);
            Y.set(y);
            SCALE.set(scale);
            SPEC.save();
        }
    }

    public static Layout layout() {
        return new Layout(X.get(), Y.get(), SCALE.get());
    }

    public static boolean quickCast() {
        return QUICK.get();
    }

    public static List<SkillEntry> pool() {
        return ModSkills.getAvailableSkills(ClientDataCache.getPathway(), ClientDataCache.getSequence());
    }

    /** 固定上、右、下、左四个方向，空位用 null 表示。两技能默认分列上下。 */
    public static SkillEntry[] defaults(List<SkillEntry> pool) {
        var slots = new SkillEntry[SLOTS];
        for (int i = 0; i < Math.min(SLOTS, pool.size()); i++) {
            slots[pool.size() == 2 && i == 1 ? 2 : i] = pool.get(i);
        }
        return slots;
    }

    public static SkillEntry[] slots(String pathway, List<SkillEntry> pool) {
        String prefix = pathway + ":";
        for (String entry : WHEELS.get()) {
            if (!entry.startsWith(prefix)) continue;
            String[] ids = entry.substring(prefix.length()).split(",", -1);
            var result = new SkillEntry[SLOTS];
            for (int i = 0; i < Math.min(ids.length, SLOTS); i++) {
                var skill = ModSkills.getEntry(ids[i]);
                if (skill != null && pool.contains(skill) && !Arrays.asList(result).contains(skill)) result[i] = skill;
            }
            return result;
        }
        return defaults(pool);
    }

    public static void saveWheel(String pathway, SkillEntry[] slots, boolean quick, boolean changed, boolean automatic) {
        QUICK.set(quick);
        if (changed && !pool().isEmpty()) {
            String prefix = pathway + ":";
            List<String> entries = new ArrayList<>(WHEELS.get());
            entries.removeIf(entry -> entry.startsWith(prefix));
            if (!automatic) {
                var ids = new String[SLOTS];
                for (int i = 0; i < SLOTS; i++) ids[i] = slots[i] == null ? "" : slots[i].id();
                entries.add(prefix + String.join(",", ids));
            }
            WHEELS.set(entries);
        }
        SPEC.save();
    }

    /** C 可以直接施放首次装备的技能，也不能绕过卸下或降序列限制。 */
    public static SkillEntry currentSkill(String selectedId) {
        var pool = pool();
        if (pool.isEmpty()) return null;
        SkillEntry first = null;
        for (var entry : slots(ClientDataCache.getPathway(), pool)) {
            if (entry == null) continue;
            if (entry.id().equals(selectedId)) return entry;
            if (first == null) first = entry;
        }
        return first;
    }
}
