package com.loominglush;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LoomingLushClient implements ClientModInitializer {
    /** player uuid -> dummy mob entity used only for rendering */
    public static final Map<UUID, LivingEntity> DISGUISES = new ConcurrentHashMap<>();

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(DisguisePayload.ID, (payload, context) ->
                context.client().execute(() -> apply(payload)));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DISGUISES.clear());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null) return;
            Iterator<Map.Entry<UUID, LivingEntity>> it = DISGUISES.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, LivingEntity> e = it.next();
                PlayerEntity player = client.world.getPlayerByUuid(e.getKey());
                if (player == null) continue;
                LivingEntity mob = e.getValue();
                double dx = player.getX() - player.prevX;
                double dz = player.getZ() - player.prevZ;
                float speed = Math.min((float) Math.sqrt(dx * dx + dz * dz) * 4.0f, 1.0f);
                mob.limbAnimator.updateLimbs(speed, 0.4f);
            }
        });
    }

    private static void apply(DisguisePayload payload) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (payload.mobId().isEmpty() || client.world == null) {
            DISGUISES.remove(payload.player());
            return;
        }
        Identifier id = Identifier.tryParse(payload.mobId());
        if (id == null || !Registries.ENTITY_TYPE.containsId(id)) {
            DISGUISES.remove(payload.player());
            return;
        }
        EntityType<?> type = Registries.ENTITY_TYPE.get(id);
        Entity entity = type.create(client.world);
        if (entity instanceof LivingEntity living) {
            DISGUISES.put(payload.player(), living);
        } else {
            // Not a living mob (boat, minecart, etc.) -> ignore
            DISGUISES.remove(payload.player());
        }
    }

    /** Copy the player's position / rotation / animation state onto the dummy mob. */
    public static void sync(LivingEntity mob, PlayerEntity p) {
        mob.setPos(p.getX(), p.getY(), p.getZ());
        mob.prevX = p.prevX; mob.prevY = p.prevY; mob.prevZ = p.prevZ;
        mob.lastRenderX = p.lastRenderX; mob.lastRenderY = p.lastRenderY; mob.lastRenderZ = p.lastRenderZ;

        mob.setYaw(p.getYaw());      mob.prevYaw = p.prevYaw;
        mob.setPitch(p.getPitch());  mob.prevPitch = p.prevPitch;
        mob.bodyYaw = p.bodyYaw;     mob.prevBodyYaw = p.prevBodyYaw;
        mob.headYaw = p.headYaw;     mob.prevHeadYaw = p.prevHeadYaw;

        mob.age = p.age;
        mob.handSwinging = p.handSwinging;
        mob.handSwingTicks = p.handSwingTicks;
        mob.handSwingProgress = p.handSwingProgress;
        mob.lastHandSwingProgress = p.lastHandSwingProgress;
        mob.hurtTime = p.hurtTime;
        mob.maxHurtTime = p.maxHurtTime;
        mob.deathTime = p.deathTime;
        mob.setSneaking(p.isSneaking());
        mob.setOnGround(p.isOnGround());
        mob.setInvisible(p.isInvisible());
    }
}
