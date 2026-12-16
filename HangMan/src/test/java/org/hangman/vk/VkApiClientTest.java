
package org.hangman.vk;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class VkApiClientTest {

    private static final String TEST_TOKEN = "test-token";
    private static final long TEST_GROUP_ID = 123456;
    private static final String TEST_API_VERSION = "5.199";

    private HttpServer server;
    private VkApiClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        // обработчики запросов

        // возвращение JSON на запрос
        server.createContext(
                "/method/groups.getLongPollServer",
                exchange -> {
                    readRequestBody(exchange);

                    sendJson(exchange, """
                            {
                              "response": {
                                "server": "http://localhost/longpoll",
                                "key": "test-key",
                                "ts": "12345"
                              }
                            }
                            """);
                }
        );

        // имитация получения обновлений Long Poll
        server.createContext(
                "/longpoll",
                exchange -> sendJson(exchange, """
                        {
                          "ts": "12346",
                          "updates": [
                            {
                              "type": "message_new",
                              "object": {
                                "message": {
                                  "text": "Привет"
                                }
                              }
                            }
                          ]
                        }
                        """)
        );

        // имитация отправки сообщения
        server.createContext(
                "/method/messages.send",
                exchange -> {
                    readRequestBody(exchange);

                    sendJson(exchange, "{\"response\":98765}");
                }
        );

        // обработчики ошибок

        // HTTP 500
        server.createContext(
                "/method/http-error",
                exchange -> {
                    exchange.sendResponseHeaders(500, -1);
                    exchange.close();
                }
        );

        // ошибка VK API
        server.createContext(
                "/method/api-error",
                exchange -> sendJson(exchange, """
                {
                  "error": {
                    "error_code": 5,
                    "error_msg": "User authorization failed"
                  }
                }
                """)
        );

        // неполные параметры Long Pull
        server.createContext(
                "/method/missing-fields",
                exchange -> sendJson(exchange, """
                {
                  "response": {
                    "server": "http://localhost/longpoll"
                  }
                }
                """)
        );

        // HTTP - статус
        server.createContext(
                "/longpoll-error",
                exchange -> {
                    exchange.sendResponseHeaders(500, -1);
                    exchange.close();
                }
        );

        // отсутствие ts
        server.createContext(
                "/longpoll-missing-ts",
                exchange -> sendJson(exchange, """
                {
                  "updates": []
                }
                """)
        );

        // отсутствие update
        server.createContext(
                "/longpoll-missing-updates",
                exchange -> sendJson(exchange, """
                {
                  "ts": "12346"
                }
                """)
        );

        // неправильный тип update
        server.createContext(
                "/longpoll-invalid-updates",
                exchange -> sendJson(exchange, """
                {
                  "ts": "12346",
                  "updates": "invalid"
                }
                """)
        );

        // запуск сервера
        server.start();

        // адрес, по которому тестируемый VkApiClient будет
        // обращаться к серверу
        String baseUrl = "http://127.0.0.1:"
                + server.getAddress().getPort()
                + "/method/";

        client = new VkApiClient(
                TEST_TOKEN,
                TEST_GROUP_ID,
                TEST_API_VERSION,
                HttpClient.newHttpClient(),
                baseUrl
        );
    }

    // остановка сервера после теста
    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    /*
    Локальный сервер имитирует ответ VK. Тест проверяет, что клиент:
    - отправляет запрос на сервер;
    - разбирает полученный JSON;
    - создаёт правильный LongPollServer (java - объект)
     */
    @Test
    void getLongPollServerReturnsCorrectData() throws Exception {
        LongPollServer result = client.getLongPollServer();

        assertNotNull(result);
        assertEquals(
                "http://localhost/longpoll",
                result.getServer()
        );
        assertEquals("test-key", result.getKey());
        assertEquals("12345", result.getTs());
    }

    /*
    Создается LPS, который вернет JSON с 1 обновлением:
    - получение нового ts;
    - преобразование массива updates в список LongPollUpdate;
    - сохранение типа события;
    - возможность прочитать текст сообщения внутри JSON;
    - отсутствие ошибки failed.
     */
    @Test
    void getUpdatesReturnsCorrectData() throws Exception {
        LongPollServer longPollServer =
                createLongPollServer("/longpoll");

        LongPollResponse result = client.getUpdates(
                longPollServer,
                "12345"
        );

        assertNotNull(result);
        assertEquals("12346", result.getTs());

        assertEquals(1, result.getUpdates().size());

        LongPollUpdate update = result.getUpdates().get(0);

        assertEquals("message_new", update.getType());
        assertEquals(
                "Привет",
                update.getObject()
                        .path("message")
                        .path("text")
                        .asText()
        );

        assertNull(result.getFailed());
    }

    /*
    параметры отправленного POST-запроса:
    - peer_id;
    - message;
    - access_token;
    - v;
    - наличие random_id.
     */
    @Test
    void sendMessageSendsCorrectRequest() throws Exception {
        client.sendMessage(2000000001L, "Привет, мир!");

        // Проверим, что запрос дошёл до локального сервера
        String requestBody = lastRequestBody.get();
        assertNotNull(requestBody);

        Map<String, String> parameters =
                parseFormData(requestBody);

        assertEquals(
                "2000000001",
                parameters.get("peer_id")
        );

        assertEquals(
                "Привет, мир!",
                parameters.get("message")
        );

        assertEquals(
                TEST_TOKEN,
                parameters.get("access_token")
        );

        assertEquals(
                TEST_API_VERSION,
                parameters.get("v")
        );

        assertNotNull(parameters.get("random_id"));
    }

    // HTTP ошибка
    @Test
    void getLongPollServerHandlesHttpError() {
        IOException exception = assertThrows(
                IOException.class,
                () -> clientWithEndpoint("http-error")
                        .getLongPollServer()
        );

        assertTrue(exception.getMessage().contains("500"));
    }

    // ошибка VK API
    @Test
    void getLongPollServerHandlesApiError() {
        IOException exception = assertThrows(
                IOException.class,
                () -> clientWithEndpoint("api-error")
                        .getLongPollServer()
        );

        assertTrue(
                exception.getMessage()
                        .contains("User authorization failed")
        );
    }

    // некорректный JSON
    @Test
    void getLongPollServerHandlesInvalidJson() {
        assertThrows(
                IOException.class,
                () -> clientWithEndpoint("invalid-json")
                        .getLongPollServer()
        );
    }

    // отсутствующие поля
    @Test
    void getLongPollServerHandlesMissingFields() {
        IOException exception = assertThrows(
                IOException.class,
                () -> clientWithEndpoint("missing-fields")
                        .getLongPollServer()
        );

        assertTrue(
                exception.getMessage().contains("неполные параметры")
        );
    }

    @Test
    void getUpdatesHandlesHttpError() {
        LongPollServer longPollServer =
                createLongPollServer("/longpoll-error");

        IOException exception = assertThrows(
                IOException.class,
                () -> client.getUpdates(longPollServer, "12345")
        );

        assertTrue(exception.getMessage().contains("500"));
    }

    // передача поля failed
    @Test
    void getUpdatesReturnsFailedCode() throws Exception {
        server.createContext(
                "/longpoll-failed",
                exchange -> sendJson(exchange, """
                    {
                      "ts": "12345",
                      "failed": 1,
                      "updates": []
                    }
                    """)
        );

        LongPollServer longPollServer =
                createLongPollServer("/longpoll-failed");

        LongPollResponse result = client.getUpdates(
                longPollServer,
                "12345"
        );

        assertEquals(1, result.getFailed());
        assertEquals("12345", result.getTs());
        assertTrue(result.getUpdates().isEmpty());
    }

    // отсутствие ts
    @Test
    void getUpdatesHandlesMissingTs() {
        LongPollServer longPollServer =
                createLongPollServer("/longpoll-missing-ts");

        assertThrows(
                IOException.class,
                () -> client.getUpdates(longPollServer, "12345")
        );
    }

    // отсутствие поля updates
    @Test
    void getUpdatesHandlesMissingUpdates() {
        LongPollServer longPollServer =
                createLongPollServer("/longpoll-missing-updates");

        assertThrows(
                IOException.class,
                () -> client.getUpdates(longPollServer, "12345")
        );
    }

    // обновлений нет, но пустой массив на месте
    @Test
    void getUpdatesAcceptsEmptyUpdatesArray() throws Exception {
        server.createContext(
                "/longpoll-empty-updates",
                exchange -> sendJson(exchange, """
                    {
                      "ts": "12346",
                      "updates": []
                    }
                    """)
        );

        LongPollServer longPollServer =
                createLongPollServer("/longpoll-empty-updates");

        LongPollResponse result = client.getUpdates(
                longPollServer,
                "12345"
        );

        assertEquals("12346", result.getTs());
        assertTrue(result.getUpdates().isEmpty());
    }

    // неправильный тип updates
    @Test
    void getUpdatesHandlesInvalidUpdatesType() {
        LongPollServer longPollServer =
                createLongPollServer("/longpoll-invalid-updates");

        assertThrows(
                IOException.class,
                () -> client.getUpdates(longPollServer, "12345")
        );
    }

    // объект - контейнер, внутри которого хранится строка,
    // позволяет безопасно передать значение между потоками
    // (безопасное чтение и запись)
    private final AtomicReference<String> lastRequestBody =
            new AtomicReference<>();

    private void readRequestBody(HttpExchange exchange)
            throws IOException {

        String body = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8
        );

        lastRequestBody.set(body);
    }

    // преобразует строку данных в Map для проверки параметров
    private Map<String, String> parseFormData(String body) {
        return Arrays.stream(body.split("&"))
                .map(parameter -> parameter.split("=", 2))
                .collect(Collectors.toMap(
                        pair -> URLDecoder.decode(
                                pair[0],
                                StandardCharsets.UTF_8
                        ),
                        pair -> URLDecoder.decode(
                                pair.length > 1 ? pair[1] : "",
                                StandardCharsets.UTF_8
                        )
                ));
    }

    // имитирует ответ VK API от локального HTTP-сервера
    // получает объект HTTP-обмена (exchange) и строку JSON (json),
    // затем отправляет эту строку клиенту.
    private void sendJson(
            HttpExchange exchange,
            String json
    ) throws IOException {

        byte[] response = json.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8"
        );

        exchange.sendResponseHeaders(200, response.length);

        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    // отдельный экземпляр клиента, направленный на нужный обработчик локального сервера
    private VkApiClient clientWithEndpoint(String endpoint) {
        return new VkApiClient(
                TEST_TOKEN,
                TEST_GROUP_ID,
                TEST_API_VERSION,
                HttpClient.newHttpClient(),
                "http://127.0.0.1:"
                        + server.getAddress().getPort()
                        + "/method/" + endpoint + "/"
        );
    }

    // создание объекта LPS с тремя значениями:
    // адрес, тестовый ключ, тестовая метка времени
    private LongPollServer createLongPollServer(String path) {
        return new LongPollServer(
                "http://127.0.0.1:"
                        + server.getAddress().getPort()
                        + path,
                "test-key",
                "12345"
        );
    }
}

