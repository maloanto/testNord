package com.example.tests.clients;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.response.Response;
import com.example.tests.config.TestConfig;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class AppClient {

    public Response sendRequest(String token, String action) {
        Map<String, String> formParams = new HashMap<>();
        formParams.put("token", token);
        formParams.put("action", action);

        return given()
                .filter(new AllureRestAssured())
                .header("X-Api-Key", TestConfig.API_KEY)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .formParams(formParams)
                .when()
                .post(TestConfig.ENDPOINT);
    }

    public Response login(String token) {
        return sendRequest(token, "LOGIN");
    }

    public Response action(String token) {
        return sendRequest(token, "ACTION");
    }

    public Response logout(String token) {
        return sendRequest(token, "LOGOUT");
    }
}
