package org.unitedlands.skills.hooks;

import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.config.SkillsConfig;
import org.unitedlands.skills.config.UnitedSkillsConfig;
import org.unitedlands.skills.points.PointsManager;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillType;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class UnitedSkillsPlaceholders extends PlaceholderExpansion {

    private static final Map<String, SkillType> SKILLS = Arrays.stream(SkillType.values())
            .collect(Collectors.toUnmodifiableMap(SkillType::getName, Function.identity()));

    @Override
    public @NotNull String getIdentifier() {
        return "unitedskills";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Maroon28";
    }

    @Override
    public @NotNull String getVersion() {
        return UnitedSkills.instance().getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        if (offlinePlayer == null) {
            return null;
        }
        Player player = offlinePlayer.getPlayer();
        if (player == null) {
            return null;
        }
        String[] args = expandNested(player, params).split("_");
        return switch (args[0]) {
            case "points" -> args.length < 2 ? null
                    : String.valueOf(PointsManager.instance().getPoints(player.getUniqueId(), args[1]));
            case "has-skill" -> {
                SkillType type = args.length < 2 ? null : skillType(args[1]);
                yield type == null ? null : String.valueOf(new Skill(player, type).getLevel() != 0);
            }
            case "has-level" -> {
                Boolean reached = hasReachedLevel(player, args);
                yield reached == null ? null : String.valueOf(reached);
            }
            case "gui-level-color" -> {
                Boolean reached = hasReachedLevel(player, args);
                if (reached == null) {
                    yield null;
                }
                UnitedSkillsConfig config = UnitedSkillsConfig.get();
                yield reached ? config.guiLevelColorUnlocked() : config.guiLevelColorLocked();
            }
            case "is-active-skill" -> args.length < 2 ? null
                    : String.valueOf(SkillsConfig.level(args[1], 1).cooldownOrZero() != 0);
            case "value" -> args.length < 4 ? null
                    : String.valueOf(SkillsConfig.get().skills().get(args[1]).get(args[2]).value(args[3]));
            default -> null;
        };
    }

    private String expandNested(Player player, String params) {
        if (params.indexOf('{') >= 0) {
            params = PlaceholderAPI.setBracketPlaceholders(player, params);
        }
        if (params.indexOf('[') >= 0) {
            params = PlaceholderAPI.setPlaceholders(player, params.replace('[', '%').replace(']', '%'));
        }
        return params;
    }

    private Boolean hasReachedLevel(Player player, String[] args) {
        if (args.length < 3) {
            return null;
        }
        SkillType type = skillType(args[1]);
        Integer targetLevel = parseLevel(args[2]);
        if (type == null || targetLevel == null) {
            return null;
        }
        return targetLevel <= new Skill(player, type).getLevel();
    }

    private SkillType skillType(String name) {
        return SKILLS.get(name.toLowerCase(Locale.ROOT));
    }

    private Integer parseLevel(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
