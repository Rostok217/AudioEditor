package com.plusqk.audioeditor.client.net;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.plusqk.audioeditor.client.config.AppConfig;

import java.io.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;

public class ApiClient {

    private static ApiClient INSTANCE;

    private final String base;
    private final HttpClient http;
    private final ObjectMapper mapper;

    private ApiClient() {
        AppConfig config = AppConfig.get();
        String url = config.getServerUrl();
        this.base = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;

        this.mapper = config.getObjectMapper();

        this.http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    public static synchronized ApiClient getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new ApiClient();
        }
        return INSTANCE;
    }

    private HttpResponse<String> safeSend(HttpRequest req) throws IOException, InterruptedException {
        HttpResponse<String> res;
        try {
            res = http.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (java.net.ConnectException e) {
            throw new RuntimeException("Сервер недоступний за адресою: " + base +
                    "\nПереконайся, що Spring Boot запущено (порт 8080).", e);
        }

        if (res.statusCode() >= 400) {
            String msg = "Error " + res.statusCode();
            try {
                ClientApiError apiError = mapper.readValue(res.body(), ClientApiError.class);
                if (apiError.message() != null) {
                    msg = apiError.message();
                }
            } catch (Exception e) {
                if (res.body() != null && !res.body().isBlank()) {
                    msg = res.body();
                }
            }
            throw new ApiException(res.statusCode(), msg);
        }
        return res;
    }

    public String postJson(String path, Object body) throws Exception {
        String json = mapper.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return safeSend(req).body();
    }

    public void putJson(String path, Object body) throws Exception {
        String json = mapper.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        safeSend(req).body();
    }

    public String get(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path))
                .GET()
                .build();
        return safeSend(req).body();
    }

    public String postMultipart(String path, Map<String, String> params, File file) throws Exception {
        String boundary = "===" + System.currentTimeMillis() + "===";
        var byteStream = new ByteArrayOutputStream();
        var writer = new PrintWriter(new OutputStreamWriter(byteStream, StandardCharsets.UTF_8), true);
        String LINE_FEED = "\r\n";

        for (var entry : params.entrySet()) {
            writer.append("--").append(boundary).append(LINE_FEED);
            writer.append("Content-Disposition: form-data; name=\"").append(entry.getKey()).append("\"").append(LINE_FEED);
            writer.append("Content-Type: text/plain; charset=UTF-8").append(LINE_FEED);
            writer.append(LINE_FEED).append(entry.getValue()).append(LINE_FEED);
            writer.flush();
        }

        writer.append("--").append(boundary).append(LINE_FEED);
        writer.append("Content-Disposition: form-data; name=\"file\"; filename=\"")
                .append(file.getName()).append("\"").append(LINE_FEED);
        writer.append("Content-Type: ").append(Files.probeContentType(file.toPath()))
                .append(LINE_FEED);
        writer.append(LINE_FEED);
        writer.flush();

        Files.copy(file.toPath(), byteStream);
        byteStream.flush();
        writer.append(LINE_FEED).flush();
        writer.append("--").append(boundary).append("--").append(LINE_FEED);
        writer.close();

        HttpRequest request = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(byteStream.toByteArray()))
                .build();

        return safeSend(request).body();
    }

    public String delete(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path))
                .DELETE()
                .build();
        return safeSend(req).body();
    }

    public void put(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(base + path))
                .PUT(HttpRequest.BodyPublishers.noBody())
                .build();
        safeSend(req).body();
    }

    public void downloadFile(String path, File destination) throws Exception {
        String[] parts = path.split("/");
        StringBuilder encodedPath = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                String encodedPart = URLEncoder.encode(part, StandardCharsets.UTF_8).replace("+", "%20");
                encodedPath.append("/").append(encodedPart);
            }
        }
        String finalPath = encodedPath.toString();
        if (!path.startsWith("/") && finalPath.startsWith("/")) finalPath = finalPath.substring(1);

        HttpRequest req = HttpRequest.newBuilder(URI.create(base + finalPath)).GET().build();
        HttpResponse<InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());

        if (res.statusCode() >= 400) {
            String errorBody = "";
            try (InputStream in = res.body()) {
                errorBody = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (Exception ignore) {}

            throw new RuntimeException("Download failed: " + res.statusCode() + " Details: " + errorBody);
        }

        try (InputStream in = res.body();
             FileOutputStream out = new FileOutputStream(destination)) {
            in.transferTo(out);
        }
    }

}