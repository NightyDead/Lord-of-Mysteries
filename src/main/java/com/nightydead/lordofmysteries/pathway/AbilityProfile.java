package com.nightydead.lordofmysteries.pathway;

import com.nightydead.lordofmysteries.data.PlayerData;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 每条途径只记录已成功容纳的序列。继承来的能力按需推导，不生成特性。 */
public record AbilityProfile(Map<String, Integer> masks) {
    public static final float INHERITED_POWER = 0.6F;
    public static final double RESTORATION_CHANCE = 0.9D;
    public static final AbilityProfile EMPTY = new AbilityProfile(Map.of());

    public AbilityProfile {
        masks = Map.copyOf(masks);
    }

    public static AbilityProfile single(String path, int sequence) {
        return from(path, sequence, List.of());
    }

    public static AbilityProfile from(String path, int sequence, List<String> records) {
        if (path == null || "none".equals(path) || sequence < 0 || sequence > 9) return EMPTY;
        Map<String, Integer> masks = new HashMap<>();
        // 旧档可能只有当前身份。该序列仍按完整能力处理，不能为它补造掉落。
        masks.put(path, 1 << sequence);
        for (String id : records) {
            int split = id.indexOf(':');
            if (split <= 0) continue;
            if (id.endsWith(PlayerData.UNIQUENESS_SUFFIX)) {
                String owner = id.substring(0, split);
                if (Collections.frequency(records, owner + ":1") >= 3) {
                    masks.merge(owner, 1, (a, b) -> a | b);
                }
                continue;
            }
            if (split != id.length() - 2) continue;
            int seq = id.charAt(split + 1) - '0';
            if (seq < 0 || seq > 9) continue;
            masks.merge(id.substring(0, split), 1 << seq, (a, b) -> a | b);
        }
        return new AbilityProfile(masks);
    }

    public int highestSequence(String path) {
        int mask = masks.getOrDefault(path, 0);
        return mask == 0 ? 10 : Integer.numberOfTrailingZeros(mask);
    }

    public boolean has(String path, int sequence) {
        return sequence >= 0 && sequence <= 9 && highestSequence(path) <= sequence;
    }

    public boolean owns(String path, int sequence) {
        return sequence >= 0 && sequence <= 9 && (masks.getOrDefault(path, 0) & (1 << sequence)) != 0;
    }

    public float power(String path, int sequence) {
        if (!has(path, sequence)) return 0;
        return owns(path, sequence) ? 1.0F : INHERITED_POWER;
    }
}
