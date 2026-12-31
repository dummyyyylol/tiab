package com.betterbottle;

import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

public class ItemTimeBottle extends Item {
    public ItemTimeBottle() {
        setRegistryName(BetterBottle.ID, "time_bottle");
        setUnlocalizedName("betterbottle.time_bottle");
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.TOOLS);
    }

    static long getTime(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound().getLong("time") : 0;
    }

    static void setTime(ItemStack s, long t) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound().setLong("time", t);
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity holder, int slot, boolean held) {
        if (world.isRemote || !(holder instanceof EntityPlayer) || world.getTotalWorldTime() % 20 != 0) return;
        // only one bottle per player charges
        for (ItemStack s : ((EntityPlayer) holder).inventory.mainInventory) {
            if (s.getItem() == this) {
                if (s == stack) setTime(stack, getTime(stack) + 20);
                return;
            }
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing side, float x, float y, float z) {
        if (world.isRemote) return EnumActionResult.SUCCESS;
        ItemStack stack = player.getHeldItem(hand);
        String msg = Accelerator.use(world, pos, stack, player.capabilities.isCreativeMode);
        player.sendStatusMessage(new TextComponentString(msg), true);
        return EnumActionResult.SUCCESS;
    }

    @Override
    public void addInformation(ItemStack stack, World world, List<String> tip, ITooltipFlag flag) {
        long s = getTime(stack) / 20;
        tip.add(String.format("Stored: %dh %02dm %02ds", s / 3600, s / 60 % 60, s % 60));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack a, ItemStack b, boolean slotChanged) {
        return slotChanged || a.getItem() != b.getItem();
    }
}
