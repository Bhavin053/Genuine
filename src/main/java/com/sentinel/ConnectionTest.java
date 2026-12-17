package com.sentinel;

public class ConnectionTest {

    public static void main(String[] args) {

        String response = PythonConnector.testConnection();

        System.out.println("Python Server Response:");
        System.out.println(response);

    }
}