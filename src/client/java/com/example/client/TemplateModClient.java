package com.example.client;

import com.example.client.config.PveBotConfig;
import com.example.client.pve.PveBotManager;
import com.example.client.pvp.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class TemplateModClient implements ClientModInitializer {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nosuf", "main"));

    private static KeyMapping aimKey;
    private static KeyMapping triggerKey;

    @Override
    public void onInitializeClient() {
        aimKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.nosuf.aim",
                InputConstants.Type.KEYBOARD,
                InputConstants.UNKNOWN.getValue(),
                CATEGORY
        ));
        triggerKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.nosuf.trigger",
                InputConstants.Type.KEYBOARD,
                InputConstants.UNKNOWN.getValue(),
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (PveBotManager.isRunning) PveBotManager.tick();
            TriggerBot.tick();
            AimAssist.tick();

            while (aimKey.consumeClick()) {
                AimAssist.enabled = !AimAssist.enabled;
                chat(client, "§a[AIM] " + (AimAssist.enabled ? "ON" : "OFF"));
            }
            while (triggerKey.consumeClick()) {
                TriggerBot.enabled = !TriggerBot.enabled;
                chat(client, "§a[TRIGGER] " + (TriggerBot.enabled ? "ON" : "OFF"));
            }
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !handleCommand(message));
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> !handleCommand(command));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            if (text.contains("Предметы успешно перевыставлены")) {
                PveBotConfig.itemsRelisted = true;
            }
        });

        EspRenderer.register();
        HudRenderer.register();
    }

    private static void chat(Minecraft mc, String msg) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal(msg));
        }
    }

    private static boolean handleCommand(String msg) {
        msg = msg.trim();
        if (msg.startsWith("/")) msg = msg.substring(1);
        Minecraft mc = Minecraft.getInstance();

        if (msg.startsWith("bind aim ")) {
            setKey(aimKey, msg.substring(9).trim());
            chat(mc, "§a[AIM] bind: " + msg.substring(9).trim());
            return true;
        }
        if (msg.startsWith("bind trigger ")) {
            setKey(triggerKey, msg.substring(13).trim());
            chat(mc, "§a[TRIGGER] bind: " + msg.substring(13).trim());
            return true;
        }

        if (msg.startsWith("speed1 ")) {
            try {
                double v = Double.parseDouble(msg.substring(7).trim());
                AimAssist.speed1 = Math.min(100, Math.max(0.1, v));
                chat(mc, "§a[AIM] speed1 = " + AimAssist.speed1);
            } catch (NumberFormatException ignored) {}
            return true;
        }
        if (msg.startsWith("speed2 ")) {
            try {
                double v = Double.parseDouble(msg.substring(7).trim());
                AimAssist.speed2 = Math.min(100, Math.max(0.1, v));
                chat(mc, "§a[AIM] speed2 = " + AimAssist.speed2);
            } catch (NumberFormatException ignored) {}
            return true;
        }

        if (msg.startsWith("add friend ")) {
            String nick = msg.substring(11).trim();
            FriendManager.add(nick);
            chat(mc, "§a[FRIEND] добавлен: " + nick);
            return true;
        }
        if (msg.startsWith("remove friend ")) {
            String nick = msg.substring(14).trim();
            FriendManager.remove(nick);
            chat(mc, "§c[FRIEND] удалён: " + nick);
            return true;
        }
        if (msg.equals("friend list")) {
            chat(mc, "§a[FRIEND] список: " + String.join(", ", FriendManager.getFriends()));
            return true;
        }

        if (msg.equals("aim on")) { AimAssist.enabled = true; chat(mc, "§a[AIM] ON"); return true; }
        if (msg.equals("aim off")) { AimAssist.enabled = false; chat(mc, "§a[AIM] OFF"); return true; }
        if (msg.equals("trigger on")) { TriggerBot.enabled = true; chat(mc, "§a[TRIGGER] ON"); return true; }
        if (msg.equals("trigger off")) { TriggerBot.enabled = false; chat(mc, "§a[TRIGGER] OFF"); return true; }
        if (msg.equals("esp on")) { EspRenderer.enabled = true; chat(mc, "§a[ESP] ON"); return true; }
        if (msg.equals("esp off")) { EspRenderer.enabled = false; chat(mc, "§a[ESP] OFF"); return true; }

        if (msg.startsWith("sell ")) {
            try {
                PveBotConfig.sellPrice = Integer.parseInt(msg.substring(5).trim());
                chat(mc, "§a[PVE] Цена продажи: " + PveBotConfig.sellPrice);
            } catch (NumberFormatException e) {
                chat(mc, "§c[PVE] Неверный формат цены!");
            }
            return true;
        }
        if (msg.equals("bot start")) {
            PveBotManager.start();
            chat(mc, "§a[PVE] Бот запущен.");
            return true;
        }
        if (msg.equals("bot stop")) {
            PveBotManager.stop();
            chat(mc, "§c[PVE] Бот остановлен.");
            return true;
        }

        return false;
    }

    private static void setKey(KeyMapping mapping, String key) {
        if (mapping == null) return;
        mapping.setKey(InputConstants.getKey("key.keyboard." + key.toLowerCase()));
    }
}
