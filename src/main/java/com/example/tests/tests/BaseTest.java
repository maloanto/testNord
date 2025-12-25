package com.example.tests.tests;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import io.restassured.RestAssured;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;


import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

public abstract class BaseTest {
    protected static WireMockServer wireMockServer;

    @BeforeAll
    static void setupAll() {
        wireMockServer = new WireMockServer(wireMockConfig().port(9999));
        wireMockServer.start();

        RestAssured.baseURI = "http://localhost:8080";
        WireMock.configureFor("localhost", 9999);

        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @BeforeEach
    void setup() {
        WireMock.reset();
        wireMockServer.resetAll();
    }

    @AfterAll
    static void tearDownAll() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }
}