package org.unitedlands.skills.abilities;

import com.destroystokyo.paper.ParticleBuilder;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.UnitedLib;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.skill.ActiveSkill;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillTimers;
import org.unitedlands.skills.skill.SkillType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.unitedlands.skills.Utils.canActivate;

@UnitedListener
public class HunterAbilities implements Listener {
    private final SkillTimers timers = new SkillTimers();
    private final HashMap<LivingEntity, Bleeding> bleedingDurations = new HashMap<>();

    private record Bleeding(UUID attackerId, long endsAt) {
    }

    private final NamespacedKey retrieverKey = new NamespacedKey(UnitedSkills.instance(), "retriever-arrow");
    private final NamespacedKey piercingKey = new NamespacedKey(UnitedSkills.instance(), "piercing-arrow");
    private final NamespacedKey focusedKey = new NamespacedKey(UnitedSkills.instance(), "focused-arrow");

    public HunterAbilities() {
        damageBleedingEntities();
    }

    @EventHandler
    public void onMobKill(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        bleedingDurations.remove(entity);

        if (entity.getKiller() == null) {
            return;
        }
        var player = entity.getKiller();
        if (!isHunter(player)) {
            return;
        }
        if (isSpawnerMob(entity)) {
            return;
        }

        Skill selfReflection = new Skill(player, SkillType.SELF_REFLECTION);
        if (selfReflection.getLevel() != 0) {
            int xp = event.getDroppedExp();
            xp = (int) (xp * (1 + (selfReflection.getLevel() * 0.1)));
            event.setDroppedExp(xp);
        }
        if (entity.getType().equals(EntityType.ENDER_DRAGON)) {
            Skill leatherworking = new Skill(player, SkillType.LEATHERWORKING);
            if (leatherworking.isSuccessful()) {
                ItemStack dragonScale = UnitedLib.getInstance().getItemFactory().getItemStack("dragon_scale", 1);
                player.getInventory().addItem(dragonScale);
                leatherworking.notifyActivation();
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        var player = (Player) event.getEntity();
        if (!isHunter(player)) {
            return;
        }
        Skill counterAttack = new Skill(player, SkillType.COUNTER_ATTACK);
        if (counterAttack.getLevel() == 0) {
            return;
        }
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) {
            return;
        }
        Entity entity = event.getDamager();
        if (entity instanceof Player || !(entity instanceof LivingEntity attacker)) {
            return;
        }
        if (!counterAttack.isSuccessful()) {
            return;
        }
        event.setCancelled(true);
        spawnBleedingParticles(attacker, 100);
        attacker.setKiller(player);
        attacker.damage(event.getDamage() / 2);
        counterAttack.notifyActivation();
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrecisionStrike(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) {
            return;
        }
        if (event.getEntity() instanceof Player) {
            return;
        }
        var player = (Player) event.getDamager();
        if (!isHunter(player)) {
            return;
        }
        ActiveSkill precisionStrike = new ActiveSkill(player, SkillType.PRECISION_STRIKE, timers);
        if (precisionStrike.getLevel() == 0) {
            return;
        }
        if (!precisionStrike.isActive()) {
            return;
        }
        if (event.getEntity() instanceof LivingEntity entity) {
            if (bleedingDurations.containsKey(entity)) {
                return;
            }
            int bleedingTimeInSeconds = 15;
            bleedingDurations.put(entity, new Bleeding(player.getUniqueId(),
                    System.currentTimeMillis() + (bleedingTimeInSeconds * 1000L)));
        }
    }

    private void damageBleedingEntities() {
        Bukkit.getScheduler().runTaskTimer(UnitedSkills.instance(), task -> {
            if (bleedingDurations.isEmpty()) {
                return;
            }
            long now = System.currentTimeMillis();
            for (Map.Entry<LivingEntity, Bleeding> entry : new ArrayList<>(bleedingDurations.entrySet())) {
                LivingEntity entity = entry.getKey();
                Bleeding bleeding = entry.getValue();
                boolean hasStoppedBleeding = ((bleeding.endsAt() - now) / 1000L) <= 0;
                if (hasStoppedBleeding || !entity.isValid()) {
                    bleedingDurations.remove(entity);
                    continue;
                }
                Player attacker = Bukkit.getPlayer(bleeding.attackerId());
                if (attacker != null) {
                    entity.setKiller(attacker);
                }
                spawnBleedingParticles(entity, 50);
                entity.damage(2);
            }
        }, 0, 20);
    }

    @EventHandler
    public void onPrecisionStrikeActivate(PlayerInteractEvent event) {
        var player = event.getPlayer();
        if (!isHunter(player)) {
            return;
        }
        ActiveSkill precisionStrike = new ActiveSkill(player, SkillType.PRECISION_STRIKE, timers);
        // The skill should either activate with an axe or a sword.
        if (canActivate(event, "_AXE", precisionStrike) || canActivate(event, "SWORD", precisionStrike)) {
            precisionStrike.activate();
        }
    }

    @EventHandler
    public void onFocusActivate(PlayerInteractEvent event) {
        var player = event.getPlayer();
        if (!isHunter(player)) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || !item.getType().name().endsWith("BOW")) {
            return;
        }
        ActiveSkill focus = new ActiveSkill(player, SkillType.FOCUS, timers);
        if (canActivate(event, "BOW", focus)) {
            focus.activate();
        }
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player shooter)) {
            return;
        }
        var player = shooter;
        if (!isHunter(player)) {
            return;
        }
        if (!(event.getEntity() instanceof Arrow arrow)) {
            return;
        }
        Skill retriever = new Skill(player, SkillType.RETRIEVER);
        if (arrow.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED && retriever.isSuccessful()) {
            arrow.getPersistentDataContainer().set(retrieverKey, PersistentDataType.BOOLEAN, true);
        }
        Skill piercing = new Skill(player, SkillType.PIERCING);
        if (piercing.isSuccessful()) {
            arrow.getPersistentDataContainer().set(piercingKey, PersistentDataType.BOOLEAN, true);
            spawnArrowTrail(arrow, Material.RED_WOOL);
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent event) {

        // Only process arrows
        if (!(event.getEntity() instanceof Arrow arrow))
            return;

        PersistentDataContainer arrowData = arrow.getPersistentDataContainer();
        boolean isRetrieverArrow = arrowData.has(retrieverKey, PersistentDataType.BOOLEAN);
        boolean isPiercingArrow = arrowData.has(piercingKey, PersistentDataType.BOOLEAN);
        arrowData.remove(retrieverKey);
        arrowData.remove(piercingKey);

        // Only process arrows that hit entities
        var hitEntity = event.getHitEntity();
        if (hitEntity == null || !(hitEntity instanceof LivingEntity))
            return;

        // Only process player projectiles
        if (!(event.getEntity().getShooter() instanceof Player shooter))
            return;

        if (!isHunter(shooter))
            return;

        // Retriever skill

        if (isRetrieverArrow) {

            Skill retriever = new Skill(shooter, SkillType.RETRIEVER);
            retriever.sendActivationActionBar();

            shooter.getInventory().addItem(arrow.getItemStack().asOne());
            arrow.remove();
        }
        
        // Piercing & critical hit skill

        // Shouldn't work when hitting players
        if (event.getHitEntity() instanceof Player) {
            return;
        }

        // Shouldn't work when hitting blocks
        if (event.getHitBlock() != null) {
            return;
        }

        Skill piercing = new Skill(shooter, SkillType.PIERCING);
        if (isPiercingArrow) {
            piercing.sendActivationActionBar();
            int modifier = 1;
            if (piercing.getLevel() == 3) {
                modifier = 2;
            }
            arrow.setPierceLevel(arrow.getPierceLevel() + modifier);
        }
        Skill criticalHit = new Skill(shooter, SkillType.CRITICAL_HIT);
        if (criticalHit.isSuccessful()) {
            criticalHit.sendActivationSound();
            spawnBleedingParticles(event.getEntity(), 100);
            arrow.setDamage(arrow.getDamage() * 2);
        }

    }

    @EventHandler(ignoreCancelled = true)
    public void onMobDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player damager)) {
            return;
        }
        var player = damager;
        if (!isHunter(player)) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof Player) {
            return;
        }
        if (!(entity instanceof LivingEntity victim)) {
            return;
        }
        Skill stun = new Skill(player, SkillType.STUN);
        if (stun.isSuccessful()) {
            stun.notifyActivation();
            int level = stun.getLevel();
            victim.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, level * 20, 10));
        }
        Skill criticalHit = new Skill(player, SkillType.CRITICAL_HIT);
        if (criticalHit.isSuccessful()) {
            criticalHit.notifyActivation();
            event.setDamage(event.getDamage() * 2);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onFocusedArrowDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof AbstractArrow arrow)) {
            return;
        }
        if (!arrow.getPersistentDataContainer().has(focusedKey, PersistentDataType.BOOLEAN)) {
            return;
        }
        if (!(arrow.getShooter() instanceof Player player)) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof Player || !(entity instanceof LivingEntity)) {
            return;
        }
        if (!isHunter(player)) {
            return;
        }
        ActiveSkill focus = new ActiveSkill(player, SkillType.FOCUS, timers);
        if (!focus.isActive()) {
            return;
        }
        event.setDamage(event.getDamage() * (1 + (focus.getLevel() * 0.2)));
    }

    @EventHandler
    public void onFocusedArrowShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        var player = (Player) event.getEntity();
        if (!isHunter(player)) {
            return;
        }
        ActiveSkill focus = new ActiveSkill(player, SkillType.FOCUS, timers);
        if (focus.getLevel() == 0) {
            return;
        }
        if (!(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        if (focus.isActive() && event.getForce() == 3F) {
            arrow.getPersistentDataContainer().set(focusedKey, PersistentDataType.BOOLEAN, true);
            spawnArrowTrail(arrow, Material.YELLOW_WOOL);
        }
    }

    private void spawnArrowTrail(AbstractArrow arrow, Material material) {
        ParticleBuilder particle = new ParticleBuilder(Particle.BLOCK_CRUMBLE);
        BlockData blockData = material.createBlockData();
        Bukkit.getScheduler().runTaskTimer(UnitedSkills.instance(), task -> {
            if (!arrow.isValid() || arrow.isInBlock()) {
                task.cancel();
                return;
            }
            particle.data(blockData)
                    .count(5)
                    .location(arrow.getLocation())
                    .spawn();
        }, 0, 1);
    }

    private void spawnBleedingParticles(Entity entity, int amount) {
        ParticleBuilder particle = new ParticleBuilder(Particle.BLOCK_CRUMBLE);
        BlockData redWoolData = Material.RED_WOOL.createBlockData();
        particle.data(redWoolData);
        particle.count(amount);
        particle.location(entity.getLocation());
        particle.spawn();
    }

    @EventHandler
    public void onEntitySpawn(SpawnerSpawnEvent event) {
        event.getEntity().setMetadata("spawner-mob",
                new FixedMetadataValue(UnitedSkills.instance(), "spawner-mob"));
    }

    private boolean isSpawnerMob(Entity entity) {
        return entity.hasMetadata("spawner-mob");
    }

    private boolean isHunter(Player player) {
        return Utils.isInJob(player, "Hunter");
    }
}
