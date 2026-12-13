package com.example.client.config;

public class PveBotConfig {
    public static int craftAnarchy = 503;
    public static int anvilAnarchy = 504;
    public static int sellAnarchy = 505;

    public static int sellPrice = 300000; // поставил как на скрине

    // Задержки
    public static int clickDelay = 150;
    public static int actionDelay = 150;
    public static int warpDelay = 1000; // 1 секунда между анками

    public static double lastX = 0, lastY = 0, lastZ = 0;
    public static long hubTimer = 0;

    public static long lastAntiAfkAction = 0;
    public static boolean isAntiAfkMoving = false;
    public static boolean isTeleporting = false;
    public static long antiAfkFreezeUntil = 0;

    public static long lastTeleportTo505 = 0; 
    
    // Аукцион
    public static boolean itemBought = false; // Слушатель чата ставит true, когда видит "У вас купили"
    public static long ahSellStartTime = 0;   // Время начала продажи текущего слота
}
