package com.ayush.blazewands;

import com.ayush.blazewands.command.BlazeWandsCommand;
import com.ayush.blazewands.command.RtpCommand;
import com.ayush.blazewands.command.SellwandCommand;
import com.ayush.blazewands.listener.WandListener;
import com.ayush.blazewands.rtp.RtpManager;
import com.ayush.blazewands.wand.SellwandManager;
import com.earth2me.essentials.Essentials;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public final class BLAZEWANDS extends JavaPlugin {

    private Economy economy;
    private Essentials essentials;
    private SellwandManager sellwandManager;
    private RtpManager rtpManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        setupEconomy();
        setupEssentials();

        this.sellwandManager = new SellwandManager(this);
        this.rtpManager = new RtpManager(this);

        registerCommand("blazewands", new BlazeWandsCommand(this, sellwandManager));
        registerCommand("rtp", new RtpCommand(rtpManager));
        registerCommand("sellwand", new SellwandCommand(this, sellwandManager));

        getServer().getPluginManager().registerEvents(
                new WandListener(this, sellwandManager, rtpManager), this);

        getLogger().info("BLAZEWANDS enabled on Paper 26.1.2.");
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(executor);
        }
    }

    private void setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            getLogger().warning("Vault not found; sellwand payouts will not deposit money.");
            return;
        }
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            economy = rsp.getProvider();
        }
    }

    private void setupEssentials() {
        Plugin essPlugin = getServer().getPluginManager().getPlugin("Essentials");
        if (essPlugin instanceof Essentials ess) {
            this.essentials = ess;
        } else {
            getLogger().warning("EssentialsX not found; using fallback item price.");
        }
    }

    public Economy getEconomy() {
        return economy;
    }

    public Essentials getEssentials() {
        return essentials;
    }
              }
      
