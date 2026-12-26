package ru.practicum.moviehub.http;

import com.google.gson.JsonSyntaxException;
import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.List;
import java.util.Optional;

public class MoviesHandler extends BaseHttpHandler {
    private final MoviesStore store;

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
            sendError(ex, 404, "Путь не найден",
                    List.of("Ожидается путь /movies", "Ожидается путь /movies/{id}"));
            return;
        }

        if (splitStrings.length == 2) {
            switch (method) {
                case "GET":{
                    if (query == null || query.isEmpty()) {
                        sendJson(ex, 200, gson.toJson(store.getAll()));
                    }
                    getByYear(ex, query);
                    break;
                }
                case "POST":{
                    addMovie(ex);
                    break;
                }
                default: {
                    sendError(ex, 501, "Метод не поддерживается для этого URL",
                            List.of("Ожидается метод GET", "Ожидается метод POST"));
                }
            }
        } else if (splitStrings.length == 3) {
            if (splitStrings[2].isEmpty() || splitStrings[2].isBlank()) {
                sendError(ex, 400, "Некорректный ID",
                        List.of("В пути ожидается ID фильма", "ID должно быть целым числом"));
                return;
            }

            int id;

            try {
                id = Integer.parseInt(splitStrings[2]);
            } catch (NumberFormatException e) {
                sendError(ex, 400, "Некорректный ID",
                        List.of("В пути ожидается ID фильма", "ID должно быть целым числом"));
                return;
            }

            switch (method) {
                case "GET":{
                    getById(ex, id);
                    break;
                }
                case "DELETE":{
                    deleteById(ex, id);
                    break;
                }
                default: {
                    sendError(ex, 501, "Метод не поддерживается для этого URL",
                            List.of("Ожидается метод GET", "Ожидается метод DELETE"));
                }
            }

        } else {
            sendError(ex, 404, "Путь не найден",
                    List.of("Ожидается путь /movies", "Ожидается путь /movies/{id}"));
        }
    }

    private void getByYear(HttpExchange ex, String query) throws IOException {
        int year;

        String[] parts = query.split("=", 2);
        if (!"year".equals(parts[0]) || parts[1].isEmpty() || parts[1].contains("&")) {
            sendError(ex, 400, "Некорректный query-параметр",
                    List.of("Ожидается строка вида year=YYYY без дополнительных параметров"));
            return;
        }

        try {
            year = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            sendError(ex, 400, "Некорректный параметр year",
                    List.of("Год должен быть целым числом"));
            return;
        }

        sendJson(ex, 200, gson.toJson(store.findByYear(year)));
    }

    private void addMovie(HttpExchange ex) throws IOException {
        String contentType = ex.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase().contains("application/json")) {
            sendError(ex, 415, "Unsupported Media Type",
                    List.of("В заголовке ожидается Content-Type application/json"));
            return;
        }

        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        Movie movie;
        try {
            movie = gson.fromJson(body, Movie.class);
        } catch (JsonSyntaxException e) {
            sendError(ex, 400, "Некорректный JSON");
            return;
        }

        String title = movie.getTitle();
        int maxYear = Year.now().getValue();

        if (title == null || title.isBlank() || title.length() > 100
                || movie.getYear() < 1888 || movie.getYear() > maxYear) {
            sendError(ex, 422, "Ошибка валидации",
                    List.of("название не должно быть пустым", "название не должно превышать 100 символов",
                            "год должен быть между 1888 и " + maxYear));
            return;
        }

        movie = new Movie(store.getId(), movie.getTitle(), movie.getYear());

        store.add(movie);
        sendJson(ex, 201, gson.toJson(movie));
    }

    private void getById(HttpExchange ex, int id) throws IOException {
        Movie movie = store.findById(id);

        if (movie == null) {
            sendError(ex, 404, "Фильм не найден",
                    List.of("Фильма под данным ID нет", "Список фильмов может быть пуст"));
            return;
        }
        sendJson(ex, 200, gson.toJson(movie));
    }

    private void deleteById(HttpExchange ex, int id) throws IOException {
        if (store.remove(id)) {
            sendNoContent(ex);
        } else {
            sendError(ex, 404, "Фильм не найден",
                    List.of("Фильма под данным ID нет", "Список фильмов может быть пуст"));
        }
    }
}
