package com.tonyk.forcefield.commands;

import com.tonyk.forcefield.gui.ToolsMenu;
import com.tonyk.forcefield.util.LimitBypass;
import com.tonyk.forcefield.util.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

/**
 * /eff_tools (aliases: /eff, /efftools) - opens the Energy Force Field
 * Tools GUI. "/eff bypass" (ops only) toggles ignoring the Force Field
 * Generator limit for yourself - see LimitBypass.
 */
public final class ToolsCommand implements CommandExecutor, TabCompleter {

    private final JavaPlugin plugin;
    private final Messages messages;

    public ToolsCommand(JavaPlugin plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("This can only be used in-game.", NamedTextColor.RED));
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("bypass")) {
            if (!player.isOp()) {
                messages.send(player, "no-permission");
                return true;
            }
            boolean on = LimitBypass.toggle(plugin, player);
            int max = Math.max(0, plugin.getConfig().getInt("beacon-field-max-per-player", 2));
            player.sendMessage(on
                    ? Component.text("EFF bypass ON - you can place Force Field Generators past the limit of " + max
                            + " and use every bubble size underwater. Run /eff bypass again to turn it off.", NamedTextColor.GREEN)
                    : Component.text("EFF bypass OFF - the Force Field Generator limit of " + max
                            + " and the underwater size cap apply to you again (what's already placed stays).", NamedTextColor.YELLOW));
            return true;
        }
        if (!player.hasPermission("forcefield.use")) {
            messages.send(player, "no-permission");
            return true;
        }
        player.openInventory(ToolsMenu.create(plugin, player));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.isOp() && "bypass".startsWith(args[0].toLowerCase())) {
            return List.of("bypass");
        }
        return List.of();
    }
}
