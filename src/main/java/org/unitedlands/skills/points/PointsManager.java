package org.unitedlands.skills.points;

import com.gamingmesh.jobs.Jobs;
import com.gamingmesh.jobs.container.JobProgression;
import com.gamingmesh.jobs.container.JobsPlayer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.unitedlands.skills.UnitedSkills;
import org.unitedlands.utils.United;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public class PointsManager {

    private static final List<String> JOBS = List.of("Brewer", "Digger", "Farmer", "Fisherman", "Hunter", "Miner",
            "Woodcutter");
    private static final long PRELOAD_TIMEOUT_TICKS = 20L * 60;

    private static PointsManager instance;

    private final File playersFolder;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "UnitedSkills-PlayerData");
        thread.setDaemon(true);
        return thread;
    });

    public static PointsManager instance() {
        return instance;
    }

    public PointsManager() {
        instance = this;
        this.playersFolder = new File(UnitedSkills.instance().getDataFolder(), "players");
    }

    public int getPoints(UUID uuid, String jobName) {
        return get(uuid).getPoints(jobName);
    }

    public void addPoints(UUID uuid, String jobName, int amount) {
        PlayerData data = get(uuid);
        data.addPoints(jobName, amount);
        save(data, "add " + amount + " " + jobName + " points");
    }

    public boolean removePoints(UUID uuid, String jobName, int amount) {
        PlayerData data = get(uuid);
        if (!data.removePoints(jobName, amount)) {
            return false;
        }
        save(data, "remove " + amount + " " + jobName + " points");
        return true;
    }

    public void preload(UUID uuid) {
        get(uuid);
        if (UnitedSkills.instance().isEnabled()) {
            Bukkit.getScheduler().runTaskLater(UnitedSkills.instance(), () -> evictIfOffline(uuid), PRELOAD_TIMEOUT_TICKS);
        }
    }

    public void handleJoin(Player player) {
        PlayerData data = get(player.getUniqueId());
        if (data.isPersisted()) {
            return;
        }
        data.set("name", player.getName());
        for (String job : JOBS) {
            data.set(PlayerData.key(job), getInitialPoints(player, job));
        }
        save(data, "create player file");
    }

    public void handleQuit(UUID uuid) {
        cache.remove(uuid);
    }

    public void evictIfOffline(UUID uuid) {
        if (Bukkit.getPlayer(uuid) == null) {
            cache.remove(uuid);
        }
    }

    public void shutdown() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(30, TimeUnit.SECONDS)) {
                United.logger().error("Timed out while saving player data, some changes may be lost.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        cache.clear();
    }

    private PlayerData get(UUID uuid) {
        return cache.computeIfAbsent(uuid, this::load);
    }

    private PlayerData load(UUID uuid) {
        try {
            return writer.submit(() -> read(uuid)).get();
        } catch (RejectedExecutionException e) {
            return read(uuid);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return read(uuid);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Could not load player data for " + uuid, e.getCause());
        }
    }

    private PlayerData read(UUID uuid) {
        File file = new File(playersFolder, uuid + ".yml");
        YamlConfiguration yaml = new YamlConfiguration();
        if (!file.exists()) {
            return new PlayerData(file, yaml, true, false);
        }
        try {
            yaml.load(file);
            return new PlayerData(file, yaml, true, true);
        } catch (IOException | InvalidConfigurationException e) {
            United.logger().error("Could not read " + file.getPath() + " (" + e.getMessage()
                    + "). Changes to this player's points will not be saved until the file is fixed.");
            return new PlayerData(file, yaml, false, true);
        }
    }

    private void save(PlayerData data, String change) {
        if (!data.isWritable()) {
            United.logger().error("Not saving " + data.getFile().getPath() + " (unreadable file), lost change: "
                    + change);
            return;
        }
        String content = data.serialize();
        data.markPersisted();
        Runnable task = () -> write(data.getFile(), content);
        try {
            writer.execute(task);
        } catch (RejectedExecutionException e) {
            task.run();
        }
    }

    private void write(File file, String content) {
        try {
            Path target = file.toPath();
            Files.createDirectories(target.getParent());
            Path temp = target.resolveSibling(file.getName() + ".tmp");
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            United.logger().error("Could not save " + file.getPath() + ": " + e);
        }
    }

    private int getInitialPoints(Player player, String jobName) {
        JobsPlayer jobsPlayer = Jobs.getPlayerManager().getJobsPlayer(player);
        if (jobsPlayer == null) {
            return 1;
        }
        for (JobProgression job : jobsPlayer.getJobProgression()) {
            if (job.getJob().getName().equals(jobName)) {
                if (jobName.equals("Hunter")) {
                    int modifier = (int) Math.floor((double) job.getLevel() / 5);
                    return job.getLevel() + (modifier * 2);
                }
                return job.getLevel();
            }
        }
        return 1;
    }

    private static final class PlayerData {
        private final File file;
        private final YamlConfiguration yaml;
        private final boolean writable;
        private volatile boolean persisted;

        private PlayerData(File file, YamlConfiguration yaml, boolean writable, boolean persisted) {
            this.file = file;
            this.yaml = yaml;
            this.writable = writable;
            this.persisted = persisted;
        }

        static String key(String jobName) {
            return jobName.toLowerCase(Locale.ROOT) + "-points";
        }

        synchronized int getPoints(String jobName) {
            return yaml.getInt(key(jobName));
        }

        synchronized void addPoints(String jobName, int amount) {
            yaml.set(key(jobName), yaml.getInt(key(jobName)) + amount);
        }

        synchronized boolean removePoints(String jobName, int amount) {
            int newPoints = yaml.getInt(key(jobName)) - amount;
            if (newPoints < 0) {
                return false;
            }
            yaml.set(key(jobName), newPoints);
            return true;
        }

        synchronized void set(String path, Object value) {
            yaml.set(path, value);
        }

        synchronized String serialize() {
            return yaml.saveToString();
        }

        File getFile() {
            return file;
        }

        boolean isWritable() {
            return writable;
        }

        boolean isPersisted() {
            return persisted;
        }

        void markPersisted() {
            persisted = true;
        }
    }
}
