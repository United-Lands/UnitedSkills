package org.unitedlands.skills.skill;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.unitedlands.UnitedLib;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.events.SkillActivateEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

public class ActiveSkill extends Skill {
    private final Player player;
    private final SkillTimers timers;

    public ActiveSkill(Player player, SkillType type, SkillTimers timers) {
        super(player, type);
        this.player = player;
        this.timers = timers;
    }

    /**
     * Attempts to activate a skill with a cooldown and duration
     */
    public boolean activate() {
        int cooldownTime = getCooldown();
        int durationTime = getDuration();
        long anyActiveMillis = timers.remainingAnyActiveMillis(player.getUniqueId());
        if (anyActiveMillis > 0) {
            Utils.sendActionBar(player, "skills.already-active", getFormattedName(), anyActiveMillis / 1000);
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
        timers.start(getType(), player.getUniqueId(), durationTime, cooldownTime);
        sendBossBar(durationTime);
        return true;
    }


    private void sendBossBar(int durationSeconds) {
        if (durationSeconds <= 0) {
            return;
        }
        float durationMillis = durationSeconds * 1000F;
        BossBar bossBar = BossBar.bossBar(bossBarTitle(), 1, BossBar.Color.GREEN, BossBar.Overlay.PROGRESS);
        player.showBossBar(bossBar);
        Bukkit.getScheduler().runTaskTimer(UnitedSkills.instance(), task -> {
            long remainingMillis = timers.remainingActiveMillis(getType(), player.getUniqueId());
            if (remainingMillis <= 0) {
                task.cancel();
                player.hideBossBar(bossBar);
                return;
            }
            bossBar.name(bossBarTitle());
            bossBar.progress(Math.min(1.0F, remainingMillis / durationMillis));
        }, 0, 20L);
    }

    private Component bossBarTitle() {
        return Utils.message(player, "skills.bossbar", getFormattedName(), getSecondsLeft());
    }

    public int getCooldown() {
        int cooldown = getLevelConfig(getLevel()).cooldownOrZero();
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
        return getLevelConfig(getLevel()).durationOrZero();
    }

    private void notifyOnCooldown() {
        Utils.sendActionBar(player, "skills.on-cooldown", getFormattedName(), getRemainingCooldownTime());
        player.playSound(player, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 1f, 1f);
    }

    private long getRemainingCooldownTime() {
        return timers.remainingCooldownMillis(player.getUniqueId()) / 1000;
    }

    public long getSecondsLeft() {
        return timers.remainingActiveMillis(getType(), player.getUniqueId()) / 1000;
    }

    public boolean isOnCooldown() {
        return timers.remainingCooldownMillis(player.getUniqueId()) > 0;
    }

    public boolean isActive() {
        return timers.remainingActiveMillis(getType(), player.getUniqueId()) > 0;
    }

}
