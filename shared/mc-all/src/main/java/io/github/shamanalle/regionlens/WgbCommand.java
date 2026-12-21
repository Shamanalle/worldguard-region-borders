package io.github.shamanalle.regionlens;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;

import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;

/** Loader-agnostic /wgb client command tree shared by Fabric, Forge and NeoForge across all MC versions. */
public final class WgbCommand {
    private WgbCommand() {
    }

    public static <S> LiteralArgumentBuilder<S> build(RegionController controller) {
        return LiteralArgumentBuilder.<S>literal("wgb")
                .executes(c -> controller.request(""))
                .then(LiteralArgumentBuilder.<S>literal("show")
                        .then(RequiredArgumentBuilder.<S, String>argument("id", StringArgumentType.greedyString())
                                .executes(c -> controller.request(StringArgumentType.getString(c, "id")))))
                .then(LiteralArgumentBuilder.<S>literal("settings").executes(c -> {
                    controller.openSettingsLater();
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("all").executes(c -> controller.toggleAll()))
                .then(LiteralArgumentBuilder.<S>literal("refresh").executes(c -> controller.refresh()))
                .then(LiteralArgumentBuilder.<S>literal("toggle").executes(c -> controller.toggle()))
                .then(LiteralArgumentBuilder.<S>literal("grid").executes(c -> controller.toggleGrid()))
                .then(LiteralArgumentBuilder.<S>literal("clear").executes(c -> controller.clear()))
                .then(LiteralArgumentBuilder.<S>literal("list").executes(c -> controller.list()))
                .then(LiteralArgumentBuilder.<S>literal("remove")
                        .then(RequiredArgumentBuilder.<S, String>argument("id", StringArgumentType.greedyString())
                                .suggests((c, builder) -> {
                                    controller.activeRegions().stream()
                                            .filter(r -> r.name().startsWith(builder.getRemaining()))
                                            .limit(50)
                                            .forEach(r -> builder.suggest(r.name()));
                                    return builder.buildFuture();
                                })
                                .executes(c -> controller.remove(StringArgumentType.getString(c, "id")))))
                .then(manualBox(controller));
    }

    private static <S> ArgumentBuilder<S, ?> manualBox(RegionController controller) {
        IntegerArgumentType range = IntegerArgumentType.integer(-Region.LIMIT, Region.LIMIT);
        ArgumentBuilder<S, ?> tail = RequiredArgumentBuilder.<S, Integer>argument("z2", range).executes(c ->
                controller.show(Region.of("#", false,
                        getInteger(c, "x1"), getInteger(c, "y1"), getInteger(c, "z1"),
                        getInteger(c, "x2"), getInteger(c, "y2"), getInteger(c, "z2"))));
        for (String coord : new String[]{"y2", "x2", "z1", "y1", "x1"}) {
            tail = RequiredArgumentBuilder.<S, Integer>argument(coord, range).then(tail);
        }
        return LiteralArgumentBuilder.<S>literal("box").then(tail);
    }
}
