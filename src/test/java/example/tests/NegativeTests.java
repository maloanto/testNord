package example.tests;

import com.example.tests.tests.BaseTest;
import com.example.tests.clients.AppClient;
import com.example.tests.config.TestConfig;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@Epic("Тестирование веб-сервиса")
@Feature("Негативные сценарии")
public class NegativeTests extends BaseTest {

    private final AppClient client = new AppClient();

    @Test
    @DisplayName("Неверный API ключ")
    @Description("Тест проверяет обработку запроса с неверным API ключом")
    @Severity(SeverityLevel.BLOCKER)
    @Story("Система отклоняет запросы с неверным API ключом")
    void invalidApiKey() {
        String token = TestConfig.generateValidToken();

        Allure.step("Отправляем запрос с неверным API ключом", () -> {
            Response response = given()
                    .header("X-Api-Key", "INVALID_KEY")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("Accept", "application/json")
                    .formParam("token", token)
                    .formParam("action", "LOGIN")
                    .when()
                    .post(TestConfig.ENDPOINT);

            Allure.step("Проверяем ответ", () -> {
                assertEquals(401, response.statusCode(),
                        "Неверный API ключ должен возвращать 401. Ответ: " + response.asString());
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Результат должен быть 'ERROR'");
                assertNotNull(response.jsonPath().getString("message"),
                        "Должно быть сообщение об ошибке");
            });
        });
    }

    @Test
    @DisplayName("Отсутствие API ключа")
    @Description("Тест проверяет обработку запроса без API ключа")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Система требует API ключ для доступа")
    void missingApiKey() {
        String token = TestConfig.generateValidToken();

        Allure.step("Отправляем запрос без API ключа", () -> {
            Response response = given()
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("Accept", "application/json")
                    .formParam("token", token)
                    .formParam("action", "LOGIN")
                    .when()
                    .post(TestConfig.ENDPOINT);

            assertEquals(401, response.statusCode(),
                    "Запрос без API ключа должен возвращать 401. Ответ: " + response.asString());
            assertEquals("ERROR", response.jsonPath().getString("result"),
                    "Результат должен быть 'ERROR'");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "SHORT",
            "TOO_LONG_TOKEN_1234567890_EXTRA",
            "invalid_token_with_lowercase",
            "TOKEN-WITH-SPECIAL-CHARS!",
            "TOKEN_WITH_UNDERSCORE",
            "",
            "123",
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ012345",
            "0123456789ABCDEFGHIJKLMNOPQRSTUV"
    })
    @DisplayName("Некорректный формат токена")
    @Description("Тест проверяет валидацию формата токена (только 0-9A-F, 32 символа)")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Система валидирует формат токена")
    void invalidTokenFormat(String invalidToken) {
        Allure.step("Отправляем LOGIN с невалидным токеном: " + invalidToken, () -> {
            Response response = client.login(invalidToken);

            System.out.println("Невалидный токен: '" + invalidToken + "' длина: " +
                    (invalidToken != null ? invalidToken.length() : "null"));
            System.out.println("Ответ: " + response.statusCode() + " - " + response.asString());

            assertEquals(400, response.statusCode(),
                    "Невалидный токен должен возвращать 400. Токен: '" + invalidToken +
                            "', Ответ: " + response.asString());
            assertEquals("ERROR", response.jsonPath().getString("result"),
                    "Результат должен быть 'ERROR'");

            String message = response.jsonPath().getString("message");
            assertNotNull(message, "Должно быть сообщение об ошибке");
            assertTrue(message.toLowerCase().contains("token") ||
                            message.contains("должно соответствовать"),
                    "Сообщение должно содержать информацию о валидации токена. " +
                            "Актуальное: " + message);
        });
    }

    @Test
    @DisplayName("Неизвестное действие")
    @Description("Тест проверяет обработку неизвестного действия")
    @Severity(SeverityLevel.NORMAL)
    @Story("Система отклоняет неизвестные действия")
    void unknownAction() {
        String token = TestConfig.generateValidToken();

        Allure.step("Отправляем запрос с неизвестным действием", () -> {
            Response response = client.sendRequest(token, "UNKNOWN_ACTION");

            System.out.println("Неизвестное действие, ответ: " + response.statusCode() +
                    " - " + response.asString());

            assertEquals(400, response.statusCode(),
                    "Неизвестное действие должно возвращать 400. Ответ: " + response.asString());
            assertEquals("ERROR", response.jsonPath().getString("result"),
                    "Результат должен быть 'ERROR'");

            String message = response.jsonPath().getString("message");
            assertNotNull(message, "Должно быть сообщение об ошибке");
            assertTrue(message.toLowerCase().contains("action") ||
                            message.contains("unknown"),
                    "Сообщение должно указывать на неизвестное действие. Актуальное: " + message);
        });
    }

    @Test
    @DisplayName("Действие без предварительной аутентификации")
    @Description("Тест проверяет, что ACTION недоступен без LOGIN")
    @Severity(SeverityLevel.CRITICAL)
    @Story("ACTION доступен только после успешного LOGIN")
    void actionWithoutLogin() {
        String token = TestConfig.generateValidToken();

        Allure.step("Отправляем ACTION без предварительного LOGIN", () -> {
            Response response = client.action(token);

            System.out.println("ACTION без LOGIN, ответ: " + response.statusCode() +
                    " - " + response.asString());

            assertEquals(403, response.statusCode(),
                    "ACTION без LOGIN должен возвращать 403 (токен не найден). " +
                            "Ответ: " + response.asString());
            assertEquals("ERROR", response.jsonPath().getString("result"),
                    "Результат должен быть 'ERROR'");

            String message = response.jsonPath().getString("message");
            assertNotNull(message, "Должно быть сообщение об ошибке");
            assertTrue(message.toLowerCase().contains("not found") ||
                            message.contains("Token"),
                    "Сообщение должно указывать на отсутствие токена. Актуальное: " + message);
        });
    }
}