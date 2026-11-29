package com.ayush.blazewands.command;

import com.ayush.blazewands.BLAZEWANDS;
import com.ayush.blazewands.wand.SellwandManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class BlazeWandsCommand implements CommandExecutor {

    private final BLAZEWANDS plugin;
    private final SellwandManager wandManager;

    public BlazeWandsCommand(BLAZEWANDS plugin, SellwandManager wandManager) {
        this.plugin = plugin;
        this.wandManager = wandManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            String reloadPerm = plugin.getConfig().getString("permissions.reload", "blazewands.reload");
            if (!sender.isOp() || !sender.hasPermission(reloadPerm)) {
                sender.sendMessage(SellwandManager.color("&cOnly OPs can reload BLAZEWANDS."));
                return true;
            }
            plugin.reloadConfig();
            wandManager.reload();
            sender.sendMessage(SellwandManager.color("&aBLAZEWANDS configuration reloaded."));
            return true;
        }

        sender.sendMessage(SellwandManager.color("&6BLAZEWANDS &7- &e/blazewands reload &7(OP only)"));
        return true;
    }
                                   }
