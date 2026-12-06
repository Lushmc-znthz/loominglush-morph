package com.loominglush;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class LoomingLushMod implements ModInitializer {
    public static final String MOD_ID = "loominglush";

    /** player uuid -> mob id (server side) */
    private static final Map<UUID, String> DISGUISES = new ConcurrentHashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(DisguisePayload.ID, DisguisePayload.CODEC);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            register(dispatcher, "LoomingLush");
            register(dispatcher, "loominglush");
        });

        // New player joins -> tell them who is disguised as what
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                DISGUISES.forEach((uuid, mob) -> sender.sendPacket(new DisguisePayload(uuid, mob))));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            if (DISGUISES.remove(id) != null) {
                broadcast(server, new DisguisePayload(id, ""));
            }
        });
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher, String name) {
        LiteralArgumentBuilder<ServerCommandSource> root = literal(name);

        root.then(literal("reset").executes(ctx -> {
            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
            DISGUISES.remove(player.getUuid());
            broadcast(ctx.getSource().getServer(), new DisguisePayload(player.getUuid(), ""));
            ctx.getSource().sendFeedback(() -> Text.literal("You are yourself again!"), false);
            return 1;
        }));

        root.then(argument("mob", IdentifierArgumentType.identifier())
                .suggests((c, b) -> CommandSource.suggestIdentifiers(
                        Registries.ENTITY_TYPE.getIds().stream()
                                .filter(id -> !id.equals(Registries.ENTITY_TYPE.getId(EntityType.PLAYER)))
                                .toList(), b))
                .executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    Identifier id = IdentifierArgumentType.getIdentifier(ctx, "mob");
                    if (!Registries.ENTITY_TYPE.containsId(id)
                            || Registries.ENTITY_TYPE.get(id) == EntityType.PLAYER) {
                        ctx.getSource().sendError(Text.literal("Unknown mob: " + id));
                        return 0;
                    }
                    DISGUISES.put(player.getUuid(), id.toString());
                    broadcast(ctx.getSource().getServer(), new DisguisePayload(player.getUuid(), id.toString()));
                    ctx.getSource().sendFeedback(() -> Text.literal("You are now a " + id.getPath() + "!"), false);
                    return 1;
                }));

        dispatcher.register(root);
    }

    private static void broadcast(MinecraftServer server, DisguisePayload payload) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }
}
