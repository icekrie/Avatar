package com.avatarbending.command;

import com.avatarbending.BenderData;
import com.avatarbending.BenderManager;
import com.avatarbending.Element;
import com.avatarbending.TempleManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

public final class BendingCommand {
    private BendingCommand() {}

    /** If this line fails to compile on your version, use: src -> src.hasPermission(2) */
    private static Predicate<CommandSourceStack> admin() {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS);
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("bending");

            LiteralArgumentBuilder<CommandSourceStack> choose = Commands.literal("choose");
            for (Element e : Element.values()) {
                choose.then(Commands.literal(e.id).executes(c -> choose(c.getSource(), e)));
            }
            root.then(choose);

            root.then(Commands.literal("info").executes(c -> info(c.getSource())));

            root.then(Commands.literal("level").requires(admin())
                    .then(Commands.argument("level", IntegerArgumentType.integer(1, BenderData.MAX_LEVEL))
                            .executes(c -> level(c.getSource(), IntegerArgumentType.getInteger(c, "level")))));

            root.then(Commands.literal("avatar").requires(admin()).executes(c -> avatar(c.getSource())));
            root.then(Commands.literal("reset").requires(admin()).executes(c -> reset(c.getSource())));
            root.then(Commands.literal("refill").requires(admin()).executes(c -> refill(c.getSource())));

            LiteralArgumentBuilder<CommandSourceStack> locate = Commands.literal("locate").requires(admin());
            LiteralArgumentBuilder<CommandSourceStack> build = Commands.literal("buildtemple").requires(admin());
            for (Element e : Element.values()) {
                locate.then(Commands.literal(e.id).executes(c -> locate(c.getSource(), e)));
                build.then(Commands.literal(e.id).executes(c -> buildTemple(c.getSource(), e)));
            }
            root.then(locate);
            root.then(build);

            dispatcher.register(root);
        });
    }

    private static int choose(CommandSourceStack src, Element e) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BenderData d = BenderManager.get(p);
        if (d.hasElement()) {
            src.sendFailure(Component.translatable("cmd.avatarbending.already"));
            return 0;
        }
        d.element = e.ordinal();
        d.mode = 0;
        d.chi = d.maxChi();
        BenderManager.sync(p, d);
        src.sendSuccess(() -> Component.translatable("cmd.avatarbending.chosen",
                Component.translatable("element.avatarbending." + e.id)), false);
        return 1;
    }

    private static int info(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BenderData d = BenderManager.get(p);
        if (!d.hasElement()) {
            src.sendFailure(Component.translatable("msg.avatarbending.no_element"));
            return 0;
        }
        src.sendSuccess(() -> Component.translatable("cmd.avatarbending.info",
                Component.translatable("element.avatarbending." + Element.byIndex(d.element).id),
                d.level(), d.xpNow(), BenderData.xpNeeded(d.level()), d.avatar ? "★" : ""), false);
        return 1;
    }

    private static int level(CommandSourceStack src, int lvl) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BenderData d = BenderManager.get(p);
        if (!d.hasElement()) return 0;
        if (d.avatar) java.util.Arrays.fill(d.levels, lvl); else d.levels[d.element] = lvl;
        java.util.Arrays.fill(d.xp, 0);
        d.chi = d.maxChi();
        BenderManager.sync(p, d);
        src.sendSuccess(() -> Component.translatable("cmd.avatarbending.level", lvl), false);
        return 1;
    }

    private static int avatar(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BenderData d = BenderManager.get(p);
        d.avatar = !d.avatar;
        if (d.element < 0) d.element = 0;
        d.chi = d.maxChi();
        BenderManager.sync(p, d);
        boolean on = d.avatar;
        src.sendSuccess(() -> Component.translatable(on ? "cmd.avatarbending.avatar_on" : "cmd.avatarbending.avatar_off"), false);
        return 1;
    }

    private static int reset(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BenderData d = BenderManager.get(p);
        d.element = -1;
        d.mode = 0;
        d.avatar = false;
        java.util.Arrays.fill(d.levels, 1);
        java.util.Arrays.fill(d.xp, 0);
        java.util.Arrays.fill(d.cooldown, 0);
        BenderManager.sync(p, d);
        src.sendSuccess(() -> Component.translatable("cmd.avatarbending.reset"), false);
        return 1;
    }

    private static int refill(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        BenderData d = BenderManager.get(p);
        d.chi = d.maxChi();
        java.util.Arrays.fill(d.cooldown, 0);
        BenderManager.sync(p, d);
        return 1;
    }

    private static int locate(CommandSourceStack src, Element e) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        TempleManager.Temple t = TempleManager.nearest(e, p.getX(), p.getZ());
        if (t == null) {
            src.sendFailure(Component.translatable("cmd.avatarbending.locate_none"));
            return 0;
        }
        src.sendSuccess(() -> Component.translatable("cmd.avatarbending.locate",
                Component.translatable("element.avatarbending." + e.id), t.x, t.y, t.z), false);
        return 1;
    }

    private static int buildTemple(CommandSourceStack src, Element e) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        TempleManager.build((net.minecraft.server.level.ServerLevel) p.level(), p.getBlockX(), p.getBlockY() - 1, p.getBlockZ() + 8, e);
        return 1;
    }
}
