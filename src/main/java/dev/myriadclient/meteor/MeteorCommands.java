package dev.myriadclient.meteor;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.myriadclient.api.Myriad;
import dev.myriadclient.api.command.Command;
import meteordevelopment.meteorclient.commands.Commands;
import meteordevelopment.meteorclient.systems.config.Config;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Meteor's chat commands beside Myriad's. Both clients take "." by default, so a typed command goes to the client that
 * has it ({@link #route}); when both have one ("toggle", "help"), Myriad's runs and {@code .meteor <command>} reaches
 * Meteor's. Only loaded when Meteor is installed.
 */
final class MeteorCommands {
	private MeteorCommands() {
	}

	/**
	 * Runs typed chat as a Myriad command when it is one and both clients would take it, and says so. Otherwise false:
	 * a message only Meteor takes (or plain chat) goes on as usual.
	 */
	static boolean route(String typed) {
		Config meteor = Config.get();
		if (meteor == null) return false;
		String myriadPrefix = Myriad.config().commandPrefix(), meteorPrefix = meteor.prefix.get();
		if (myriadPrefix.isEmpty() || !typed.startsWith(myriadPrefix) || !typed.startsWith(meteorPrefix)) return false;
		String rest = typed.substring(myriadPrefix.length()).strip();
		String name = (rest.contains(" ") ? rest.substring(0, rest.indexOf(' ')) : rest).toLowerCase(Locale.ROOT);
		if (isMeteors(name) && !isMyriads(name)) return false; // Meteor's own hook runs it
		Myriad.runCommand(typed);
		return true;
	}

	static boolean isMyriads(String name) {
		for (Command c : Myriad.commands().values()) {
			if (c.name().equalsIgnoreCase(name)) return true;
			for (String alias : c.aliases()) if (alias.equalsIgnoreCase(name)) return true;
		}
		return false;
	}

	static boolean isMeteors(String name) {
		for (meteordevelopment.meteorclient.commands.Command c : Commands.COMMANDS) {
			if (c.getName().equalsIgnoreCase(name)) return true;
			for (String alias : c.getAliases()) if (alias.equalsIgnoreCase(name)) return true;
		}
		return false;
	}

	/** {@code .meteor <command>}: one of Meteor's commands, for those Myriad has one of the same name. */
	static final class Meteor extends Command {
		private static final SimpleCommandExceptionType NOT_IN_WORLD = new SimpleCommandExceptionType(Component.literal("Meteor's commands need a world"));

		Meteor() {
			super("meteor", "Runs one of Meteor's commands: .meteor toggle kill-aura (for those Myriad has one of the same name).");
		}

		@Override
		public void build(LiteralArgumentBuilder<SharedSuggestionProvider> b) {
			b.executes(c -> {
				info("Meteor's commands: " + String.join(", ", Commands.COMMANDS.stream().map(meteordevelopment.meteorclient.commands.Command::getName).toList()));
				return SINGLE_SUCCESS;
			});
			b.then(argument("command", StringArgumentType.greedyString()).executes(c -> {
				if (mc.getConnection() == null) throw NOT_IN_WORLD.create();
				try {
					Commands.dispatch(StringArgumentType.getString(c, "command"));
				} catch (CommandSyntaxException e) {
					meteordevelopment.meteorclient.utils.player.ChatUtils.error(e.getMessage());
				}
				return SINGLE_SUCCESS;
			}));
		}
	}
}
