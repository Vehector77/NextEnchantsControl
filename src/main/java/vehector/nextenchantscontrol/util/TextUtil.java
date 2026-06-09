package vehector.nextenchantscontrol.util;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.command.CommandSender;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tiny helper to translate &-codes and Paper/Spigot HEX (&#RRGGBB) colours.
 */
public final class TextUtil {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private TextUtil() {}

    public static String colorize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        Matcher matcher = HEX_PATTERN.matcher(input);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            try {
                ChatColor colour = ChatColor.of("#" + matcher.group(1));
                matcher.appendReplacement(buffer, colour.toString());
            } catch (Throwable ignored) {
                matcher.appendReplacement(buffer, "");
            }
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    public static void send(CommandSender to, String message) {
        if (to == null || message == null || message.isEmpty()) {
            return;
        }
        to.sendMessage(colorize(message));
    }
}
