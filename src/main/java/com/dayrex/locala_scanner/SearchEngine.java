package com.dayrex.locala_scanner;

import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

public final class SearchEngine {
    public record Hit(BlockPos pos, String id) {}
    private final List<int[]> chunkOrder = new ArrayList<>();
    private final List<Hit> hits = new ArrayList<>();
    private String query = "";
    private int chunkIndex;
    private int blockIndex;
    private int checkedChunks;
    private int skippedChunks;
    private boolean running;
    private String status = "Ready. Try: find chest";

    private static final int MAX_CHUNKS = 1000;
    private static final int BLOCKS_PER_TICK = 4096;

    public void start(String rawQuery, MinecraftClient client) {
        if (client.world == null || client.player == null) {
            status = "Enter a single-player world before searching.";
            return;
        }
        String q = rawQuery.toLowerCase(Locale.ROOT).trim();
        int at = q.indexOf("find ");
        if (at >= 0) q = q.substring(at + 5).trim();
        if (q.isBlank()) {
            status = "Type a target, for example: find chest";
            return;
        }
        query = q;
        hits.clear();
        chunkOrder.clear();
        chunkIndex = blockIndex = checkedChunks = skippedChunks = 0;
        int pcx = client.player.getBlockX() >> 4;
        int pcz = client.player.getBlockZ() >> 4;
        // Spiral order, capped to exactly 1000 candidate chunks.
        for (int radius = 0; chunkOrder.size() < MAX_CHUNKS; radius++) {
            if (radius == 0) {
                chunkOrder.add(new int[]{pcx, pcz});
                continue;
            }
            for (int dx = -radius; dx <= radius && chunkOrder.size() < MAX_CHUNKS; dx++) {
                chunkOrder.add(new int[]{pcx + dx, pcz - radius});
            }
            for (int dz = -radius + 1; dz <= radius && chunkOrder.size() < MAX_CHUNKS; dz++) {
                chunkOrder.add(new int[]{pcx + radius, pcz + dz});
            }
            for (int dx = radius - 1; dx >= -radius && chunkOrder.size() < MAX_CHUNKS; dx--) {
                chunkOrder.add(new int[]{pcx + dx, pcz + radius});
            }
            for (int dz = radius - 1; dz > -radius && chunkOrder.size() < MAX_CHUNKS; dz--) {
                chunkOrder.add(new int[]{pcx - radius, pcz + dz});
            }
        }
        running = true;
        status = "Searching for '" + query + "'...";
    }

    public void cancel() {
        running = false;
        status = "Search cancelled. " + checkedChunks + " loaded chunks checked.";
    }

    public void tick(MinecraftClient client) {
        if (!running || client.world == null || client.player == null) return;
        int budget = BLOCKS_PER_TICK;
        while (budget > 0 && chunkIndex < chunkOrder.size()) {
            int[] c = chunkOrder.get(chunkIndex);
            if (blockIndex == 0) {
                if (!client.world.getChunkManager().isChunkLoaded(c[0], c[1])) {
                    skippedChunks++;
                    chunkIndex++;
                    continue;
                }
                checkedChunks++;
            }
            WorldChunk chunk = client.world.getChunkManager().getWorldChunk(c[0], c[1]);
            if (chunk == null) {
                skippedChunks++;
                chunkIndex++;
                blockIndex = 0;
                continue;
            }
            int minY = client.world.getBottomY();
            int height = client.world.getHeight();
            int total = 16 * 16 * height;
            int end = Math.min(total, blockIndex + budget);
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int i = blockIndex; i < end; i++) {
                int x = i & 15;
                int z = (i >> 4) & 15;
                int y = minY + (i >> 8);
                pos.set((c[0] << 4) + x, y, (c[1] << 4) + z);
                String id = Registries.BLOCK.getId(chunk.getBlockState(pos).getBlock()).getPath();
                if (matches(id, query) && hits.size() < 256) {
                    hits.add(new Hit(pos.toImmutable(), id));
                }
            }
            int used = end - blockIndex;
            budget -= used;
            blockIndex = end;
            if (blockIndex >= total) {
                chunkIndex++;
                blockIndex = 0;
            }
        }
        if (chunkIndex >= chunkOrder.size()) {
            running = false;
            status = "Finished. " + hits.size() + " match(es), " + checkedChunks +
                    " loaded chunks checked; " + skippedChunks + " unloaded chunks skipped.";
        } else {
            status = "Searching '" + query + "' — " + chunkIndex + "/" + MAX_CHUNKS +
                    " chunks visited, " + checkedChunks + " loaded, " + hits.size() + " matches.";
        }
    }

    private boolean matches(String id, String q) {
        if (id.contains(q)) return true;
        if (q.equals("container")) return id.contains("chest") || id.contains("barrel") || id.contains("shulker");
        if (q.equals("base") || q.equals("activity")) return id.contains("chest") || id.contains("barrel") ||
                id.contains("sign") || id.contains("furnace") || id.contains("crafting_table");
        return false;
    }

    public List<Hit> hits() { return Collections.unmodifiableList(hits); }
    public String status() { return status; }
    public boolean running() { return running; }
    public int progress() { return chunkIndex; }
}
