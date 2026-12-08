package org.unitedlands.skills.abilities;

import com.destroystokyo.paper.ParticleBuilder;
import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.actions.BlockActionInfo;
import com.gamingmesh.jobs.container.ActionType;
import com.palmergames.bukkit.towny.object.TownyPermission;
import com.palmergames.bukkit.towny.utils.PlayerCacheUtil;
import com.songoda.ultimatetimber.api.UltimateTimberApi;
import com.songoda.ultimatetimber.api.event.TreeFallEvent;

import com.songoda.ultimatetimber.api.manager.SaplingManager;
import com.songoda.ultimatetimber.api.tree.DetectedTree;
import com.songoda.ultimatetimber.api.tree.TreeBlock;
import com.songoda.ultimatetimber.api.tree.TreeDefinition;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.skill.ActiveSkill;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillType;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.UUID;

import static org.unitedlands.skills.Utils.*;

public class WoodcutterAbilities implements Listener {

    private final UnitedSkills unitedSkills;
    private final HashMap<UUID, Long> cooldowns = new HashMap<>();
    private final HashMap<UUID, Long> durations = new HashMap<>();

    public WoodcutterAbilities(UnitedSkills unitedSkills) {
        this.unitedSkills = unitedSkills;
    }

    @EventHandler
    public void onAxeInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isWoodCutter(player)) {
            return;
        }
        ActiveSkill treeFeller = new ActiveSkill(player, SkillType.TREE_FELLER, cooldowns, durations);
        if (canActivate(event, "_AXE", treeFeller)) {
            treeFeller.activate();
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onTreeFell(TreeFallEvent event) {

        Player player = event.getPlayer();
        if (!isWoodCutter(player)) {
            event.setCancelled(true);
            return;
        }
        ActiveSkill treeFeller = new ActiveSkill(player, SkillType.TREE_FELLER, cooldowns, durations);
        if (!treeFeller.isActive()) {
            event.setCancelled(true);
            return;
        }
        int counter = 0;
        for (TreeBlock<Block> treeBlock : event.getDetectedTree().getDetectedTreeBlocks().getLogBlocks()) {
            if (counter > 10) {
                break;
            }
            Block block = treeBlock.getBlock();
            Jobs.action(Jobs.getPlayerManager().getJobsPlayer(player), new BlockActionInfo(block, ActionType.BREAK),
                    block);
            counter++;
        }
        Skill reforestation = new Skill(player, SkillType.REFORESTATION);
        if (reforestation.getLevel() == 0) {
            return;
        }
        if (reforestation.isSuccessful()) {
            SaplingManager saplingManager = UltimateTimberApi.getSaplingManager();
            DetectedTree tree = event.getDetectedTree();
            Bukkit.getScheduler().runTask(unitedSkills, () -> {
                try {
                    Method internalReplant = saplingManager.getClass().getDeclaredMethod("internalReplant",
                            TreeDefinition.class, TreeBlock.class);
                    internalReplant.setAccessible(true);
                    internalReplant.invoke(saplingManager, tree.getTreeDefinition(),
                            tree.getDetectedTreeBlocks().getInitialLogBlock());
                } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
                    throw new RuntimeException(e);
                }
                ParticleBuilder greenParticle = new ParticleBuilder(Particle.HAPPY_VILLAGER);
                greenParticle.count(25)
                        .location(tree.getDetectedTreeBlocks().getInitialLogBlock().getLocation().toCenterLocation())
                        .spawn();
            });
        }
    }

    @EventHandler (priority = EventPriority.LOW)
    public void onPreciseCut(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (event.isCancelled())
        {
            return;
        }
        if (!isWoodCutter(player)) {
            return;
        }
        Skill precisionCutting = new Skill(player, SkillType.PRECISION_CUTTING);
        Material material = event.getBlock().getType();
        if (!material.toString().contains("LOG")) {
            return;
        }

        // Perform towny check to see if player is allowed to break blocks in that location
        if (!PlayerCacheUtil.getCachePermission(player, event.getBlock().getLocation(), event.getBlock().getType(),
                TownyPermission.ActionType.DESTROY)) {
            return;
        }

        if (precisionCutting.isSuccessful()) {
            if (wasRecentlyPlaced(event.getBlock())) {
                return;
            }
            multiplyItem(player, new ItemStack(material), 2);
        }
    }

    private boolean isWoodCutter(Player player) {
        return isInJob(player, "Woodcutter");
    }

}
