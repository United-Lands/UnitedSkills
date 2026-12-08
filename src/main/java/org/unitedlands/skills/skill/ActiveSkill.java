package org.unitedlands.skills.skill;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.unitedlands.UnitedLib;
import org.unitedlands.skills.events.SkillActivateEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ActiveSkill extends Skill {
    private static final Map<SkillType, Map<UUID, Long>> skillDurations = new EnumMap<>(SkillType.class);
    Player player = getPlayer();
    private HashMap<UUID, Long> cooldowns = null;
    private HashMap<UUID, Long> activeDurations = null;

    public ActiveSkill(Player player, SkillType type) {
        super(player, type);
    }

    public ActiveSkill(Player player, SkillType type, HashMap<UUID, Long> cooldowns, HashMap<UUID, Long> activeDurations) {
        this(player, type);
        this.cooldowns = cooldowns;
        this.activeDurations = activeDurations;
    }

    /**
     * Attempts to activate a skill with a cooldown and duration
     */
    public boolean activate() {
        int cooldownTime = getCooldown();
        int durationTime = getDuration();
        if (isAnySkillActive()) {
            player.sendActionBar(Component
                    .text(getFormattedName() + " is active for " + getSecondsLeft(activeDurations) + "s", NamedTextColor.RED));
            player.playSound(player, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 1f, 1f);
            return false;
        }
        if (isOnCooldown()) {
            notifyOnCooldown();
            return false;
        }
        SkillActivateEvent event = new SkillActivateEvent(player, this);
        Bukkit.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled())
            return false;
        notifyActivation();
        addTime(durationTime, activeDurations);
        addTime(durationTime, skillDurations.computeIfAbsent(getType(), t -> new HashMap<>()));
        addTime(cooldownTime, cooldowns);
        sendBossBar();
        return true;
    }


    private void sendBossBar() {
        final Component name = Component.text(getFormattedName() + ": ", NamedTextColor.YELLOW);
        Component time = Component.text(getSecondsLeft() + "s", NamedTextColor.GOLD);
        BossBar bossBar = BossBar.bossBar(name.append(time), 1, BossBar.Color.GREEN, BossBar.Overlay.PROGRESS);
        player.showBossBar(bossBar);
        Bukkit.getScheduler().runTaskTimer(getUnitedSkills(), task -> {
            if (bossBar.progress() <= 0.0) {
                task.cancel();
                player.hideBossBar(bossBar);
                return;
            }
            bossBar.name(name.append(Component.text(getSecondsLeft() + "s", NamedTextColor.GOLD)));
            bossBar.progress(Math.max(0.0F, (float) getSecondsLeft() / getDuration()));
        }, 0, 20L);
    }

    public int getCooldown() {
        int cooldown = getConfig().getInt("skills." + getName() + "." + getLevel() + "." + "cooldown");
        if (hasFullMasterworkSet()) {
            // reduce by 10% if they have the full set.
            cooldown = (int) Math.floor(cooldown * 0.9);
        }
        return cooldown;
    }

    private boolean hasFullMasterworkSet() {
        ArrayList<ItemStack> masterworkSet = new ArrayList<>();
        var itemFactory = UnitedLib.getInstance().getItemFactory();

        masterworkSet.add(itemFactory.getItemStack("masterwork_sword", 1));
        masterworkSet.add(itemFactory.getItemStack("masterwork_pickaxe", 1));
        masterworkSet.add(itemFactory.getItemStack("masterwork_axe", 1));
        masterworkSet.add(itemFactory.getItemStack("masterwork_shovel", 1));
        masterworkSet.add(itemFactory.getItemStack("masterwork_hoe", 1));

        List<ItemStack> inventoryContents = Arrays.stream(player.getInventory().getContents()).toList();
        return new HashSet<>(inventoryContents).containsAll(masterworkSet);
    }

    public int getDuration() {
        return getConfig().getInt("skills." + getName() + "." + getLevel() + "." + "duration");
    }

    private void notifyOnCooldown() {
        player.sendActionBar(Component
                .text(getFormattedName() + " can be re-activated in " +
                        getRemainingCooldownTime() + "s", NamedTextColor.RED));
        player.playSound(player, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 1f, 1f);
    }

    private void addTime(int time, Map<UUID, Long> map) {
        @NotNull UUID uuid = player.getUniqueId();
        map.put(uuid, System.currentTimeMillis() + (time * 1000L));
    }

    private long getRemainingCooldownTime() {
        if (player == null)
            return 0;
        UUID uuid = player.getUniqueId();
        return (cooldowns.get(uuid) - System.currentTimeMillis()) / 1000;
    }

    public long getSecondsLeft() {
        return getSecondsLeft(skillDurations.get(getType()));
    }

    private long getSecondsLeft(Map<UUID, Long> durations) {
        if (player == null || durations == null)
            return 0;
        Long end = durations.get(player.getUniqueId());
        if (end == null)
            return 0;
        return Math.max(0, (end - System.currentTimeMillis()) / 1000);
    }

    public boolean isOnCooldown() {
        UUID uuid = player.getUniqueId();
        return cooldowns.containsKey(uuid) && cooldowns.get(uuid) > System.currentTimeMillis();
    }

    public boolean isActive() {
        Map<UUID, Long> durations = skillDurations.get(getType());
        if (durations == null)
            return false;
        Long end = durations.get(player.getUniqueId());
        return end != null && end > System.currentTimeMillis();
    }

    private boolean isAnySkillActive() {
        UUID uuid = player.getUniqueId();
        return activeDurations.containsKey(uuid) && activeDurations.get(uuid) > System.currentTimeMillis();
    }

}
