package com.zkshogun.nomoscity.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.zkshogun.nomoscity.province.Province;
import com.zkshogun.nomoscity.province.ProvinceClaims;
import com.zkshogun.nomoscity.province.ProvinceSavedData;
import com.zkshogun.nomoscity.province.ProvinceService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

public final class ProvinceCommands {
	private static final SuggestionProvider<CommandSourceStack> NAMES = (context, builder) -> {
		String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
		for (Province province : ProvinceSavedData.get(context.getSource().getServer()).all()) {
			if (province.name().isEmpty()) {
				continue;
			}
			String suggest = province.name().indexOf(' ') >= 0 ? '"' + province.name() + '"' : province.name();
			if (SharedSuggestionProvider.matchesSubStr(remaining, suggest.toLowerCase(Locale.ROOT))
				|| SharedSuggestionProvider.matchesSubStr(remaining, province.name().toLowerCase(Locale.ROOT))) {
				builder.suggest(suggest);
			}
		}
		return builder.buildFuture();
	};

	private ProvinceCommands() {
	}

	public static void register(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("province")
			.executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				ProvinceService.openList(player);
				return 1;
			})
			.then(Commands.literal("setlevel").requires(source -> source.hasPermission(2))
				.then(Commands.argument("level", IntegerArgumentType.integer(0, 5))
					.executes(context -> {
						ServerPlayer player = context.getSource().getPlayerOrException();
						Province province = ProvinceService.lookedAt(player);
						if (province == null) {
							context.getSource().sendFailure(Component.translatable("message.nomos-city.look_at_marker"));
							return 0;
						}
						ProvinceService.setLevel(player, province, IntegerArgumentType.getInteger(context, "level"));
						return 1;
					}))
				.then(Commands.argument("name", StringArgumentType.string()).suggests(NAMES)
					.then(Commands.argument("level", IntegerArgumentType.integer(0, 5))
						.executes(context -> {
							ServerPlayer player = context.getSource().getPlayerOrException();
							Province province = ProvinceService.byName(player.server, StringArgumentType.getString(context, "name"));
							if (province == null) {
								context.getSource().sendFailure(Component.translatable("message.nomos-city.not_found"));
								return 0;
							}
							ProvinceService.setLevel(player, province, IntegerArgumentType.getInteger(context, "level"));
							return 1;
						}))))
			.then(Commands.literal("setradius").requires(source -> source.hasPermission(2))
				.then(Commands.argument("radius", IntegerArgumentType.integer(8, 256))
					.executes(context -> {
						ServerPlayer player = context.getSource().getPlayerOrException();
						Province province = ProvinceService.lookedAt(player);
						if (province == null) {
							context.getSource().sendFailure(Component.translatable("message.nomos-city.look_at_marker"));
							return 0;
						}
						ProvinceService.setRadius(player, province, IntegerArgumentType.getInteger(context, "radius"));
						return 1;
					}))
				.then(Commands.argument("name", StringArgumentType.string()).suggests(NAMES)
					.then(Commands.argument("radius", IntegerArgumentType.integer(8, 256))
						.executes(context -> {
							ServerPlayer player = context.getSource().getPlayerOrException();
							Province province = ProvinceService.byName(player.server, StringArgumentType.getString(context, "name"));
							if (province == null) {
								context.getSource().sendFailure(Component.translatable("message.nomos-city.not_found"));
								return 0;
							}
							ProvinceService.setRadius(player, province, IntegerArgumentType.getInteger(context, "radius"));
							return 1;
						}))))
			.then(Commands.literal("unclaim").requires(source -> source.hasPermission(2))
				.executes(context -> {
					ServerPlayer player = context.getSource().getPlayerOrException();
					Province province = ProvinceService.lookedAt(player);
					if (province == null) {
						context.getSource().sendFailure(Component.translatable("message.nomos-city.look_at_marker"));
						return 0;
					}
					ProvinceService.unclaim(player, province);
					return 1;
				})
				.then(Commands.argument("name", StringArgumentType.string()).suggests(NAMES)
					.executes(context -> {
						ServerPlayer player = context.getSource().getPlayerOrException();
						Province province = ProvinceService.byName(player.server, StringArgumentType.getString(context, "name"));
						if (province == null) {
							context.getSource().sendFailure(Component.translatable("message.nomos-city.not_found"));
							return 0;
						}
						ProvinceService.unclaim(player, province);
						return 1;
					})))
			.then(Commands.literal("rename").requires(source -> source.hasPermission(2))
				.then(Commands.argument("name", StringArgumentType.string()).suggests(NAMES)
					.then(Commands.argument("newName", StringArgumentType.string())
						.executes(context -> {
							ServerPlayer player = context.getSource().getPlayerOrException();
							Province province = ProvinceService.byName(player.server, StringArgumentType.getString(context, "name"));
							if (province == null) {
								context.getSource().sendFailure(Component.translatable("message.nomos-city.not_found"));
								return 0;
							}
							ProvinceService.rename(player, province, StringArgumentType.getString(context, "newName"));
							return 1;
						}))))
			.then(Commands.literal("claim")
				.executes(context -> {
					ProvinceClaims.claim(context.getSource().getPlayerOrException(), "");
					return 1;
				})
				.then(Commands.argument("name", StringArgumentType.string()).suggests(NAMES)
					.executes(context -> {
						ProvinceClaims.claim(context.getSource().getPlayerOrException(), StringArgumentType.getString(context, "name"));
						return 1;
					})))
			.then(Commands.literal("unclaimchunk")
				.executes(context -> {
					ProvinceClaims.release(context.getSource().getPlayerOrException());
					return 1;
				})));
	}
}
