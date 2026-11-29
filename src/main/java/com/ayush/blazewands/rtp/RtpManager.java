package com.ayush.blazewands.rtp;

import com.ayush.blazewands.BLAZEWANDS;
import com.ayush.blazewands.wand.SellwandManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class RtpManager {

    private static final class WarmupEntry {
        final Location startLoc;
        final BukkitTask task;

        WarmupEntry(Location startLoc, BukkitTask task) {
            this.startLoc = startLoc;
            this.task = task;
        }
    }

    private final BLAZEWANDS plugin;
    private final Map<UUID, WarmupEntry> activeWarmups = new ConcurrentHashMap<>();

    public RtpManager(BLAZEWANDS plugin) {
        this.plugin = plugin;
    }

    public void startRtp(Player player) {
        String perm = plugin.getConfig().getString("permissions.rtp-use", "blazewands.rtp.use");
        if (!player.hasPermission(perm) && !player.isOp()) {
            player.sendMessage(SellwandManager.color(plugin.getConfig().getString(
                    "rtp.messages.no-permission", "&cYou do not have permission to use /rtp.")));
            return;
        }

        if (!plugin.getConfig().getBoolean("rtp.enabled", true)) {
            player.sendMessage(SellwandManager.color("&cRTP is currently disabled."));
            return;
        }

        List<String> disabledWorlds = plugin.getConfig().getStringList("rtp.disabled-worlds");
        if (disabledWorlds.contains(player.getWorld().getName())) {
            player.sendMessage(SellwandManager.color("&cRTP is disabled in this world."));
            return;
        }

        cancelWarmup(player.getUniqueId(), false);

        int warmupSeconds = Math.max(0, plugin.getConfig().getInt("rtp.warmup-seconds", 3));
        Location origin = player.getLocation().clone();

        if (warmupSeconds <= 0) {
            executeSafeTeleport(player);
            return;
        }

        player.sendMessage(SellwandManager.color(plugin.getConfig()
                .getString("rtp.messages.warmup-started", "&eTeleporting in &6%seconds%s&e. Do not move!")
                .replace("%seconds%", String.valueOf(warmupSeconds))));

        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            activeWarmups.remove(player.getUniqueId());
            if (player.isOnline()) {
                executeSafeTeleport(player);
            }
        }, warmupSeconds * 20L);

        activeWarmups.put(player.getUniqueId(), new WarmupEntry(origin, task));
    }

    public void handleMove(Player player, Location to) {
        if (!plugin.getConfig().getBoolean("rtp.cancel-on-move", true)) return;
        WarmupEntry entry = activeWarmups.get(player.getUniqueId());
        if (entry == null) return;

        if (entry.startLoc.getWorld() != to.getWorld()
                || entry.startLoc.distanceSquared(to) > 0.04) {
            cancelWarmup(player.getUniqueId(), true);
        }
    }

    public void cancelWarmup(UUID uuid, boolean notifyPlayer) {
        WarmupEntry removed = activeWarmups.remove(uuid);
        if (removed != null) {
            removed.task.cancel();
            if (notifyPlayer) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null && p.isOnline()) {
                    p.sendMessage(SellwandManager.color(plugin.getConfig()
                            .getString("rtp.messages.moved-cancelled", "&cTeleport cancelled because you moved!")));
                }
            }
        }
    }

    private void executeSafeTeleport(Player player) {
        World world = player.getWorld();
        Location center = world.getSpawnLocation();
        int minDist = Math.max(100, plugin.getConfig().getInt("rtp.min-distance", 1000));
        int maxDist = Math.max(minDist + 100, plugin.getConfig().getInt("rtp.max-distance", 4000));
        int maxAttempts = Math.max(10, plugin.getConfig().getInt("rtp.max-attempts", 50));

        Location safeLoc = findSafeLocation(world, center, minDist, maxDist, maxAttempts);
        if (safeLoc == null) {
            player.sendMessage(SellwandManager.color(plugin.getConfig()
                    .getString("rtp.messages.no-safe-spot", "&cCould not find a safe teleport location. Try again.")));
            return;
        }

        player.teleport(safeLoc);
        player.sendMessage(SellwandManager.color(plugin.getConfig()
                .getString("rtp.messages.teleport-success", "You have been teleport")));
    }

    private Location findSafeLocation(World world, Location center, int minDist, int maxDist, int maxAttempts) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        for (int i = 0; i < maxAttempts; i++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double distance = rng.nextDouble(minDist, maxDist + 1.0);

            int x = center.getBlockX() + (int) Math.round(Math.cos(angle) * distance);
            int z = center.getBlockZ() + (int) Math.round(Math.sin(angle) * distance);

            double dx = x - center.getX();
            double dz = z - center.getZ();
            if (Math.hypot(dx, dz) < minDist) continue;

            int highestY = world.getHighestBlockYAt(x, z);
            if (highestY <= world.getMinHeight() + 2 || highestY >= world.getMaxHeight() - 3) {
                continue;
            }

            Block ground = world.getBlockAt(x, highestY, z);
            Block feet = world.getBlockAt(x, highestY + 1, z);
            Block head = world.getBlockAt(x, highestY + 2, z);
            Block aboveHead = world.getBlockAt(x, highestY + 3, z);

            if (isUnsafeGround(ground.getType())) continue;
            if (!isOpenAir(feet.getType()) || !isOpenAir(head.getType())) continue;
            if (!aboveHead.isEmpty() && !isOpenAir(aboveHead.getType())) continue;

            return new Location(world, x + 0.5, highestY + 1.0, z + 0.5);
        }
        return null;
    }

    private boolean isUnsafeGround(Material mat) {
        if (mat == null || mat.isAir()) return true;
        String name = mat.name();
        if (name.contains("WATER") || name.contains("LAVA") || name.contains("FIRE")
                || name.contains("MAGMA") || name.contains("CACTUS") || name.contains("CAMPFIRE")
                || name.contains("BERRY_BUSH") || name.contains("POWDER_SNOW") || name.contains("LEAVES")
                || name.contains("WEB") || name.contains("PORTAL") || name.contains("END_GATEWAY")) {
            return true;
        }
        return !mat.isSolid();
    }

    private boolean isOpenAir(Material mat) {
        return mat == Material.AIR || mat == Material.CAVE_AIR || mat == Material.VOID_AIR;
    }
          }
                                              
