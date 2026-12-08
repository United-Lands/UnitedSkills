package org.unitedlands.skills;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeEqualityPredicate;
import net.luckperms.api.node.types.PermissionNode;
import org.bukkit.entity.Player;
import org.unitedlands.registrars.config.UnitedDynamicSection;
import org.unitedlands.skills.config.UnitedSkillsConfig;
import org.unitedlands.utils.United;

import java.util.*;

public final class PermissionsManager {

    private static PermissionsManager instance;

    private Map<String, NavigableMap<Integer, List<String>>> table;
    private final LuckPerms luckPerms;

    public static PermissionsManager instance() {
        return instance;
    }

    public PermissionsManager() {
        instance = this;
        this.luckPerms = LuckPermsProvider.get();
    }

    public void reload() {
        this.table = loadTable();
    }

    private Map<String, NavigableMap<Integer, List<String>>> table() {
        if (table == null) {
            table = loadTable();
        }
        return table;
    }

    // Apply permissions (if applicable) on levelup.
    public void applyOnLevelUp(Player player, String jobName, int level) {
        String key = jobName.toLowerCase(Locale.ROOT);
        NavigableMap<Integer, List<String>> levels = table().get(key);
        if (levels == null) return;

        List<String> nodes = levels.get(level);
        if (nodes == null || nodes.isEmpty()) return;

        grant(player, nodes);
    }

    public void applyCumulative(Player player, String jobName, int currentLevel) {
        String key = jobName.toLowerCase(Locale.ROOT);
        NavigableMap<Integer, List<String>> levels = table().get(key);
        if (levels == null) return;

        List<String> toGrant = new ArrayList<>();
        for (Map.Entry<Integer, List<String>> e : levels.entrySet()) {
            if (e.getKey() <= currentLevel) {
                toGrant.addAll(e.getValue());
            }
        }
        if (toGrant.isEmpty()) return;

        grant(player, toGrant); // logging happens only if nodes were added
    }


    // Grant the correct permission to the player.
    private void grant(Player player, Collection<String> nodes) {
        User loadedUser = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (loadedUser != null && nodes.stream().allMatch(n -> loadedUser.data()
                .contains(PermissionNode.builder(n).value(true).build(), NodeEqualityPredicate.EXACT).asBoolean())) {
            return;
        }
        luckPerms.getUserManager().modifyUser(player.getUniqueId(), (User user) -> {
            boolean changed = false;
            for (String n : nodes) {
                if (user.data().add(PermissionNode.builder(n).value(true).build()).wasSuccessful()) {
                    changed = true;
                }
            }
            if (changed) {
                United.logger().info("Granted " + nodes + " to " + player.getName());
            }
        });
    }

    private Map<String, NavigableMap<Integer, List<String>>> loadTable() {
        Map<String, NavigableMap<Integer, List<String>>> map = new HashMap<>();
        UnitedDynamicSection<UnitedDynamicSection<List<String>>> root = UnitedSkillsConfig.get().permissions();

        for (String job : root.keys()) {
            NavigableMap<Integer, List<String>> perLevel = new TreeMap<>();
            UnitedDynamicSection<List<String>> jobSec = root.get(job);

            for (String lvlKey : jobSec.keys()) {
                try {
                    int lvl = Integer.parseInt(lvlKey);
                    List<String> nodes = jobSec.get(lvlKey);
                    if (nodes != null && !nodes.isEmpty()) perLevel.put(lvl, nodes);
                } catch (NumberFormatException ignored) {}
            }
            if (!perLevel.isEmpty()) map.put(job.toLowerCase(Locale.ROOT), perLevel);
        }
        return map;
    }
}
