package com.betterbottle;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = BetterBottle.ID)
public class Accelerator {
    private static final int DURATION = 600, MAX = 32;
    private static final Map<World, Map<BlockPos, int[]>> ACTIVE = new HashMap<>(); // {speed, ticks left}

    static String use(World world, BlockPos pos, ItemStack stack, boolean free) {
        TileEntity te = world.getTileEntity(pos);
        if (!(te instanceof ITickable) && !world.getBlockState(pos).getBlock().getTickRandomly())
            return "Nothing to speed up here";
        Map<BlockPos, int[]> map = ACTIVE.computeIfAbsent(world, w -> new HashMap<>());
        int[] a = map.get(pos);
        int speed = a == null ? 2 : a[0] * 2;
        if (speed > MAX) return "Already at max speed (x" + MAX + ")";
        long cost = a == null ? DURATION : (long) (speed - a[0]) * a[1];
        if (!free) {
            if (ItemTimeBottle.getTime(stack) < cost) return "Not enough time: need " + cost / 20 + "s";
            ItemTimeBottle.setTime(stack, ItemTimeBottle.getTime(stack) - cost);
        }
        map.put(pos.toImmutable(), new int[]{speed, a == null ? DURATION : a[1]});
        return "Speed x" + speed;
    }

    @SubscribeEvent
    public static void tick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote) return;
        Map<BlockPos, int[]> map = ACTIVE.get(e.world);
        if (map == null) return;
        World world = e.world;
        int randomSpeed = world.getGameRules().getInt("randomTickSpeed");
        Iterator<Map.Entry<BlockPos, int[]>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, int[]> en = it.next();
            BlockPos pos = en.getKey();
            int[] a = en.getValue();
            if (!world.isBlockLoaded(pos)) continue;
            for (int i = 1; i < a[0]; i++) {
                TileEntity te = world.getTileEntity(pos);
                if (te instanceof ITickable && !te.isInvalid()) ((ITickable) te).update();
                IBlockState state = world.getBlockState(pos);
                if (state.getBlock().getTickRandomly() && world.rand.nextInt(4096) < randomSpeed)
                    state.getBlock().randomTick(world, pos, state, world.rand);
            }
            if (a[1] % 5 == 0)
                ((WorldServer) world).spawnParticle(EnumParticleTypes.VILLAGER_HAPPY,
                        pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, a[0] / 2, 0.4, 0.4, 0.4, 0.0);
            if (--a[1] <= 0) it.remove();
        }
    }

    @SubscribeEvent
    public static void unload(WorldEvent.Unload e) {
        ACTIVE.remove(e.getWorld());
    }
}
