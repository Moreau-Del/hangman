
package org.hangman.vk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class VkApiClient {

    private static final int LONG_POLL_VERSION = 3;
    private static final int LONG_POLL_WAIT = 25;
    private static final int LONG_POLL_MODE = 2;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiBaseUrl;

    private final String accessToken;
    private final long groupId;
    private final String apiVersion;

    public VkApiClient(
            String accessToken,
            long groupId,
            String apiVersion
    ) {
        this(
                accessToken,
                groupId,
                apiVersion,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                "https://api.vk.com/method/"
        );
    }

    VkApiClient(
            String accessToken,
            long groupId,
            String apiVersion,
            HttpClient httpClient,
            String apiBaseUrl
    ) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalArgumentException("Токен не может быть пустым");
        }

        if (groupId <= 0) {
            throw new IllegalArgumentException(
                    "ID сообщества должен быть положительным"
            );
        }

        if (apiVersion == null || apiVersion.isBlank()) {
            throw new IllegalArgumentException(
                    "Версия API не может быть пустой"
            );
        }

        if (httpClient == null) {
            throw new IllegalArgumentException(
                    "HTTP-клиент не может быть null"
            );
        }

        if (apiBaseUrl == null || apiBaseUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "Адрес API не может быть пустым"
            );
        }

        this.accessToken = accessToken;
        this.groupId = groupId;
        this.apiVersion = apiVersion;
        this.httpClient = httpClient;
        this.apiBaseUrl = apiBaseUrl;
        this.objectMapper = new ObjectMapper();
    }

    // Получение параметров Long Poll
    public LongPollServer getLongPollServer()
            throws IOException, InterruptedException {

        String response = executeApiRequest(
                "groups.getLongPollServer",
                "group_id=" + groupId
        );

        JsonNode data = objectMapper.readTree(response)
                .path("response");

        String server = data.path("server").asText();
        String key = data.path("key").asText();
        String ts = data.path("ts").asText();

        if (server.isBlank() || key.isBlank() || ts.isBlank()) {
            throw new IOException(
                    "VK вернул неполные параметры Long Poll"
            );
        }

        return new LongPollServer(server, key, ts);
    }

    // Получение обновлений
    public LongPollResponse getUpdates(
            LongPollServer server,
            String ts
    ) throws IOException, InterruptedException {

        if (server == null) {
            throw new IllegalArgumentException(
                    "Параметры Long Poll не могут быть null"
            );
        }

        if (ts == null || ts.isBlank()) {
            throw new IllegalArgumentException(
                    "Параметр ts не может быть пустым"
            );
        }

        String url = server.getServer()
                + "?act=a_check"
                + "&key=" + encode(server.getKey())
                + "&ts=" + encode(ts)
                + "&wait=" + LONG_POLL_WAIT
                + "&mode=" + LONG_POLL_MODE
                + "&version=" + LONG_POLL_VERSION;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(40))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Ошибка Long Poll HTTP: " + response.statusCode()
            );
        }


        JsonNode root = objectMapper.readTree(response.body());

        // Проверка наличия ts
        JsonNode tsNode = root.get("ts");

        if (tsNode == null || !tsNode.isTextual()
                || tsNode.asText().isBlank()) {
            throw new IOException(
                    "Ответ Long Poll не содержит корректный ts"
            );
        }

        String newTs = tsNode.asText();

        // Проверка наличия updates и его тип
        JsonNode updatesNode = root.get("updates");

        if (updatesNode == null || !updatesNode.isArray()) {
            throw new IOException(
                    "Ответ Long Poll не содержит корректный массив updates"
            );
        }

        // Получает код ошибки Long Poll, если он присутствует
        Integer failed = root.has("failed")
                ? root.path("failed").asInt()
                : null;

        List<LongPollUpdate> updates = new ArrayList<>();

        for (JsonNode update : updatesNode) {
            updates.add(new LongPollUpdate(
                    update.path("type").asText(),
                    update.path("object")
            ));
        }

        return new LongPollResponse(
                newTs,
                updates,
                failed
        );
    }

    // Отправка сообщения
    public void sendMessage(long peerId, String message)
            throws IOException, InterruptedException {

        if (peerId <= 0) {
            throw new IllegalArgumentException(
                    "ID получателя должен быть положительным"
            );
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Сообщение не может быть пустым"
            );
        }

        String parameters =
                "peer_id=" + peerId
                        + "&message=" + encode(message)
                        + "&random_id=" + ThreadLocalRandom.current().nextInt();

        executeApiRequest("messages.send", parameters);
    }

    // Выполнение обычного запроса VK API
    private String executeApiRequest(
            String method,
            String parameters
    ) throws IOException, InterruptedException {

        String body = parameters
                + "&access_token=" + encode(accessToken)
                + "&v=" + encode(apiVersion);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiBaseUrl + method))
                .timeout(Duration.ofSeconds(30))
                .header(
                        "Content-Type",
                        "application/x-www-form-urlencoded"
                )
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new IOException(
                    "Ошибка VK API HTTP: " + response.statusCode()
            );
        }

        JsonNode root = objectMapper.readTree(response.body());

        if (root.has("error")) {
            throw new IOException(
                    "Ошибка VK API: "
                            + root.path("error").path("error_msg").asText()
            );
        }

        return response.body();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}

