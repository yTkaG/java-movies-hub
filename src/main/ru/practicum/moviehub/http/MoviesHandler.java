package ru.practicum.moviehub.http;

import com.sun.net.httpserver.HttpExchange;
import ru.practicum.moviehub.store.MoviesStore;

import java.io.IOException;
import java.util.List;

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

                    break;
                }
                case "POST":{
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
                    break;
                }
                case "DELETE":{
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
}
