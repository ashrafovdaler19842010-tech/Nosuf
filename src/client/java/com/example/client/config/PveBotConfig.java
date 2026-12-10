package com.example.client.config;

public class PveBotConfig {
    // Номера анок (по умолчанию)
    public static int craftAnarchy = 504;
    public static int anvilAnarchy = 505;
    public static int reserveAnarchy = 506;
    
    // Цена продажи
    public static int sellPrice = 99999;
    
    // Задержки (в миллисекундах)
    public static int actionDelay = 250; // Между кликами
    public static int warpDelay = 5000;  // Ожидание телепорта
    
    // Координаты для проверки телепорта модером
    public static double lastX = 0, lastY = 0, lastZ = 0;
    public static long hubTimer = 0;
}
