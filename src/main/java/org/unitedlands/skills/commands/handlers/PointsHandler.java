package org.unitedlands.skills.commands.handlers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import org.unitedlands.utils.Messenger;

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
            send(sender, "messages.points-usage", null);
            return;
        }

        OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(args[0]);
        if (player == null) {
            player = Bukkit.getOfflinePlayer(args[0]);
        }
        if (player.getName() == null || (!player.isOnline() && !player.hasPlayedBefore())) {
            send(sender, "messages.points-error-player-not-found", null);
            return;
        }

        String jobName = args[1].toLowerCase(Locale.ROOT);
        if (!JOBS.contains(jobName)) {
            send(sender, "messages.points-error-invalid-job", Map.of("job-name", args[1]));
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            send(sender, "messages.points-error-invalid-number", null);
            return;
        }
        if (amount <= 0) {
            send(sender, "messages.points-error-invalid-number", null);
            return;
        }

        PointsManager pointsManager = plugin.getPointsManager();
        UUID uuid = player.getUniqueId();
        Map<String, String> replacements = new HashMap<>();
        replacements.put("player-name", player.getName());
        replacements.put("job-name", jobName);
        replacements.put("amount", String.valueOf(amount));
        replacements.put("points", String.valueOf(amount));

        boolean applied = apply(pointsManager, uuid, jobName, amount);
        if (!applied) {
            replacements.put("current-points", String.valueOf(pointsManager.getPoints(uuid, jobName)));
        }
        pointsManager.evictIfOffline(uuid);

        send(sender, applied ? successMessageKey() : "messages.points-error-not-enough", replacements);
    }

    private void send(CommandSender sender, String key, Map<String, String> replacements) {
        Messenger.sendMessage(sender, messageProvider.get(key), replacements, messageProvider.get("messages.prefix"));
    }
}
