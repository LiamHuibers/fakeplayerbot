package com.example.fakeplayer;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FakePlayerMod implements ModInitializer {
    private static final List<UUID> BOTS = new ArrayList<>();
    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) -> {
            dispatcher.register(Commands.literal("fakeplayer").requires(s -> s.hasPermission(2))
                .then(Commands.literal("spawn")
                    .then(Commands.argument("kit", StringArgumentType.word())
                        .then(Commands.argument("difficulty", StringArgumentType.word())
                            .executes(ctx -> {
                                String kit = StringArgumentType.getString(ctx, "kit").toLowerCase();
                                String diff = StringArgumentType.getString(ctx, "difficulty").toLowerCase();
                                if (!List.of("sword", "axe", "netherite").contains(kit) || !List.of("easy", "medium", "hard", "impossible").contains(diff)) {
                                    ctx.getSource().sendFailure(Component.literal("Kits: sword, axe, netherite. Difficulties: easy, medium, hard, impossible."));
                                    return 0;
                                }
                                var level = ctx.getSource().getLevel();
                                Zombie bot = EntityType.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                                if (bot == null) return 0;
                                var pos = ctx.getSource().getPosition();
                                bot.snapTo(pos.x() + 2, pos.y(), pos.z() + 2, 0, 0);
                                bot.setCustomName(Component.literal("Training Bot [" + diff + "]"));
                                bot.setCustomNameVisible(true);
                                bot.setPersistenceRequired();
                                bot.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(kit.equals("axe") ? Items.DIAMOND_AXE : kit.equals("netherite") ? Items.NETHERITE_SWORD : Items.IRON_SWORD));
                                bot.setItemSlot(EquipmentSlot.HEAD, new ItemStack(kit.equals("netherite") ? Items.NETHERITE_HELMET : Items.IRON_HELMET));
                                bot.setItemSlot(EquipmentSlot.CHEST, new ItemStack(kit.equals("netherite") ? Items.NETHERITE_CHESTPLATE : Items.IRON_CHESTPLATE));
                                bot.setItemSlot(EquipmentSlot.LEGS, new ItemStack(kit.equals("netherite") ? Items.NETHERITE_LEGGINGS : Items.IRON_LEGGINGS));
                                bot.setItemSlot(EquipmentSlot.FEET, new ItemStack(kit.equals("netherite") ? Items.NETHERITE_BOOTS : Items.IRON_BOOTS));
                                int amplifier = switch (diff) { case "medium" -> 0; case "hard" -> 1; case "impossible" -> 2; default -> -1; };
                                if (amplifier >= 0) bot.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 999999, amplifier));
                                if (diff.equals("impossible")) bot.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 999999, 1));
                                level.addFreshEntity(bot);
                                BOTS.add(bot.getUUID());
                                ctx.getSource().sendSuccess(() -> Component.literal("Spawned training bot"), false);
                                return 1;
                            })))))
                .then(Commands.literal("clear").executes(ctx -> {
                    var level = ctx.getSource().getLevel();
                    for (UUID id : BOTS) { var entity = level.getEntity(id); if (entity != null) entity.discard(); }
                    BOTS.clear();
                    ctx.getSource().sendSuccess(() -> Component.literal("Cleared tracked training bots"), false);
                    return 1;
                })));
        });
    }
}
