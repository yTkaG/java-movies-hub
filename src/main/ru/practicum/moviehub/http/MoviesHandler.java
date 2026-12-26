package ru.practicum.moviehub.http;

import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.List;

public class MoviesHandler extends BaseHttpHandler {
    private final MoviesStore store;

    protected static final List<String> PATH_NOT_FOUND = List.of(
            "Ожидается путь /movies",
            "Ожидается путь /movies/{id}",
            "Фильма под данным ID нет",
            "Список фильмов может быть пуст");

    protected static final List<String> INVALID_METHOD = List.of(
            "Ожидается метод GET",
            "Ожидается метод POST",
            "Ожидается метод DELETE");

    protected static final List<String> BAD_REQUEST = List.of(
            "В пути ожидается ID фильма",
            "ID должно быть целым числом",
            "Ожидается строка вида year=YYYY без дополнительных параметров",
            "Год должен быть целым числом",
            "Тело запроса должно содержать корректный JSON");

    protected static final List<String> UNSUPPORTED_MEDIA_TYPE = List.of(
            "В заголовке ожидается Content-Type application/json");

    protected static final List<String> VALIDATION_ERROR = List.of(
            "название не должно быть пустым",
            "название не должно превышать 100 символов",
            "год должен быть между 1888 и %d");


    public MoviesHandler(MoviesStore store) {
        this.store = store;
    }

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        String query = ex.getRequestURI().getQuery();
        String[] splitStrings = path.split("/");

        if (splitStrings.length < 2 || !"movies".equals(splitStrings[1])) {
            sendError(ex, 404, "Путь не найден", PATH_NOT_FOUND);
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
                    sendError(ex, 501, "Метод не поддерживается для этого URL", INVALID_METHOD);
                }
            }
        } else if (splitStrings.length == 3) {
            int id;

            try {
                id = Integer.parseInt(splitStrings[2]);
            } catch (NumberFormatException e) {
                sendError(ex, 400, "Некорректный ID", BAD_REQUEST);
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
                    sendError(ex, 501, "Метод не поддерживается для этого URL", INVALID_METHOD);
                }
            }

        } else {
            sendError(ex, 404, "Путь не найден", PATH_NOT_FOUND);
        }
    }

    private void getByYear(HttpExchange ex, String query) throws IOException {
        int year;

        String[] parts = query.split("=", 2);
        if (!"year".equals(parts[0]) || parts[1].isEmpty() || parts[1].contains("&")) {
            sendError(ex, 400, "Некорректный query-параметр", BAD_REQUEST);
            return;
        }

        try {
            year = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            sendError(ex, 400, "Некорректный параметр year", BAD_REQUEST);
            return;
        }

        sendJson(ex, 200, gson.toJson(store.findByYear(year)));
    }

    private void addMovie(HttpExchange ex) throws IOException {
        String contentType = ex.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase().contains("application/json")) {
            sendError(ex, 415, "Unsupported Media Type", UNSUPPORTED_MEDIA_TYPE);
            return;
        }

        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        Movie movie;
        try {
            movie = gson.fromJson(body, Movie.class);
        } catch (JsonSyntaxException e) {
            sendError(ex, 400, "Некорректный JSON", BAD_REQUEST);
            return;
        }

        String title = movie.getTitle();
        int maxYear = Year.now().getValue();

        if (title == null || title.isBlank() || title.length() > 100
                || movie.getYear() < 1888 || movie.getYear() > maxYear) {
            sendError(ex, 422, "Ошибка валидации", VALIDATION_ERROR);
            return;
        }

        store.add(new Movie(store.getId(), movie.getTitle(), movie.getYear()));
        sendJson(ex, 201, gson.toJson(store.findById(store.getId() - 1)));
    }

    private void getById(HttpExchange ex, int id) throws IOException {
        Movie movie = store.findById(id);

        if (movie == null) {
            sendError(ex, 404, "Фильм не найден", PATH_NOT_FOUND);
            return;
        }
        sendJson(ex, 200, gson.toJson(movie));
    }

    private void deleteById(HttpExchange ex, int id) throws IOException {
        if (store.remove(id)) {
            sendNoContent(ex);
        } else {
            sendError(ex, 404, "Фильм не найден", PATH_NOT_FOUND);
        }
    }
}
