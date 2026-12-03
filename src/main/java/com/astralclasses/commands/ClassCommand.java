package com.astralclasses.commands;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.data.RpgAbility;
import com.astralclasses.logic.ClassAttributeManager;
import com.astralclasses.network.ModNetworking;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ClassCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rpgclass")
                .then(Commands.literal("reset")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
                            data.resetAll();
                            player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
                            ClassAttributeManager.applyAttributes(player);
                            player.setHealth(player.getMaxHealth());

                            player.sendSystemMessage(
                                    Component.translatable("msg.astralclasses.reset_done").withStyle(ChatFormatting.YELLOW)
                            );
                            ModNetworking.syncToPlayer(player, true);
                            return 1;
                        }))
                .then(Commands.literal("info")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
                            RpgAbility active = data.getSelectedAbility();
                            String activeName = active == null ? "-" : active.getDisplayName().getString();
                            player.sendSystemMessage(Component.literal(
                                    "Класс: " + data.getRpgClass().getDisplayName().getString()
                                            + " (Ур. " + data.getClassLevel() + ", Опыт " + data.getClassXp() + "/" + data.getXpForNextLevel() + ")"
                                            + " | Архетип: " + data.getArchetype().getDisplayName().getString()
                                            + " | Очки навыков: " + data.getSkillPoints()
                                            + " | Навык: " + activeName
                            ).withStyle(ChatFormatting.AQUA));
                            return 1;
                        }))
                .then(Commands.literal("addxp")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100000))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
                                    int gained = data.addClassXp(amount);
                                    player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
                                    ModNetworking.syncToPlayer(player, false);
                                    player.sendSystemMessage(Component.literal(
                                            "+" + amount + " опыта класса (Ур. " + data.getClassLevel() + ", очков: " + data.getSkillPoints() + ", +" + gained + " ур.)"
                                    ).withStyle(ChatFormatting.GREEN));
                                    return 1;
                                })))
                .then(Commands.literal("addlevel")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("levels", IntegerArgumentType.integer(1, 30))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    int levels = IntegerArgumentType.getInteger(ctx, "levels");
                                    PlayerClassData data = player.getData(ModAttachments.PLAYER_CLASS_DATA);
                                    for (int i = 0; i < levels && data.getClassLevel() < PlayerClassData.MAX_CLASS_LEVEL; i++) {
                                        int needed = data.getXpForNextLevel();
                                        if (needed > 0) {
                                            data.addClassXp(needed);
                                        }
                                    }
                                    player.setData(ModAttachments.PLAYER_CLASS_DATA, data);
                                    ModNetworking.syncToPlayer(player, false);
                                    player.sendSystemMessage(Component.literal(
                                            "Уровень класса: " + data.getClassLevel() + " | Очки навыков: " + data.getSkillPoints()
                                    ).withStyle(ChatFormatting.GOLD));
                                    return 1;
                                })))
        );
    }
}
