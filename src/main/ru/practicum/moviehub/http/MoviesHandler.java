package ru.practicum.moviehub.http;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.List;
import java.util.Set;

public class MoviesHandler extends BaseHttpHandler {
    private final MoviesStore store;

    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    private static final TypeAdapter<JsonElement> JSON_ELEMENT_ADAPTER =
            new Gson().getAdapter(JsonElement.class);

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        String query = ex.getRequestURI().getQuery();
        String[] splitStrings = path.split("/");

        if (splitStrings.length < 2 || !"movies".equals(splitStrings[1])) {
            sendError(ex, 404, "Путь не найден", List.of("Ожидается путь /movies"));
            return;
        }

        if (splitStrings.length == 2) {
            switch (method) {
                case "GET": {
                    if (query == null || query.isEmpty()) {
                        sendJson(ex, 200, gson.toJson(store.getAll()));
                    } else {
                        getByYear(ex, query);
                    }
                    break;
                }
                case "POST": {
                    addMovie(ex);
                    break;
                }
                default: {
                    sendError(ex, 405, "Метод не поддерживается для этого URL",
                            List.of("Ожидается метод GET", "Ожидается метод POST"));
                }
            }
        } else if (splitStrings.length == 3) {
            int id;

            try {
                id = Integer.parseInt(splitStrings[2]);
            } catch (NumberFormatException e) {
                sendError(ex, 400, "Некорректный ID", List.of("ID должно быть целым числом"));
                return;
            }

            switch (method) {
                case "GET": {
                    getById(ex, id);
                    break;
                }
                case "DELETE": {
                    deleteById(ex, id);
                    break;
                }
                default: {
                    sendError(ex, 405, "Метод не поддерживается для этого URL",
                            List.of("Ожидается метод GET", "Ожидается метод DELETE"));
                }
            }

        } else {
            sendError(ex, 404, "Путь не найден", List.of("Ожидается путь /movies/{id}"));
        }
    }

    private void getByYear(HttpExchange ex, String query) throws IOException {
        int year;

        String[] parts = query.split("=", 2);
        if (parts.length != 2 || !"year".equals(parts[0]) || parts[1].isEmpty() || parts[1].contains("&")) {
            sendError(ex, 400, "Некорректный query-параметр",
                    List.of("Ожидается строка вида year=YYYY без дополнительных параметров"));
            return;
        }

        try {
            year = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            sendError(ex, 400, "Некорректный параметр year", List.of("Год должен быть целым числом"));
            return;
        }

        sendJson(ex, 200, gson.toJson(store.findByYear(year)));
    }

    private void addMovie(HttpExchange ex) throws IOException {
        String contentType = ex.getRequestHeaders().getFirst("Content-Type");

        if (contentType == null) {
            sendError(ex, 415, "Unsupported Media Type",
                    List.of("В заголовке ожидается Content-Type application/json"));
            return;
        }

        String type = contentType.split(";", 2)[0].trim();

        if (!"application/json".equalsIgnoreCase(type)) {
            sendError(ex, 415, "Unsupported Media Type",
                    List.of("В заголовке ожидается Content-Type application/json"));
            return;
        }

        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        JsonElement jsonElement;
        try {
            jsonElement = parseStrictJson(body);
        } catch (JsonParseException | IOException e) {
            sendError(ex, 400, "Некорректный JSON",
                    List.of("Тело запроса должно содержать корректный JSON"));
            return;
        }

        if (!jsonElement.isJsonObject() || jsonElement.isJsonNull()) {
            sendError(ex, 400, "Некорректный JSON",
                    List.of("Тело запроса должно содержать корректный JSON"));
            return;
        }

        if (isBodyValid(jsonElement)) {
            sendError(ex, 422, "Ошибка валидации",
                    List.of("Тело запроса должно быть JSON-объектом с полями \"title\" (строка) и \"year\" (число)"));
            return;
        }

        Movie movie;

        try {
            movie = gson.fromJson(body, Movie.class);
        } catch (Exception e) {
            movie = null;
        }

        if (movie == null) {
            sendError(ex, 400, "Некорректный JSON",
                    List.of("Тело запроса должно содержать корректный JSON"));
            return;
        }

        String title = movie.getTitle();
        int maxYear = Year.now().getValue() + 1;

        if (title == null || title.isBlank()) {
            sendError(ex, 422, "Ошибка валидации",
                    List.of("\"title\" не должен быть пустым"));
            return;
        }

        if (title.length() > 100) {
            sendError(ex, 422, "Ошибка валидации",
                    List.of("\"title\" должен содержать не более 100 символов"));
            return;
        }

        if (movie.getYear() < 1888 || movie.getYear() > maxYear) {
            sendError(ex, 422, "Ошибка валидации",
                    List.of("\"year\" должен быть между 1888 и " + maxYear));
            return;
        }

        store.add(new Movie(store.getId(), movie.getTitle(), movie.getYear()));
        sendJson(ex, 201, gson.toJson(store.findById(store.getId() - 1)));
    }

    private void getById(HttpExchange ex, int id) throws IOException {
        Movie movie = store.findById(id);

        if (movie == null) {
            sendError(ex, 404, "Фильм не найден", List.of("Фильма под данным ID нет"));
            return;
        }
        sendJson(ex, 200, gson.toJson(movie));
    }

    private void deleteById(HttpExchange ex, int id) throws IOException {
        if (store.remove(id)) {
            sendNoContent(ex);
        } else {
            sendError(ex, 404, "Фильм не найден", List.of("Фильма под данным ID нет"));
        }
    }

    private boolean isBodyValid(JsonElement jsonElement) {
        Set<String> allowed = Set.of("title", "year");

        JsonObject jsonObject = jsonElement.getAsJsonObject();

        if (!jsonObject.keySet().equals(allowed)) {
            return true;
        }

        JsonElement title = jsonObject.get("title");
        if (title == null || !title.isJsonPrimitive() || !title.getAsJsonPrimitive().isString()) {
            return true;
        }

        JsonElement year = jsonObject.get("year");
        if (year == null || !year.isJsonPrimitive() || !year.getAsJsonPrimitive().isNumber()) {
            return true;
        }

        try {
            Integer.parseInt(year.getAsJsonPrimitive().getAsString());
        } catch (NumberFormatException e) {
            return true;
        }
        return false;
    }

    private static JsonElement parseStrictJson(String body) throws IOException {
        JsonReader reader = new JsonReader(new StringReader(body));
        reader.setLenient(false);
        JsonElement element = JSON_ELEMENT_ADAPTER.read(reader);
        if (reader.peek() != JsonToken.END_DOCUMENT) {
            throw new JsonSyntaxException("");
        }
        return element;
    }
}