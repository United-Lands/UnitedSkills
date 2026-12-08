package org.unitedlands.skills.commands.handlers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.unitedlands.classes.BaseCommandHandler;
import org.unitedlands.interfaces.IMessageProvider;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.skills.points.PointsManager;
import org.unitedlands.utils.United;

public abstract class PointsHandler extends BaseCommandHandler<UnitedSkills> {

    private static final List<String> JOBS = List.of("farmer", "hunter", "woodcutter", "fisherman", "digger", "miner",
            "brewer");

    protected PointsHandler(UnitedSkills plugin, IMessageProvider messageProvider) {
        super(plugin, messageProvider);
    }

    protected abstract boolean apply(PointsManager pointsManager, UUID uuid, String jobName, int amount);

    protected abstract String successMessageKey();

    @Override
    public List<String> handleTab(CommandSender sender, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        } else if (args.length == 2) {
            return JOBS;
        }
        return new ArrayList<>();
    }

    @Override
    public void handleCommand(CommandSender sender, String[] args) {
        if (args.length != 3) {
            send(sender, "points.usage");
            return;
        }

        OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(args[0]);
        if (player == null) {
            player = Bukkit.getOfflinePlayer(args[0]);
        }
        if (player.getName() == null || (!player.isOnline() && !player.hasPlayedBefore())) {
            send(sender, "points.player-not-found");
            return;
        }

        String jobName = args[1].toLowerCase(Locale.ROOT);
        if (!JOBS.contains(jobName)) {
            send(sender, "points.invalid-job", args[1]);
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            send(sender, "points.invalid-number");
            return;
        }
        if (amount <= 0) {
            send(sender, "points.invalid-number");
            return;
        }

        PointsManager pointsManager = plugin.getPointsManager();
        UUID uuid = player.getUniqueId();
        boolean applied = apply(pointsManager, uuid, jobName, amount);
        if (applied) {
            send(sender, successMessageKey(), amount, player.getName(), jobName);
        } else {
            send(sender, "points.not-enough", player.getName(), pointsManager.getPoints(uuid, jobName), jobName);
        }
        pointsManager.evictIfOffline(uuid);
    }

    private void send(CommandSender sender, String key, Object... values) {
        United.messenger().send(sender, key, values);
    }
}
