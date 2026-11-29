package com.ayush.blazewands.command;

import com.ayush.blazewands.BLAZEWANDS;
import com.ayush.blazewands.wand.SellwandManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.stream.Collectors;

public class SellwandCommand implements CommandExecutor {

    private final BLAZEWANDS plugin;
    private final SellwandManager wandManager;

    public SellwandCommand(BLAZEWANDS plugin, SellwandManager wandManager) {
        this.plugin = plugin;
        this.wandManager = wandManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String givePerm = plugin.getConfig().getString("permissions.sellwand-give", "blazewands.sellwand.give");
        if (!sender.hasPermission(givePerm) && !sender.isOp()) {
            sender.sendMessage(SellwandManager.color("&cYou do not have permission to use /sellwand."));
            return true;
        }

        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            String available = wandManager.getAllWands().stream()
                    .map(SellwandManager.WandType::getId)
                    .collect(Collectors.joining(", "));
            sender.sendMessage(SellwandManager.color("&cUsage: /sellwand give <playername> <sellwandname>"));
            sender.sendMessage(SellwandManager.color("&7Available wands: &e" + available));
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null || !target.isOnline()) {
            sender.sendMessage(SellwandManager.color("&cPlayer '&e" + args[1] + "&c' is not online."));
            return true;
        }

        String wandName = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        SellwandManager.WandType type = wandManager.findByName(wandName);
        if (type == null) {
            sender.sendMessage(SellwandManager.color("&cUnknown sellwand '&e" + wandName + "&c'. Use 'sellwand' or 'sellwand 2.0'."));
            return true;
        }

        ItemStack wandItem = wandManager.createSellwand(type, type.getMaxUses());
        target.getInventory().addItem(wandItem);

        sender.sendMessage(SellwandManager.color("&aGiven &e" + type.getId() + " &ato &e" + target.getName() + "&a."));
        target.sendMessage(SellwandManager.color("&aYou received a " + type.getDisplayName() + "&a!"));
        return true;
    }
}
