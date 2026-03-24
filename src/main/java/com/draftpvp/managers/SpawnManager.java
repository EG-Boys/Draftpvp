package com.draftpvp.managers;

import com.draftpvp.DraftPvP;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.Random;

public class SpawnManager {

    private final DraftPvP plugin;
    private final Random random = new Random();

    public SpawnManager(DraftPvP plugin) {
        this.plugin = plugin;
    }

    public Location getRandomSafeLocation() {
        String worldName = plugin.getConfig().getString("spawn.world", "world");
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            plugin.getLogger().severe("World '" + worldName + "' not found!");
            return null;
        }

        int minDist = plugin.getConfig().getInt("spawn.min-distance-from-spawn", 1000);
        int maxDist = plugin.getConfig().getInt("spawn.max-distance-from-spawn", 10000);
        int maxAttempts = plugin.getConfig().getInt("spawn.max-safe-location-attempts", 50);

        Location worldSpawn = world.getSpawnLocation();

        for (int i = 0; i < maxAttempts; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            int distance = minDist + random.nextInt(maxDist - minDist + 1);

            int x = worldSpawn.getBlockX() + (int) (Math.cos(angle) * distance);
            int z = worldSpawn.getBlockZ() + (int) (Math.sin(angle) * distance);

            int y = world.getHighestBlockYAt(x, z);
            Block block = world.getBlockAt(x, y, z);
            Block above1 = world.getBlockAt(x, y + 1, z);
            Block above2 = world.getBlockAt(x, y + 2, z);

            if (isSafeGround(block.getType()) && isPassable(above1.getType()) && isPassable(above2.getType())) {
                return new Location(world, x + 0.5, y + 1, z + 0.5);
            }
        }

        // Fallback: just pick something above ground
        int x = worldSpawn.getBlockX() + (random.nextBoolean() ? 1 : -1) * (minDist + random.nextInt(500));
        int z = worldSpawn.getBlockZ() + (random.nextBoolean() ? 1 : -1) * (minDist + random.nextInt(500));
        int y = world.getHighestBlockYAt(x, z) + 1;
        return new Location(world, x + 0.5, y, z + 0.5);
    }

    private boolean isSafeGround(Material material) {
        return material.isSolid() &&
               material != Material.LAVA &&
               material != Material.FIRE &&
               material != Material.SOUL_FIRE &&
               material != Material.MAGMA_BLOCK &&
               material != Material.CACTUS &&
               material != Material.SWEET_BERRY_BUSH &&
               material != Material.WITHER_ROSE &&
               material != Material.CAMPFIRE &&
               material != Material.SOUL_CAMPFIRE &&
               material != Material.POINTED_DRIPSTONE;
    }

    private boolean isPassable(Material material) {
        return !material.isSolid() &&
               material != Material.LAVA &&
               material != Material.FIRE &&
               material != Material.SOUL_FIRE;
    }
}
