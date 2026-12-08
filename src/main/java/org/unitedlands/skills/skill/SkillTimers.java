package org.unitedlands.skills.skill;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SkillTimers {

    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> activeUntil = new HashMap<>();
    private final Map<SkillType, Map<UUID, Long>> skillActiveUntil = new EnumMap<>(SkillType.class);

    public void start(SkillType type, UUID uuid, int durationSeconds, int cooldownSeconds) {
        long now = System.currentTimeMillis();
        prune(now);
        activeUntil.put(uuid, now + durationSeconds * 1000L);
        skillActiveUntil.computeIfAbsent(type, t -> new HashMap<>()).put(uuid, now + durationSeconds * 1000L);
        cooldowns.put(uuid, now + cooldownSeconds * 1000L);
    }

    public long remainingCooldownMillis(UUID uuid) {
        return remaining(cooldowns.get(uuid));
    }

    public long remainingAnyActiveMillis(UUID uuid) {
        return remaining(activeUntil.get(uuid));
    }

    public long remainingActiveMillis(SkillType type, UUID uuid) {
        Map<UUID, Long> active = skillActiveUntil.get(type);
        return active == null ? 0 : remaining(active.get(uuid));
    }

    private long remaining(Long end) {
        if (end == null) {
            return 0;
        }
        return Math.max(0, end - System.currentTimeMillis());
    }

    private void prune(long now) {
        cooldowns.values().removeIf(end -> end <= now);
        activeUntil.values().removeIf(end -> end <= now);
        for (Map<UUID, Long> active : skillActiveUntil.values()) {
            active.values().removeIf(end -> end <= now);
        }
    }
}
