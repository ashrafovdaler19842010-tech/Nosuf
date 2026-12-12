package com.example.client.config;

public class PveBotConfig {
    public static int craftAnarchy = 503;
    public static int anvilAnarchy = 504;
    public static int sellAnarchy = 505;
    
    public static int sellPrice = 100000;
    
    // Задержки (в миллисекундах)
    public static int clickDelay = 30;   // Между кликами шифт+ЛКМ
    public static int actionDelay = 200; // Между свапом слотов в хотбаре
    public static int warpDelay = 5000;  // Ожидание телепорта на анку
    
    public static double lastX = 0, lastY = 0, lastZ = 0;
    public static long hubTimer = 0;
    
    public static long lastAntiAfkAction = 0;
    public static boolean isAntiAfkMoving = false;
}
