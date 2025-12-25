package com.example.tests.utils;

import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.*;

public class WireMockUtils {

    public static void mockAuthSuccess(String token) {
        stubFor(post(urlEqualTo("/auth"))
                .withHeader("Content-Type", equalTo("application/x-www-form-urlencoded"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")));
    }

    public static void mockDoActionSuccess(String token) {
        stubFor(post(urlEqualTo("/doAction"))
                .withHeader("Content-Type", equalTo("application/x-www-form-urlencoded"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse()
                        .withStatus(200)));
    }

    public static void verifyAuthCalled(String token, int times) {
        verify(times, postRequestedFor(urlEqualTo("/auth"))
                .withRequestBody(containing("token=" + token)));
    }

    public static void verifyDoActionCalled(String token, int times) {
        verify(times, postRequestedFor(urlEqualTo("/doAction"))
                .withRequestBody(containing("token=" + token)));
    }
}
