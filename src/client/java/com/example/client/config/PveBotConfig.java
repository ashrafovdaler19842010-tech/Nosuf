package com.example.client.config;

public class PveBotConfig {
    public static int craftAnarchy = 503;
    public static int anvilAnarchy = 504;
    public static int sellAnarchy = 505;
    
    public static int sellPrice = 100000;
    
    // СНИЖЕННЫЕ ЗАДЕРЖКИ (как ты просил)
    public static int clickDelay = 50;   
    public static int actionDelay = 50; 
    public static int warpDelay = 1000;  // 1 секунда после телепорта
    
    public static double lastX = 0, lastY = 0, lastZ = 0;
    public static long hubTimer = 0;
    
    public static long lastAntiAfkAction = 0;
    public static boolean isAntiAfkMoving = false;
    public static boolean isTeleporting = false; 
    
    // Таймер заморозки после телепорта (3 секунды)
    public static long antiAfkFreezeUntil = 0;
}
