package com.example.tests.config;

import com.example.tests.tests.BaseTest;

import java.util.Random;

public class TestConfig {
    private static final Random random = new Random();
    public static final String API_KEY = "qazWSXedc";
    public static final String ENDPOINT = "/endpoint";

    public static String generateValidToken() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);

        StringBuilder token = new StringBuilder();
        for (byte b : bytes) {
            token.append(String.format("%02X", b));
        }
        return token.toString();
    }
}
