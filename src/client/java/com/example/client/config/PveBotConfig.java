package com.example.client.config;

public class PveBotConfig {
    public static int craftAnarchy = 503;
    public static int anvilAnarchy = 504;
    public static int sellAnarchy = 505;

    public static int sellPrice = 100000;

    public static int clickDelay = 150;
    public static int actionDelay = 200;  // АНВИЛ (не трогаем)
    public static int craftDelay = 230;   // КРАФТ (+30 мс)
    public static int buyDelay = 130;     // ПОКУПКА (+30 мс)
    public static int warpDelay = 1500;

    public static double lastX = 0, lastY = 0, lastZ = 0;
    public static long hubTimer = 0;

    public static long lastAntiAfkAction = 0;
    public static boolean isAntiAfkMoving = false;
    public static boolean isTeleporting = false;
    public static long antiAfkFreezeUntil = 0;

    public static long lastTeleportTo505 = 0;

    public static boolean itemsRelisted = false;
    public static long relistingStartTime = 0;

    public static int currentTargetAnarchy = 0;
}
