package com.astralclasses.commands;

import com.astralclasses.data.ModAttachments;
import com.astralclasses.data.PlayerClassData;
import com.astralclasses.logic.ClassAttributeManager;
import com.astralclasses.network.ModNetworking;
import com.mojang.brigadier.CommandDispatcher;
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
                            player.sendSystemMessage(Component.literal(
                                    "Класс: " + data.getRpgClass().getDisplayName().getString()
                                            + " | Архетип: " + data.getArchetype().getDisplayName().getString()
                                            + " | Мана: " + (int) data.getMana() + "/" + (int) data.getMaxMana()
                            ).withStyle(ChatFormatting.AQUA));
                            return 1;
                        }))
        );
    }
}
