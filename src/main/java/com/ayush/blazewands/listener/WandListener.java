package com.ayush.blazewands.listener;

import com.ayush.blazewands.BLAZEWANDS;
import com.ayush.blazewands.rtp.RtpManager;
import com.ayush.blazewands.wand.SellwandManager;
import com.earth2me.essentials.Essentials;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;

public class WandListener implements Listener {

    private final BLAZEWANDS plugin;
    private final SellwandManager wandManager;
    private final RtpManager rtpManager;

    public WandListener(BLAZEWANDS plugin, SellwandManager wandManager, RtpManager rtpManager) {
        this.plugin = plugin;
        this.wandManager = wandManager;
        this.rtpManager = rtpManager;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;
        rtpManager.handleMove(event.getPlayer(), event.getTo());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        rtpManager.cancelWarmup(event.getPlayer().getUniqueId(), false);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack itemInHand = event.getItem();
        if (!wandManager.isSellwand(itemInHand)) return;

        Block clicked = event.getClickedBlock();
        if (clicked == null || !isSupportedContainer(clicked.getType())) return;

        event.setCancelled(true);

        if (!plugin.getConfig().getBoolean("sellwands.enabled", true)) {
            player.sendMessage(SellwandManager.color("&cSellwands are currently disabled."));
            return;
        }

        SellwandManager.WandType wandType = wandManager.getWandType(itemInHand);
        if (wandType == null) return;

        String usePerm = getUsePermission(wandType);
        if (!player.hasPermission(usePerm) && !player.isOp()) {
            player.sendMessage(SellwandManager.color("&cYou do not have permission to use " + wandType.getId() + "&c."));
            return;
        }

        if (plugin.getEconomy() == null) {
            player.sendMessage(SellwandManager.color("&cVault economy is not available."));
            return;
        }

        if (!(clicked.getState() instanceof Container container)) return;
        Inventory inv = container.getInventory();

        double baseTotal = calculateEssentialsSellValue(inv);
        if (baseTotal <= 0.0) {
            player.sendMessage(SellwandManager.color("&cNo sellable items found in this container."));
            return;
        }

        clearSellableItems(inv);

        double finalPayout = baseTotal * wandType.getMultiplier();
        plugin.getEconomy().depositPlayer(player, finalPayout);

        int usesLeft = wandManager.getUsesLeft(itemInHand) - 1;
        ItemStack updated = wandManager.updateUses(itemInHand, usesLeft);
        player.getInventory().setItemInMainHand(updated);

        player.sendMessage(SellwandManager.color(
                "&aSold container items for &e$" + String.format("%.2f", finalPayout)
                        + " &7(" + wandType.getMultiplier() + "x) &7| Remaining uses: &e" + Math.max(0, usesLeft)));
    }

    private String getUsePermission(SellwandManager.WandType type) {
        if ("v2".equalsIgnoreCase(type.getKey())) {
            return plugin.getConfig().getString("permissions.sellwand-use-v2", "blazewands.sellwand.use.v2");
        }
        return plugin.getConfig().getString("permissions.sellwand-use-normal", "blazewands.sellwand.use.normal");
    }

    private boolean isSupportedContainer(Material mat) {
        if (mat == Material.CHEST || mat == Material.TRAPPED_CHEST) return true;
        return mat.name().endsWith("SHULKER_BOX");
    }

    private double calculateEssentialsSellValue(Inventory inv) {
        Essentials ess = plugin.getEssentials();
        double fallbackPrice = Math.max(0.0, plugin.getConfig().getDouble("sellwands.fallback-default-item-price", 1.0));
        double total = 0.0;

        for (ItemStack stack : inv.getContents()) {
            if (stack == null || stack.getType().isAir() || stack.getAmount() <= 0) continue;
            double unitPrice = 0.0;
            if (ess != null && ess.getWorth() != null) {
                BigDecimal worth = ess.getWorth().getPrice(ess, stack);
                if (worth != null) {
                    unitPrice = worth.doubleValue();
                }
            }
            if (unitPrice <= 0.0) {
                unitPrice = fallbackPrice;
            }
            total += unitPrice * stack.getAmount();
        }
        return total;
    }

    private void clearSellableItems(Inventory inv) {
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack != null && !stack.getType().isAir() && stack.getAmount() > 0) {
                inv.setItem(i, null);
            }
        }
    }
            }
      
