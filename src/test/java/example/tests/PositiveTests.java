package example.tests;

import com.example.tests.tests.BaseTest;
import com.example.tests.clients.AppClient;
import com.example.tests.config.TestConfig;
import com.example.tests.utils.WireMockUtils;
import io.qameta.allure.*;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

@Epic("Тестирование веб-сервиса")
@Feature("Позитивные сценарии")
public class PositiveTests extends BaseTest {

    private final AppClient client = new AppClient();

    @Test
    @DisplayName("Успешная аутентификация")
    @Description("Тест проверяет успешную аутентификацию пользователя с уникальным токеном")
    @Severity(SeverityLevel.BLOCKER)
    @Story("Пользователь может успешно аутентифицироваться")
    void successfulLogin() {
        String token = TestConfig.generateValidToken();

        Allure.step("Настраиваем WireMock для успешного ответа", () -> {
            WireMockUtils.mockAuthSuccess(token);
        });

        Allure.step("Отправляем запрос на LOGIN", () -> {
            Response response = client.login(token);

            Allure.step("Проверяем ответ", () -> {
                assertEquals(200, response.statusCode(),
                        "LOGIN должен вернуть 200");
                assertEquals("OK", response.jsonPath().getString("result"),
                        "Результат LOGIN должен быть 'OK'");
                assertNull(response.jsonPath().getString("message"),
                        "При успешном LOGIN поле 'message' должно быть null");
            });
        });

        Allure.step("Проверяем вызов внешнего сервиса", () -> {
            WireMockUtils.verifyAuthCalled(token, 1);
        });
    }

    @Test
    @DisplayName("Успешное выполнение действия после аутентификации")
    @Description("Тест проверяет цепочку LOGIN -> ACTION")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Пользователь может выполнять действия после аутентификации")
    void successfulActionAfterLogin() {
        String token = TestConfig.generateValidToken();

        Allure.step("Настраиваем WireMock", () -> {
            WireMockUtils.mockAuthSuccess(token);
            WireMockUtils.mockDoActionSuccess(token);
        });

        Allure.step("Выполняем LOGIN", () -> {
            Response loginResponse = client.login(token);

            assertEquals(200, loginResponse.statusCode(),
                    "LOGIN должен вернуть 200");
            assertEquals("OK", loginResponse.jsonPath().getString("result"),
                    "Результат LOGIN должен быть 'OK'");

            WireMockUtils.verifyAuthCalled(token, 1);
        });

        Allure.step("Выполняем ACTION", () -> {
            Response actionResponse = client.action(token);

            assertEquals(200, actionResponse.statusCode(),
                    "ACTION должен вернуть 200");
            assertEquals("OK", actionResponse.jsonPath().getString("result"),
                    "Результат ACTION должен быть 'OK'");
        });

        Allure.step("Проверяем вызовы внешних сервисов", () -> {
            WireMockUtils.verifyAuthCalled(token, 1);
            WireMockUtils.verifyDoActionCalled(token, 1);
        });
    }

    @Test
    @DisplayName("Повторный LOGIN с тем же токеном должен вернуть 409")
    @Description("Тест проверяет, что нельзя аутентифицироваться дважды с одним токеном")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Система предотвращает повторную аутентификацию")
    void duplicateLoginShouldFail() {
        String token = TestConfig.generateValidToken();

        Allure.step("Первый LOGIN (успешный)", () -> {
            WireMockUtils.mockAuthSuccess(token);

            Response firstLogin = client.login(token);

            assertEquals(200, firstLogin.statusCode());
            assertEquals("OK", firstLogin.jsonPath().getString("result"));
        });

        Allure.step("Второй LOGIN (должен вернуть 409)", () -> {
            Response secondLogin = client.login(token);

            assertEquals(409, secondLogin.statusCode(),
                    "Повторный LOGIN должен вернуть 409 Conflict");
            assertEquals("ERROR", secondLogin.jsonPath().getString("result"));
            assertTrue(secondLogin.jsonPath().getString("message").contains("already exists"),
                    "Сообщение должно содержать 'already exists'");
        });

        Allure.step("Проверяем, что на WireMock ушел только один запрос", () -> {
            WireMockUtils.verifyAuthCalled(token, 1);
        });
    }

    @Test
    @DisplayName("Успешный выход из системы (LOGOUT)")
    @Description("Тест проверяет цепочку LOGIN -> LOGOUT -> проверка удаления токена")
    @Severity(SeverityLevel.NORMAL)
    @Story("Пользователь может выйти из системы")
    void successfulLogout() {
        String token = TestConfig.generateValidToken();
        System.out.println("Тест LOGOUT, токен: " + token);

        Allure.step("Настраиваем WireMock и выполняем LOGIN", () -> {
            WireMockUtils.mockAuthSuccess(token);
            WireMockUtils.mockDoActionSuccess(token);

            Response loginResponse = client.login(token);
            System.out.println("LOGIN ответ: " + loginResponse.statusCode() + " - " + loginResponse.asString());

            assertEquals(200, loginResponse.statusCode(),
                    "LOGIN должен вернуть 200. Ответ: " + loginResponse.asString());
            assertEquals("OK", loginResponse.jsonPath().getString("result"),
                    "Результат LOGIN должен быть 'OK'");

            Response actionAfterLogin = client.action(token);
            assertEquals(200, actionAfterLogin.statusCode(),
                    "ACTION должен работать после LOGIN");
            assertEquals("OK", actionAfterLogin.jsonPath().getString("result"));
        });

        Allure.step("Выполняем LOGOUT", () -> {
            Response logoutResponse = client.logout(token);
            System.out.println("LOGOUT ответ: " + logoutResponse.statusCode() + " - " + logoutResponse.asString());

            assertEquals(200, logoutResponse.statusCode(),
                    "LOGOUT должен вернуть 200. Ответ: " + logoutResponse.asString());
            assertEquals("OK", logoutResponse.jsonPath().getString("result"),
                    "Результат LOGOUT должен быть 'OK'");
        });

        Allure.step("Проверяем, что токен удален", () -> {
            Response actionAfterLogout = client.action(token);
            System.out.println("ACTION после LOGOUT: " + actionAfterLogout.statusCode() +
                    " - " + actionAfterLogout.asString());

            assertEquals(403, actionAfterLogout.statusCode(),
                    "После LOGOUT ACTION должен возвращать 403 (токен не найден). " +
                            "Ответ: " + actionAfterLogout.asString());

            assertEquals("ERROR", actionAfterLogout.jsonPath().getString("result"),
                    "Результат должен быть 'ERROR'");

            String message = actionAfterLogout.jsonPath().getString("message");
            assertNotNull(message, "Сообщение об ошибке не должно быть null");
            assertTrue(message.contains("not found") || message.contains("Token"),
                    "Сообщение должно указывать на отсутствие токена. Актуальное: '" + message + "'");
        });
    }

    @Test
    @DisplayName("После LOGOUT можно снова LOGIN")
    @Description("Тест проверяет возможность повторной аутентификации после выхода")
    @Severity(SeverityLevel.NORMAL)
    @Story("Пользователь может повторно войти в систему")
    void loginAfterLogout() {
        String token = TestConfig.generateValidToken();

        Allure.step("LOGIN -> LOGOUT", () -> {
            WireMockUtils.mockAuthSuccess(token);

            Response login1 = client.login(token);
            assertEquals(200, login1.statusCode());
            assertEquals("OK", login1.jsonPath().getString("result"));

            Response logout = client.logout(token);
            assertEquals(200, logout.statusCode());
            assertEquals("OK", logout.jsonPath().getString("result"));
        });

        Allure.step("LOGIN после LOGOUT", () -> {
            WireMockUtils.mockAuthSuccess(token);

            Response login2 = client.login(token);

            assertEquals(200, login2.statusCode(),
                    "После LOGOUT можно снова выполнить LOGIN");
            assertEquals("OK", login2.jsonPath().getString("result"));

            WireMockUtils.verifyAuthCalled(token, 2);
        });
    }

    @Test
    @DisplayName("Полный цикл работы: LOGIN -> ACTION -> LOGOUT")
    @Description("Тест проверяет полный цикл работы пользователя в системе")
    @Severity(SeverityLevel.BLOCKER)
    @Story("Пользователь может выполнить полный цикл работы с системой")
    void fullUserCycle() {
        String token = TestConfig.generateValidToken();
        System.out.println("Тест fullUserCycle, токен: " + token);

        Allure.step("1. Аутентификация", () -> {
            WireMockUtils.mockAuthSuccess(token);
            Response response = client.login(token);

            assertEquals(200, response.statusCode(),
                    "LOGIN должен вернуть 200. Ответ: " + response.asString());
            assertEquals("OK", response.jsonPath().getString("result"),
                    "Результат LOGIN должен быть 'OK'");

            WireMockUtils.verifyAuthCalled(token, 1);
        });

        Allure.step("2. Несколько действий", () -> {
            WireMockUtils.mockDoActionSuccess(token);

            Response action1 = client.action(token);
            assertEquals(200, action1.statusCode(),
                    "Первое ACTION должно вернуть 200");
            assertEquals("OK", action1.jsonPath().getString("result"),
                    "Результат первого ACTION должен быть 'OK'");

            Response action2 = client.action(token);
            assertEquals(200, action2.statusCode(),
                    "Второе ACTION должно вернуть 200");
            assertEquals("OK", action2.jsonPath().getString("result"),
                    "Результат второго ACTION должен быть 'OK'");

            WireMockUtils.verifyDoActionCalled(token, 2);
        });

        Allure.step("3. Выход из системы", () -> {
            Response logoutResponse = client.logout(token);

            assertEquals(200, logoutResponse.statusCode(),
                    "LOGOUT должен вернуть 200. Ответ: " + logoutResponse.asString());
            assertEquals("OK", logoutResponse.jsonPath().getString("result"),
                    "Результат LOGOUT должен быть 'OK'");
        });

        Allure.step("4. Попытка действия после выхода", () -> {
            Response actionAfterLogout = client.action(token);

            assertEquals(403, actionAfterLogout.statusCode(),
                    "После LOGOUT ACTION должен вернуть 403 (токен не найден). " +
                            "Ответ: " + actionAfterLogout.asString());
            assertEquals("ERROR", actionAfterLogout.jsonPath().getString("result"),
                    "Результат должен быть 'ERROR'");

            String message = actionAfterLogout.jsonPath().getString("message");
            assertTrue(message != null && message.contains("not found"),
                    "Сообщение должно содержать 'not found'. Актуальное: " + message);
        });
    }

    @Test
    @DisplayName("Параллельная работа с разными токенами")
    @Description("Тест проверяет изоляцию сессий разных пользователей")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Система обеспечивает изоляцию сессий пользователей")
    void multipleTokensIsolation() {
        String token1 = TestConfig.generateValidToken();
        String token2 = TestConfig.generateValidToken();

        System.out.println("Тест multipleTokensIsolation");
        System.out.println("Токен 1: " + token1);
        System.out.println("Токен 2: " + token2);

        Allure.step("Настраиваем WireMock для обоих токенов", () -> {
            WireMockUtils.mockAuthSuccess(token1);
            WireMockUtils.mockDoActionSuccess(token1);
            WireMockUtils.mockAuthSuccess(token2);
            WireMockUtils.mockDoActionSuccess(token2);
        });

        Allure.step("1. Работа с первым пользователем", () -> {
            Response login1 = client.login(token1);
            assertEquals(200, login1.statusCode(),
                    "LOGIN для token1 должен вернуть 200");
            assertEquals("OK", login1.jsonPath().getString("result"));

            Response action1 = client.action(token1);
            assertEquals(200, action1.statusCode(),
                    "ACTION для token1 должен вернуть 200");
            assertEquals("OK", action1.jsonPath().getString("result"));
        });

        Allure.step("2. Попытка действия со вторым токеном БЕЗ LOGIN", () -> {
            Response action2 = client.action(token2);

            assertEquals(403, action2.statusCode(),
                    "ACTION для незалогиненного token2 должен вернуть 403");
            assertEquals("ERROR", action2.jsonPath().getString("result"));
            assertTrue(action2.jsonPath().getString("message").contains("not found"),
                    "Сообщение должно указывать, что токен не найден");
        });

        Allure.step("3. Работа со вторым пользователем", () -> {
            Response login2 = client.login(token2);
            assertEquals(200, login2.statusCode(),
                    "LOGIN для token2 должен вернуть 200");
            assertEquals("OK", login2.jsonPath().getString("result"));

            Response action2AfterLogin = client.action(token2);
            assertEquals(200, action2AfterLogin.statusCode(),
                    "ACTION для token2 после LOGIN должен вернуть 200");
            assertEquals("OK", action2AfterLogin.jsonPath().getString("result"));
        });

        Allure.step("4. Проверяем изоляцию - токены независимы", () -> {
            Response action1Again = client.action(token1);
            assertEquals(200, action1Again.statusCode(),
                    "token1 должен продолжать работать");
            assertEquals("OK", action1Again.jsonPath().getString("result"));

            Response action2Again = client.action(token2);
            assertEquals(200, action2Again.statusCode(),
                    "token2 должен работать после LOGIN");
            assertEquals("OK", action2Again.jsonPath().getString("result"));
        });

        Allure.step("5. Проверяем вызовы внешних сервисов", () -> {
            WireMockUtils.verifyAuthCalled(token1, 1);
            WireMockUtils.verifyDoActionCalled(token1, 2); // Два вызова: в шаге 1 и 4
            WireMockUtils.verifyAuthCalled(token2, 1);
            WireMockUtils.verifyDoActionCalled(token2, 2); // Два вызова: в шаге 3 и 4
        });
    }
}
