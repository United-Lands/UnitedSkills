package org.unitedlands.skills.hooks;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.unitedlands.unitedlands.classes.PermissionType;
import org.unitedlands.unitedlands.managers.PermissionManager;

public final class LandsHook {

    private LandsHook() {
    }

    public static boolean isAllowed(Player player, Location location, PermissionType type) {
        PermissionManager permissionManager = PermissionManager.instance();
        return permissionManager.hasGlobalOverrides(player)
                || permissionManager.checkLocationPermissions(player, location, type);
    }

    public static boolean isAllowed(Player player, Location location, PermissionType type, Material material) {
        PermissionManager permissionManager = PermissionManager.instance();
        return permissionManager.hasGlobalOverrides(player)
                || permissionManager.checkLocationPermissions(player, location, type, material);
    }

    public static boolean isAllowed(Player player, Location location, PermissionType type, EntityType entityType) {
        PermissionManager permissionManager = PermissionManager.instance();
        return permissionManager.hasGlobalOverrides(player)
                || permissionManager.checkLocationPermissions(player, location, type, entityType);
    }
}
