package org.unitedlands.skills.abilities;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntitySnapshot;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.UnitedLib;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.config.UnitedSkillsConfig;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.hooks.LandsHook;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillType;
import org.unitedlands.unitedlands.classes.PermissionType;
import org.unitedlands.utils.United;

import com.destroystokyo.paper.ParticleBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;

@UnitedListener
public class MobNetAbilities implements Listener {

    private final NamespacedKey mobDataKey = new NamespacedKey(UnitedSkills.instance(), "mob-net-entity");
    private final NamespacedKey catchTimeKey = new NamespacedKey(UnitedSkills.instance(), "mob-net-catch-time");

    private record StoredMob(EntitySnapshot snapshot, long catchTime, Component legacyName) {
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onCatchMob(PlayerInteractEntityEvent event) {

        if (event.isCancelled())
            return;

        // PlayerInteractEntityEvent is fired twice by the game, once for HAND and once
        // for OFF_HAND. Stop the OFF_HAND event from being executed.
        if (event.getHand() == EquipmentSlot.OFF_HAND)
            return;

        // Only check for living entitites
        if (!(event.getRightClicked() instanceof LivingEntity))
            return;

        // Don't consider players for catching -_-
        if (event.getRightClicked() instanceof Player)
            return;

        Player player = event.getPlayer();

        var mob = (LivingEntity) event.getRightClicked();

        var itemInHand = player.getInventory().getItemInMainHand();

        // Check to see if the item is a custom item.

        var itemFactory = UnitedLib.getInstance().getItemFactory();

        if (!itemFactory.isCustomItem(itemInHand))
            return;

        var hostileMobNet = itemFactory.getItemStack("empty_hostile_mob_net", 1);
        var passiveMobNet = itemFactory.getItemStack("empty_passive_mob_net", 1);

        // Check for the correct items

        var isHostileMobNet = itemFactory.isItem(itemInHand, hostileMobNet);
        var isPassiveMobNet = itemFactory.isItem(itemInHand, passiveMobNet);

        if (!isHostileMobNet && !isPassiveMobNet)
            return;

        if (isHostileMobNet && !isHunter(player)) {
            United.messenger().send(player, "mob-net.must-be-hunter");
            return;
        }
        if (isPassiveMobNet && !isFarmer(player)) {
            United.messenger().send(player, "mob-net.must-be-farmer");
            return;
        }

        if (!LandsHook.isAllowed(player, mob.getLocation(), PermissionType.INTERACT, mob.getType())) {
            United.messenger().send(player, "mob-net.no-catch-permission");
            return;
        }

        if (isHostileMobNet && isHunter(player)) {
            Skill trafficker = new Skill(player, SkillType.TRAFFICKER);
            if (trafficker.getLevel() == 0) {
                United.messenger().send(player, "mob-net.must-have-trafficker");
                return;
            }

            if (!isInEntityList(mob, UnitedSkillsConfig.get().traffickerMobs())) {
                United.messenger().send(player, "mob-net.entity-not-in-list-trafficker");
                return;
            } else {
                event.setCancelled(true);
                catchMob(player, "hostile", itemInHand, mob);
            }

        }

        if (isPassiveMobNet && isFarmer(player)) {
            Skill wrangler = new Skill(player, SkillType.WRANGLER);
            if (wrangler.getLevel() == 0) {
                United.messenger().send(player, "mob-net.must-have-wrangler");
                return;
            }

            if (!isInEntityList(mob, UnitedSkillsConfig.get().wranglerMobs())) {
                United.messenger().send(player, "mob-net.entity-not-in-list-wrangler");
                return;
            } else {
                event.setCancelled(true);
                catchMob(player, "passive", itemInHand, mob);
            }
        }
    }

    private void catchMob(Player player, String type, ItemStack itemInHand, LivingEntity mob) {
        if (mob.isLeashed()) {
            United.messenger().send(player, "mob-net.leashed");
            return;
        }

        mob.eject();

        ItemStack fullMobNet;
        try {
            EntitySnapshot snapshot = mob.createSnapshot();
            if (snapshot == null) {
                throw new IllegalStateException("entity cannot be stored");
            }
            fullMobNet = createFullMobNet(mob, type, snapshot);
        } catch (Exception ex) {
            United.messenger().send(player, "mob-net.create-error", ex.getMessage());
            United.logger().error("Could not create mob net for " + player.getName() + ": " + ex);
            return;
        }

        int currentAmount = itemInHand.getAmount();
        if (currentAmount > 1) {
            itemInHand.setAmount(currentAmount - 1);
        } else {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        }

        for (ItemStack overflow : player.getInventory().addItem(fullMobNet).values()) {
            player.getWorld().dropItem(player.getLocation().add(0, 1, 0), overflow);
        }

        ParticleBuilder particles = new ParticleBuilder(Particle.HAPPY_VILLAGER);
        particles.count(100).location(mob.getLocation()).offset(1, 1, 1).spawn();
        player.playSound(player.getLocation(), "ui.toast.in", 1.0f, 1.0f);

        mob.remove();
    }

    private ItemStack createFullMobNet(LivingEntity mob, String type, EntitySnapshot snapshot) {
        ItemStack fullCaptureItem = UnitedLib.getInstance().getItemFactory()
                .getItemStack("full_" + type + "_mob_net", 1);

        String snapshotData = snapshot.getAsString();
        long catchTime = System.currentTimeMillis();
        fullCaptureItem.editMeta(meta -> {
            PersistentDataContainer data = meta.getPersistentDataContainer();
            data.set(mobDataKey, PersistentDataType.STRING, snapshotData);
            data.set(catchTimeKey, PersistentDataType.LONG, catchTime);
        });

        String mobType = mob.getType().name().toLowerCase();
        Component customName = mob.customName();
        Component mobInfo = customName != null
                ? Utils.message(null, "mob-net.lore-named", mobType, customName)
                : Utils.message(null, "mob-net.lore", mobType);

        fullCaptureItem.lore(List.of(mobInfo));

        return fullCaptureItem;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onReleaseMob(PlayerInteractEvent event) {

        // PlayerInteractEvent is fired twice by the game, once for HAND and once
        // for OFF_HAND. Stop the OFF_HAND event from being executed.
        if (event.getHand() == EquipmentSlot.OFF_HAND)
            return;

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_AIR)
            return;

        Player player = event.getPlayer();
        var itemInHand = player.getInventory().getItemInMainHand();

        // Check to see if the item is a custom item.

        var itemFactory = UnitedLib.getInstance().getItemFactory();

        if (!itemFactory.isCustomItem(itemInHand))
            return;

        var hostileMobNet = itemFactory.getItemStack("full_hostile_mob_net", 1);
        var passiveMobNet = itemFactory.getItemStack("full_passive_mob_net", 1);

        // Check for the correct items

        var isHostileMobNet = itemFactory.isItem(itemInHand, hostileMobNet);
        var isPassiveMobNet = itemFactory.isItem(itemInHand, passiveMobNet);

        if (!isHostileMobNet && !isPassiveMobNet)
            return;

        event.setCancelled(true);

        StoredMob storedMob = readStoredMob(itemInHand);
        if (storedMob == null) {
            United.messenger().send(player, "mob-net.unknown-mob-type");
            return;
        }

        if (System.currentTimeMillis() - storedMob.catchTime() <= 500)
            return;

        // Calculate spawn position
        Location eyeLocation = player.getEyeLocation();
        Vector direction = eyeLocation.getDirection();
        Block targetBlock = player.getTargetBlockExact(6);
        Location spawnBlockLocation = targetBlock != null
                ? targetBlock.getLocation().add(0, 1, 0)
                : eyeLocation.add(direction.multiply(6));

        if (!spawnBlockLocation.getBlock().getType().isAir()) {
            United.messenger().send(player, "mob-net.invalid-spawn-location");
            return;
        }

        var spawnLocation = spawnBlockLocation.add(0.5, 0.5, 0.5);
        EntityType capturedEntityType = storedMob.snapshot().getEntityType();
        if (!LandsHook.isAllowed(player, spawnLocation, PermissionType.PLACE, capturedEntityType)) {
            United.messenger().send(player, "mob-net.no-release-permission");
            return;
        }
        if (isHostileInPeaceful(spawnLocation.getWorld(), capturedEntityType)) {
            United.messenger().send(player, "mob-net.invalid-spawn-location");
            return;
        }

        Entity newMob = storedMob.snapshot().createEntity(spawnLocation);
        if (newMob == null || !newMob.isValid()) {
            United.messenger().send(player, "mob-net.invalid-spawn-location");
            return;
        }
        if (storedMob.legacyName() != null) {
            newMob.customName(storedMob.legacyName());
        }

        int currentAmount = itemInHand.getAmount();
        if (currentAmount > 1) {
            itemInHand.setAmount(currentAmount - 1);
        } else {
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        }

        ParticleBuilder particles = new ParticleBuilder(Particle.HAPPY_VILLAGER);
        particles.count(100).location(spawnLocation).offset(1, 1, 1).spawn();
        player.playSound(player.getLocation(), "ui.toast.out", 1.0f, 1.0f);
    }

    private StoredMob readStoredMob(ItemStack item) {
        PersistentDataContainer data = item.getItemMeta().getPersistentDataContainer();
        String snapshotData = data.get(mobDataKey, PersistentDataType.STRING);
        if (snapshotData == null) {
            return readLegacyMob(item);
        }
        Long catchTime = data.get(catchTimeKey, PersistentDataType.LONG);
        try {
            EntitySnapshot snapshot = Bukkit.getEntityFactory().createEntitySnapshot(snapshotData);
            return new StoredMob(snapshot, catchTime == null ? 0 : catchTime, null);
        } catch (IllegalArgumentException e) {
            United.logger().error("Could not read mob net entity data: " + e);
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private StoredMob readLegacyMob(ItemStack item) {
        JsonObject itemJson = Bukkit.getUnsafe().serializeItemAsJson(item);
        if (!(itemJson.get("components") instanceof JsonObject components)) {
            return null;
        }
        if (!(components.get("minecraft:custom_data") instanceof JsonObject customData)) {
            return null;
        }
        EntityType entityType = resolveEntityType(getString(customData, "ulc_type"));
        if (entityType == null) {
            return null;
        }

        StringBuilder snbt = new StringBuilder("{id:").append(quote(entityType.getKey().asString()));
        snbt.append(",Age:").append(getInt(customData, "ulc_age"));
        snbt.append(",Variant:").append(getInt(customData, "ulc_variant2"));
        snbt.append(",CollarColor:").append(getInt(customData, "ulc_collarColor")).append('b');
        snbt.append(",Tame:").append(getInt(customData, "ulc_tame")).append('b');
        String variant = getString(customData, "ulc_variant");
        if (!variant.isEmpty()) {
            snbt.append(",variant:").append(quote(variant));
        }
        String mobType = getString(customData, "ulc_mtype");
        if (!mobType.isEmpty()) {
            snbt.append(",Type:").append(quote(mobType));
        }
        if (customData.get("ulc_owner") instanceof JsonArray owner && owner.size() == 4) {
            snbt.append(",Owner:[I;");
            for (int i = 0; i < 4; i++) {
                if (i > 0) {
                    snbt.append(',');
                }
                snbt.append(owner.get(i).getAsInt());
            }
            snbt.append(']');
        }
        snbt.append('}');

        try {
            EntitySnapshot snapshot = Bukkit.getEntityFactory().createEntitySnapshot(snbt.toString());
            Component legacyName = parseLegacyName(getString(customData, "ulc_customName"));
            return new StoredMob(snapshot, getLong(customData, "ulc_catchtime"), legacyName);
        } catch (IllegalArgumentException e) {
            United.logger().error("Could not read legacy mob net data: " + e);
            return null;
        }
    }

    private Component parseLegacyName(String rawName) {
        if (rawName.isEmpty()) {
            return null;
        }
        try {
            return GsonComponentSerializer.gson().deserialize(rawName);
        } catch (RuntimeException e) {
            return Component.text(rawName);
        }
    }

    private static String getString(JsonObject json, String key) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : "";
    }

    private static int getInt(JsonObject json, String key) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsInt() : 0;
    }

    private static long getLong(JsonObject json, String key) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsLong() : 0;
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private boolean isHostileInPeaceful(World world, EntityType entityType) {
        Class<? extends Entity> entityClass = entityType.getEntityClass();
        return world.getDifficulty() == Difficulty.PEACEFUL
                && entityClass != null
                && Enemy.class.isAssignableFrom(entityClass);
    }

    private EntityType resolveEntityType(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String resolved = switch (name) {
            case "MUSHROOM_COW" -> "MOOSHROOM";
            case "SNOWMAN" -> "SNOW_GOLEM";
            default -> name;
        };
        try {
            return EntityType.valueOf(resolved);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private boolean isHunter(Player player) {
        return Utils.isInJob(player, "Hunter");
    }

    private boolean isFarmer(Player player) {
        return Utils.isInJob(player, "Farmer");
    }

    private boolean isInEntityList(Entity entity, List<String> entities) {
        return entities.contains(entity.getType().toString());
    }

}
