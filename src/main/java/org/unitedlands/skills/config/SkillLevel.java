package org.unitedlands.skills.config;

import org.unitedlands.annotations.UnitedSetting;

public record SkillLevel(
        @UnitedSetting(key = "chance") Integer chance,
        @UnitedSetting(key = "points") Integer points,
        @UnitedSetting(key = "cooldown") Integer cooldown,
        @UnitedSetting(key = "duration") Integer duration,
        @UnitedSetting(key = "price") Integer price) {

    public int chanceOrZero() {
        return orZero(chance);
    }

    public int cooldownOrZero() {
        return orZero(cooldown);
    }

    public int durationOrZero() {
        return orZero(duration);
    }

    public int value(String dataPoint) {
        return switch (dataPoint) {
            case "chance" -> orZero(chance);
            case "points" -> orZero(points);
            case "cooldown" -> orZero(cooldown);
            case "duration" -> orZero(duration);
            case "price" -> orZero(price);
            default -> 0;
        };
    }

    private static int orZero(Integer value) {
        return value == null ? 0 : value;
    }
}
