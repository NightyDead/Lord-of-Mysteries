package com.nightydead.lordofmysteries.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.nightydead.lordofmysteries.LordofMysteries;
import com.nightydead.lordofmysteries.data.ModAttachments;
import com.nightydead.lordofmysteries.data.ModDataComponents;
import com.nightydead.lordofmysteries.data.PlayerData;
import com.nightydead.lordofmysteries.data.PlayerData.CharacteristicRecord;
import com.nightydead.lordofmysteries.item.ModItems;
import com.nightydead.lordofmysteries.pathway.PathwayRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

@EventBusSubscriber(modid = LordofMysteries.MODID)
public class ModCommands {
    private static final int MAX_CHARACTERISTICS = ModDataComponents.MAX_AGGREGATED_FEATURES;
    private static final DynamicCommandExceptionType UNKNOWN_PATHWAY =
            new DynamicCommandExceptionType(id -> Component.literal("未知途径：" + id));
    private static final DynamicCommandExceptionType INVALID_CHARACTERISTIC =
            new DynamicCommandExceptionType(entry -> Component.literal("特性格式应为 <途径>:<序列 0–9>：" + entry));
    private static final DynamicCommandExceptionType TOO_MANY_CHARACTERISTICS =
            new DynamicCommandExceptionType(max -> Component.literal("最多可设置 " + max + " 份非凡特性"));

    private static final SuggestionProvider<CommandSourceStack> PATHWAY_SUGGESTIONS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(Stream.concat(
                    ModItems.POTION_MAP.keySet().stream(),
                    PathwayRegistry.getAllPathways().stream().map(pathway -> pathway.getRegistryName().getPath())
            ).distinct().sorted(), builder);

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lom")
                .then(Commands.literal("set")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("pathway").then(targets()
                                .then(pathway("pathway").then(sequence("sequence").executes(ModCommands::setPathway)))
                                .then(Commands.literal("mixed")
                                        .then(Commands.argument("characteristics", StringArgumentType.greedyString())
                                                .executes(ModCommands::setMixedPathway)))))
                        .then(Commands.literal("characteristic").then(targets()
                                .then(pathway("pathway").then(sequence("sequence")
                                        .then(Commands.argument("count", IntegerArgumentType.integer(0, MAX_CHARACTERISTICS))
                                                .executes(ModCommands::setCharacteristic))))))
                        .then(Commands.literal("mortal").then(targets().executes(ModCommands::clearPlayers)))
                        .then(statCommand("sanity", "理智", 100,
                                PlayerData::getMaxSanity, PlayerData::getSanity, PlayerData::setSanity))
                        .then(statCommand("spirituality", "灵性", Integer.MAX_VALUE,
                                PlayerData::getMaxSpiritual, PlayerData::getSpirituality, (data, value) -> {
                                    data.setMaxSpirituality(Math.max(data.getMaxSpiritual(), value));
                                    data.setSpirituality(value);
                                }))
                        .then(statCommand("digestion", "消化度", Integer.MAX_VALUE,
                                PlayerData::getEffectiveMaxDigestion, PlayerData::getDigestion, PlayerData::setDigestion)))
                .then(Commands.literal("replace")
                        .requires(src -> src.hasPermission(2))
                        .then(targets().then(pathway("from_pathway").then(sequence("from_sequence")
                                .then(pathway("to_pathway").then(sequence("to_sequence")
                                        .executes(ModCommands::replaceCharacteristic)))))))
                .then(Commands.literal("clear")
                        .requires(src -> src.hasPermission(2))
                        .then(targets().executes(ModCommands::clearPlayers)))
                .then(Commands.literal("info")
                        .executes(ctx -> showInfo(ctx, List.of(ctx.getSource().getPlayerOrException())))
                        .then(targets()
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> showInfo(ctx, EntityArgument.getPlayers(ctx, "targets"))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> targets() {
        return Commands.argument("targets", EntityArgument.players());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> pathway(String name) {
        return Commands.argument(name, StringArgumentType.word()).suggests(PATHWAY_SUGGESTIONS);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Integer> sequence(String name) {
        return Commands.argument(name, IntegerArgumentType.integer(0, 9));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> statCommand(
            String command, String label, int numericLimit, ToIntFunction<PlayerData> maximum,
            ToIntFunction<PlayerData> value, ObjIntConsumer<PlayerData> setter) {
        return Commands.literal(command).then(targets()
                .then(Commands.literal("max")
                        .executes(ctx -> updatePlayers(ctx, (player, data) -> {
                            setter.accept(data, maximum.applyAsInt(data));
                            return statResult(player, data, label, value, maximum);
                        })))
                .then(Commands.argument("value", IntegerArgumentType.integer(0, numericLimit))
                        .executes(ctx -> {
                            int requested = IntegerArgumentType.getInteger(ctx, "value");
                            return updatePlayers(ctx, (player, data) -> {
                                setter.accept(data, requested);
                                return statResult(player, data, label, value, maximum);
                            });
                        })));
    }

    private static Component statResult(ServerPlayer player, PlayerData data, String label,
                                        ToIntFunction<PlayerData> value, ToIntFunction<PlayerData> maximum) {
        return Component.literal("§a已将 " + player.getName().getString() + " 的" + label + "设为 "
                + value.applyAsInt(data) + " / " + maximum.applyAsInt(data));
    }

    private static int setPathway(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CharacteristicRecord active = readCharacteristic(ctx, "pathway", "sequence");
        List<String> records = new ArrayList<>();
        for (int seq = 9; seq >= active.sequence(); seq--) {
            records.add(active.pathway() + ":" + seq);
        }
        return assignPathway(ctx, active, records);
    }

    private static int setMixedPathway(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String[] entries = StringArgumentType.getString(ctx, "characteristics").strip().split("\\s+");
        if (entries.length > MAX_CHARACTERISTICS) {
            throw TOO_MANY_CHARACTERISTICS.create(MAX_CHARACTERISTICS);
        }

        List<String> records = new ArrayList<>(entries.length);
        CharacteristicRecord active = null;
        for (String entry : entries) {
            active = parseCharacteristic(entry.toLowerCase(Locale.ROOT));
            if (active == null) {
                throw INVALID_CHARACTERISTIC.create(entry);
            }
            validatePathway(active.pathway());
            records.add(recordId(active));
        }
        return assignPathway(ctx, active, records);
    }

    private static int assignPathway(CommandContext<CommandSourceStack> ctx, CharacteristicRecord active,
                                     List<String> records) throws CommandSyntaxException {
        return updatePlayers(ctx, (player, data) -> {
            assignIdentity(player, data, active, records);
            return Component.literal("§a已将 " + player.getName().getString() + " 设为 ")
                    .append(identityName(active))
                    .append("（非凡特性 " + records.size() + " 份）");
        });
    }

    private static int setCharacteristic(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CharacteristicRecord characteristic = readCharacteristic(ctx, "pathway", "sequence");
        String id = recordId(characteristic);
        int count = IntegerArgumentType.getInteger(ctx, "count");
        return updatePlayers(ctx, (player, data) -> {
            var oldRecords = data.getAbsorbedCharacteristics();
            int oldCount = Collections.frequency(oldRecords, id);
            int newTotal = oldRecords.size() - oldCount + count;
            if (count > oldCount && newTotal > MAX_CHARACTERISTICS) {
                ctx.getSource().sendFailure(Component.literal(player.getName().getString()
                        + " 最多可设置 " + MAX_CHARACTERISTICS + " 份非凡特性"));
                return null;
            }

            if (count != oldCount) {
                List<String> records = new ArrayList<>(newTotal);
                int kept = 0;
                for (String record : oldRecords) {
                    if (!record.equals(id) || kept++ < count) {
                        records.add(record);
                    }
                }
                records.addAll(Collections.nCopies(Math.max(0, count - oldCount), id));

                CharacteristicRecord active = currentIdentity(data);
                if (active == null && count > 0) {
                    active = characteristic;
                } else if (count == 0 && characteristic.equals(active)) {
                    active = lastIdentity(records);
                }
                updateCharacteristics(player, data, active, records);
            }

            return Component.literal("§a已将 " + player.getName().getString() + " 体内的 "
                    + id + " 特性设为 " + count + " 份，当前身份为 ").append(identityName(currentIdentity(data)));
        });
    }

    private static int replaceCharacteristic(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CharacteristicRecord from = readCharacteristic(ctx, "from_pathway", "from_sequence");
        CharacteristicRecord to = readCharacteristic(ctx, "to_pathway", "to_sequence");
        String source = recordId(from);
        String destination = recordId(to);
        return updatePlayers(ctx, (player, data) -> {
            List<String> records = new ArrayList<>(data.getAbsorbedCharacteristics());
            int count = Collections.frequency(records, source);
            if (count == 0) {
                ctx.getSource().sendFailure(Component.literal(player.getName().getString() + " 没有 " + source + " 特性"));
                return null;
            }

            Collections.replaceAll(records, source, destination);
            CharacteristicRecord active = currentIdentity(data);
            updateCharacteristics(player, data, from.equals(active) ? to : active, records);
            return Component.literal("§a已将 " + player.getName().getString() + " 体内 "
                    + count + " 份 " + source + " 特性替换为 " + destination
                    + "，当前身份为 ").append(identityName(currentIdentity(data)));
        });
    }

    private static int clearPlayers(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return updatePlayers(ctx, (player, data) -> {
            assignIdentity(player, data, null, List.of());
            return Component.literal("§e已将 " + player.getName().getString() + " 重置为凡人");
        });
    }

    private static int updatePlayers(CommandContext<CommandSourceStack> ctx,
                                     BiFunction<ServerPlayer, PlayerData, Component> change) throws CommandSyntaxException {
        int updated = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(ctx, "targets")) {
            PlayerData data = player.getData(ModAttachments.PLAYER_DATA.get());
            Component result = change.apply(player, data);
            if (result != null) {
                ModMysticalMechanics.syncAllData(player, data);
                ctx.getSource().sendSuccess(() -> result, true);
                updated++;
            }
        }
        return updated;
    }

    private static void updateCharacteristics(ServerPlayer player, PlayerData data, CharacteristicRecord active,
                                              List<String> records) {
        if (!Objects.equals(active, currentIdentity(data))) {
            assignIdentity(player, data, active, records);
            return;
        }

        int previousStacks = countStacks(data.getAbsorbedCharacteristics(), active);
        int stacks = countStacks(records, active);
        data.setAbsorbedCharacteristics(records);
        if (stacks != previousStacks) {
            ModMysticalMechanics.setCharacteristicStacks(data, stacks);
        }
    }

    private static void assignIdentity(ServerPlayer player, PlayerData data, CharacteristicRecord active,
                                       List<String> records) {
        CharacteristicRecord old = currentIdentity(data);
        if (old != null) {
            ModMysticalMechanics.invokeOnRemoved(player, old.pathway(), old.sequence());
        }
        data.reset();
        data.setAbsorbedCharacteristics(records);
        if (active == null) return;

        data.setCurrentPathway(active.pathway());
        data.setCurrentSequence(active.sequence());
        data.setMaxSpirituality(getFallbackSpirituality(active.sequence()));
        ModMysticalMechanics.invokeOnAbsorbed(player, active.pathway(), active.sequence());
        ModMysticalMechanics.setCharacteristicStacks(data, countStacks(records, active));
        data.setSpirituality(data.getMaxSpiritual());
        data.setSanity(data.getMaxSanity());
        ModMysticalMechanics.autoLearnRecipe(player, active.pathway(), active.sequence());
    }

    private static int countStacks(List<String> records, CharacteristicRecord active) {
        if (active == null) return 0;

        var seen = new HashSet<String>();
        int stacks = 0;
        for (String entry : records) {
            CharacteristicRecord record = parseCharacteristic(entry);
            if (record != null && record.pathway().equals(active.pathway())
                    && record.sequence() >= active.sequence() && !seen.add(entry)) {
                stacks++;
            }
        }
        return stacks;
    }

    private static CharacteristicRecord currentIdentity(PlayerData data) {
        String pathway = data.getCurrentPathway();
        int sequence = data.getCurrentSequence();
        return "none".equals(pathway) || sequence >= 10 ? null : new CharacteristicRecord(pathway, sequence);
    }

    private static CharacteristicRecord lastIdentity(List<String> records) {
        for (String entry : records.reversed()) {
            CharacteristicRecord record = parseCharacteristic(entry);
            if (record != null && isKnownPathway(record.pathway())) {
                return record;
            }
        }
        return null;
    }

    private static CharacteristicRecord readCharacteristic(CommandContext<CommandSourceStack> ctx,
                                                            String pathwayArg, String seqArg) throws CommandSyntaxException {
        String pathway = StringArgumentType.getString(ctx, pathwayArg).toLowerCase(Locale.ROOT);
        validatePathway(pathway);
        return new CharacteristicRecord(pathway, IntegerArgumentType.getInteger(ctx, seqArg));
    }

    private static CharacteristicRecord parseCharacteristic(String entry) {
        int separator = entry.indexOf(':');
        if (separator <= 0 || separator != entry.length() - 2) return null;

        char sequence = entry.charAt(separator + 1);
        if (sequence < '0' || sequence > '9') return null;
        return new CharacteristicRecord(entry.substring(0, separator), sequence - '0');
    }

    private static void validatePathway(String pathway) throws CommandSyntaxException {
        if (!isKnownPathway(pathway)) {
            throw UNKNOWN_PATHWAY.create(pathway);
        }
    }

    private static boolean isKnownPathway(String pathway) {
        ResourceLocation id = ResourceLocation.tryBuild(LordofMysteries.MODID, pathway);
        return id != null && (ModItems.POTION_MAP.containsKey(pathway) || PathwayRegistry.get(id) != null);
    }

    private static String recordId(CharacteristicRecord characteristic) {
        return characteristic.pathway() + ":" + characteristic.sequence();
    }

    private static Component identityName(CharacteristicRecord active) {
        if (active == null) return Component.literal("凡人");

        String path = LordofMysteries.MODID + "." + active.pathway();
        return Component.translatable("pathway." + path).append("途径 · 序列 " + active.sequence() + " ")
                .append(Component.translatable("sequence." + path + "." + active.sequence()));
    }

    private static int showInfo(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            PlayerData data = player.getData(ModAttachments.PLAYER_DATA.get());
            var records = data.getAbsorbedCharacteristics();
            var result = Component.literal("\n§6===== " + player.getName().getString() + " 非凡状态 =====")
                    .append("\n§e身份: ").append(identityName(currentIdentity(data)))
                    .append("\n§c理智: " + data.getSanity() + " / " + data.getMaxSanity())
                    .append("\n§b灵性: " + data.getSpirituality() + " / " + data.getMaxSpiritual())
                    .append("\n§a消化度: " + data.getDigestion() + " / " + data.getEffectiveMaxDigestion()
                            + " (" + String.format("%.1f%%", data.getDigestionRatio() * 100) + ")")
                    .append("\n§d已吸收非凡特性: " + records.size() + " 份");
            if (!records.isEmpty()) {
                result.append("\n§7  " + String.join(", ", records));
            }
            result.append("\n§8堆叠: " + data.getSameSeqStackCount() + " 次")
                    .append("\n§8失控倒计时: " + (data.getSdcTicks() == -1 ? "正常" : data.getSdcTicks() + " ticks"));
            ctx.getSource().sendSuccess(() -> result, false);
        }
        return players.size();
    }

    private static int getFallbackSpirituality(int sequence) {
        return switch (sequence) {
            case 9 -> 100;
            case 8 -> 200;
            case 7 -> 350;
            case 6 -> 500;
            case 5 -> 750;
            case 4 -> 1000;
            case 3 -> 2000;
            case 2 -> 4000;
            case 1 -> 8000;
            case 0 -> 15000;
            default -> 100;
        };
    }
}
