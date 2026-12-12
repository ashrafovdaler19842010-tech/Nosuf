    // --- ОБНОВЛЕННАЯ ПРОВЕРКА ТЕЛЕПОРТА ---
    private static boolean checkModeratorTeleport(Minecraft mc) {
        double distSq = Math.pow(mc.player.getX() - PveBotConfig.lastX, 2) + 
                        Math.pow(mc.player.getY() - PveBotConfig.lastY, 2) + 
                        Math.pow(mc.player.getZ() - PveBotConfig.lastZ, 2);
        
        // Если бот двигается сам (анти-афк), мы постоянно обновляем его "якорь"
        if (PveBotConfig.isAntiAfkMoving) {
            PveBotConfig.lastX = mc.player.getX();
            PveBotConfig.lastY = mc.player.getY();
            PveBotConfig.lastZ = mc.player.getZ();
            return false;
        }

        // Порог 2500 = 50 блоков в квадрате. 
        // Если нас откинуло дальше 50 блоков и мы не ждем телепорт сами — это модер.
        if (distSq > 2500 && System.currentTimeMillis() > PveBotConfig.hubTimer) {
            mc.player.connection.sendCommand("hub");
            PveBotConfig.hubTimer = System.currentTimeMillis() + 15 * 60 * 1000;
            stop();
            mc.player.sendSystemMessage(Component.literal("§c[PVE] Модер телепортировал! Уходим в хаб на 15 минут."));
            return true;
        }
        return false;
    }

    // --- ОБНОВЛЕННЫЙ АНТИ-АФК ---
    private static void doAntiAfk(Minecraft mc) {
        long now = System.currentTimeMillis();
        // Раз в 2 секунды делаем микро-движение
        if (now - PveBotConfig.lastAntiAfkAction > 2000) {
            PveBotConfig.isAntiAfkMoving = true;
            
            // 1. Плавные повороты камеры (это безопасно, координаты не меняются)
            mc.player.setYRot(mc.player.getYRot() + (float)(Math.random() * 10 - 5));
            mc.player.setXRot(mc.player.getXRot() + (float)(Math.random() * 4 - 2));
            
            // 2. Микро движение (опционально, если сервер требует именно ходьбу)
            // Если ты хочешь избежать дрифта ВООБЩЕ, закомментируй блок ниже.
            // Но если сервер кикает за афк без ходьбы, оставь его.
            /*
            if (Math.random() > 0.5) {
                mc.options.keyUp.setDown(true);
            } else {
                mc.options.keyDown.setDown(true);
            }
            new Thread(() -> {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                mc.options.keyUp.setDown(false);
                mc.options.keyDown.setDown(false);
                // Как только бот перестал идти, обновляем его якорь
                PveBotConfig.lastX = mc.player.getX();
                PveBotConfig.lastY = mc.player.getY();
                PveBotConfig.lastZ = mc.player.getZ();
                PveBotConfig.isAntiAfkMoving = false;
            }).start();
            */
            
            // Если мы не используем WASD, просто снимаем флаг сразу
            PveBotConfig.isAntiAfkMoving = false;
            PveBotConfig.lastAntiAfkAction = now;
        }
    }
