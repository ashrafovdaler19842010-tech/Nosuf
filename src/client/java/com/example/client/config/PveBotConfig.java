package com.example.client.config;

public class PveBotConfig {
    public static int craftAnarchy = 503;
    public static int anvilAnarchy = 504;
    public static int sellAnarchy = 505;
    
    public static int sellPrice = 100000;
    
    public static int clickDelay = 50;   // Задержка шифт+ЛКМ
    public static int actionDelay = 200; // Задержка между свапом
    public static int warpDelay = 4000;  // ЖДЕМ 4 СЕК ПОСЛЕ /an (чтобы прошел КД сервера)
    
    public static double lastX = 0, lastY = 0, lastZ = 0;
    public static long hubTimer = 0;
    
    public static long lastAntiAfkAction = 0;
    public static boolean isAntiAfkMoving = false;
    
    // НОВЫЙ ФЛАГ: говорит боту, что он сам сейчас телепортируется
    public static boolean isTeleporting = false; 
}
