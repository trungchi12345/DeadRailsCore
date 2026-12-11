package com.deadrailscore.module3_economy;

public class ClientEconomyData {
    private static int balance = 0;

    public static int getBalance() {
        return balance;
    }

    public static void setBalance(int balance) {
        ClientEconomyData.balance = Math.max(0, balance);
    }
}
