package org.unitedlands.skills.abilities;

import com.destroystokyo.paper.ParticleBuilder;
import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.actions.BlockActionInfo;
import com.gamingmesh.jobs.container.ActionType;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.unitedlands.annotations.UnitedListener;
import org.unitedlands.skills.LootTable;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.config.UnitedSkillsConfig;
import org.unitedlands.skills.hooks.LandsHook;
import org.unitedlands.skills.Utils;
import org.unitedlands.skills.skill.ActiveSkill;
import org.unitedlands.skills.skill.Skill;
import org.unitedlands.skills.skill.SkillTimers;
import org.unitedlands.skills.skill.SkillType;
import org.unitedlands.unitedlands.classes.PermissionType;

import java.util.List;

import static org.unitedlands.skills.Utils.canActivate;
import static org.unitedlands.skills.Utils.wasRecentlyPlaced;

@UnitedListener
public class DiggerAbilities implements Listener {
    private static final int[][] MINING_COORD_OFFSETS = new int[][] { { 0, 0 }, { 0, -1 }, { -1, 0 }, { 0, 1 },
            { 1, 0 }, { -1, -1 }, { -1, 1 }, { 1, -1 }, { 1, 1 }, };
    private final UnitedSkills unitedSkills;
    private final SkillTimers timers = new SkillTimers();

    public DiggerAbilities() {
        this.unitedSkills = UnitedSkills.getInstance();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMineralFinderBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (event.isCancelled())
            return;
        if (!isDigger(player)) {
            return;
        }

        Skill mineralFinder = new Skill(player, SkillType.MINERAL_FINDER);
        if (mineralFinder.getLevel() == 0) {
            return;
        }

        var block = event.getBlock();
        if (wasRecentlyPlaced(block)) {
            return;
        }

        LootTable mineralFinderLootTable = new LootTable(UnitedSkillsConfig.get().mineralFinderLoot(), mineralFinder);
        ItemStack randomItem = mineralFinderLootTable.getRandomItem(block);
        if (randomItem != null) {
            block.getWorld().dropItem(block.getLocation(), randomItem);
            mineralFinder.notifyActivation();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArchaeologistBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (event.isCancelled())
            return;
        if (!isDigger(player)) {
            return;
        }

        Skill archaeologist = new Skill(player, SkillType.ARCHAEOLOGIST);
        if (archaeologist.getLevel() == 0) {
            return;
        }

        var block = event.getBlock();
        if (wasRecentlyPlaced(block)) {
            return;
        }

        LootTable archaeologistLootTable = new LootTable(UnitedSkillsConfig.get().archaeologistLoot(), archaeologist);

        ItemStack randomItem = archaeologistLootTable.getRandomItem(block);
        if (randomItem != null) {
            block.getWorld().dropItem(block.getLocation(), randomItem);
            archaeologist.sendActivationActionBar();
        }
    }

    @EventHandler
    public void onBlockDrop(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        if (!isDigger(player)) {
            return;
        }

        Skill excavator = new Skill(player, SkillType.EXCAVATOR);
        if (excavator.isSuccessful()) {
            if (wasRecentlyPlaced(event.getBlock())) {
                return;
            }
            List<Item> items = event.getItems();
            List<String> excavatorItems = UnitedSkillsConfig.get().excavatorItems();
            for (Item item : items) {
                if (excavatorItems.contains(item.getItemStack().getType().toString())) {
                    Utils.multiplyItem(player, item.getItemStack(), 1);
                }
            }
        }
    }

    @EventHandler
    public void onTunnellerActivate(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isDigger(player)) {
            return;
        }
        ActiveSkill tunneller = new ActiveSkill(player, SkillType.TUNNELLER, timers);
        if (canActivate(event, "SHOVEL", tunneller)) {
            tunneller.activate();
        }
    }

    @EventHandler
    public void onRefinerActivate(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!isDigger(player)) {
            return;
        }
        ActiveSkill refiner = new ActiveSkill(player, SkillType.REFINER, timers);
        if (canActivate(event, "SHOVEL", refiner)) {
            refiner.activate();
        }
    }

    @EventHandler
    public void onRefineBreak(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        if (!isDigger(player)) {
            return;
        }
        ActiveSkill refiner = new ActiveSkill(player, SkillType.REFINER, timers);
        if (!refiner.isActive()) {
            return;
        }
        int level = refiner.getLevel();
        Block block = event.getBlockState().getBlock();
        Material blockType = event.getBlockState().getType();
        if (blockType.equals(Material.CLAY) && level == 3) {
            block.getWorld().dropItem(block.getLocation(), new ItemStack(Material.BRICK, 4));
            event.setCancelled(true);
        } else if (blockType.toString().contains("CONCRETE_POWDER") && level >= 2) {
            Material concreteMaterial = Material.getMaterial(blockType.toString().replace("_POWDER", ""));
            assert concreteMaterial != null;
            block.getWorld().dropItem(block.getLocation(), new ItemStack(concreteMaterial));
            event.setCancelled(true);
        } else if (blockType.equals(Material.SAND) && level >= 1) {
            block.getWorld().dropItem(block.getLocation(), new ItemStack(Material.GLASS));
            event.setCancelled(true);
        }

    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTunnelBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!isDigger(player)) {
            return;
        }
        if (event.isCancelled()) {
            return;
        }
        ActiveSkill tunneller = new ActiveSkill(player, SkillType.TUNNELLER, timers);
        if (!tunneller.isActive()) {
            return;
        }
        Block block = event.getBlock();
        createTunnel(player, block);
    }

    @SuppressWarnings("deprecation")
    private void createTunnel(Player player, Block block) {
        BlockFace face = getFacingBlockFace(player);
        boolean isY = face != null && block.getRelative(face.getOppositeFace()).isEmpty();
        boolean isZ = face == BlockFace.EAST || face == BlockFace.WEST;

        int blocksToBreak = 1;
        ActiveSkill tunneller = new ActiveSkill(player, SkillType.TUNNELLER, timers);
        int level = tunneller.getLevel();
        if (level == 1)
            blocksToBreak = 2;
        else if (level == 2)
            blocksToBreak = 5;
        else if (level == 3)
            blocksToBreak = 9;

        for (int i = 0; i < blocksToBreak; i++) {
            ItemStack item = player.getInventory().getItemInMainHand();
            if (!item.getType().toString().contains("SHOVEL")) {
                return;
            }
            int xAdd = MINING_COORD_OFFSETS[i][0];
            int zAdd = MINING_COORD_OFFSETS[i][1];

            Block neighbourBlock;
            if (isY) {
                neighbourBlock = block.getLocation().clone().add(isZ ? 0 : xAdd, zAdd, isZ ? xAdd : 0).getBlock();
            } else {
                neighbourBlock = block.getLocation().clone().add(xAdd, 0, zAdd).getBlock();
            }
            // Skip blocks that should not be mined
            if (neighbourBlock.equals(block))
                continue;
            // Skip any stuff that shovels wouldn't drop, and make sure the level is 1 (i.e.
            // can't break stone)
            if (neighbourBlock.getDrops(item).isEmpty())
                continue;
            if (neighbourBlock.isLiquid())
                continue;

            Material neighbourBlockType = neighbourBlock.getType();

            // Ensure the block is specifically designed to be mined by a shovel.
            if (!Tag.MINEABLE_SHOVEL.isTagged(neighbourBlockType))
                continue;

            if (!LandsHook.isAllowed(player, neighbourBlock.getLocation(), PermissionType.BREAK, neighbourBlockType))
                continue;

            spawnBlockBreakParticles(neighbourBlock);

            Jobs.action(Jobs.getPlayerManager().getJobsPlayer(player),
                    new BlockActionInfo(neighbourBlock, ActionType.BREAK), neighbourBlock);
            neighbourBlock.breakNaturally();
        }
    }

    private void spawnBlockBreakParticles(Block block) {
        ParticleBuilder particle = new ParticleBuilder(Particle.BLOCK_CRUMBLE);
        particle.data(block.getBlockData())
                .location(block.getLocation())
                .count(100)
                .spawn();
    }

    private BlockFace getFacingBlockFace(Entity entity) {
        float yaw = Math.round(entity.getLocation().getYaw() / 90F);

        if ((yaw == -4.0F) || (yaw == 0.0F) || (yaw == 4.0F)) {
            return BlockFace.SOUTH;
        }
        if ((yaw == -1.0F) || (yaw == 3.0F)) {
            return BlockFace.EAST;
        }
        if ((yaw == -2.0F) || (yaw == 2.0F)) {
            return BlockFace.NORTH;
        }
        if ((yaw == -3.0F) || (yaw == 1.0F)) {
            return BlockFace.WEST;
        }
        return null;
    }

    private boolean isDigger(Player player) {
        return Utils.isInJob(player, "Digger");
    }
}
