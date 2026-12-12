package com.example.client.config;

public class PveBotConfig {
    public static int craftAnarchy = 503;
    public static int anvilAnarchy = 504;
    public static int sellAnarchy = 505;
    
    public static int sellPrice = 100000; // Цена продажи в /ah
    
    // Задержки
    public static int clickDelay = 30; // Задержка между кликами
    public static int warpDelay = 5000; // Ожидание телепорта
    
    // Сохраненные координаты
    public static double lastX = 0, lastY = 0, lastZ = 0;
    public static long hubTimer = 0;
    
    // Анти-АФК
    public static long lastAntiAfkAction = 0;
    public static boolean isAntiAfkMoving = false;
}
