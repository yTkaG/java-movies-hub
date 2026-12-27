package ru.practicum.moviehub.http;

import com.google.gson.Gson;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.moviehub.api.ErrorResponse;
import ru.practicum.moviehub.model.Movie;
import ru.practicum.moviehub.store.MoviesStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Year;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MoviesApiTest {
    private static final String BASE = "http://localhost:8080";
    private static MoviesServer server;
    private static MoviesStore store;
    private static HttpClient client;
    private static final Gson gson = new Gson();


    @BeforeAll
    static void beforeAll() {
        store = new MoviesStore();
        server = new MoviesServer(store, 8080);
        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        server.start();
        System.out.println("Сервер запущен");
    }

    @BeforeEach
    void beforeEach() {
        store.removeAll();
    }

    @AfterAll
    static void afterAll() {
        server.stop();
        System.out.println("Сервер остановлен");
    }

    @Test
    void getMovies_whenEmpty_returnsEmptyArray() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, resp.statusCode(), "GET /movies должен вернуть 200");

        String contentTypeHeaderValue =
                resp.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        List<Movie> movies = gson.fromJson(resp.body(), new ListOfMoviesTypeToken().getType());
        assertTrue(movies.isEmpty(),
                "Ожидается JSON-массив");
    }

    @Test
    void getMoviesByYear_whenEmpty_returnsEmptyArray() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year=2026"))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, resp.statusCode(), "GET /movies?year=2026 должен вернуть 200");

        String contentTypeHeaderValue =
                resp.headers().firstValue("Content-Type").orElse("");
        assertEquals("application/json; charset=UTF-8", contentTypeHeaderValue,
                "Content-Type должен содержать формат данных и кодировку");

        List<Movie> movies = gson.fromJson(resp.body(), new ListOfMoviesTypeToken().getType());
        assertTrue(movies.isEmpty(),
                "Ожидается JSON-массив");
    }

    @Test
    void addMovie_whenValid_returns201WithMovieJson() throws Exception {
        int expectedId = store.getId();
        String body = "{\"title\":\"Интерстеллар\",\"year\":2014}";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(201, resp.statusCode(), "POST /movies с валидными данными должен вернуть 201");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен быть application/json; charset=UTF-8");

        String respBody = resp.body().trim();
        assertTrue(respBody.contains("\"id\":" + expectedId),
                "Ответ должен содержать id=" + expectedId);
        assertTrue(respBody.contains("\"title\":\"Интерстеллар\""),
                "Ответ должен содержать переданный title");
        assertTrue(respBody.contains("\"year\":2014"),
                "Ответ должен содержать переданный year");
    }

    @Test
    void addMovie_whenValid_thenGetAllContainsMovie() throws Exception {
        String body = "{\"title\":\"Маяк\",\"year\":2019}";
        HttpRequest postReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> postResp =
                client.send(postReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(201, postResp.statusCode(), "POST должен вернуть 201");

        HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(getReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, resp.statusCode(), "GET /movies должен вернуть 200");

        List<Movie> movies = gson.fromJson(resp.body(), new ListOfMoviesTypeToken().getType());
        assertEquals(1, movies.size(),
                "Ожидается JSON-массив");
        assertEquals("Маяк", movies.get(0).getTitle(),
                "Добавленный фильм должен присутствовать в списке");
        assertEquals(2019, movies.get(0).getYear(),
                "Год добавленного фильма должен присутствовать в списке");
    }

    @Test
    void addMovie_whenValid_thenGetByYearReturnsMatching() throws Exception {
        String body2010 = "{\"title\":\"Начало\",\"year\":2010}";
        HttpRequest post2010 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body2010, StandardCharsets.UTF_8))
                .build();
        assertEquals(201, client.send(post2010,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        String body2014 = "{\"title\":\"Интерстеллар\",\"year\":2014}";
        HttpRequest post2014 = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body2014, StandardCharsets.UTF_8))
                .build();
        assertEquals(201, client.send(post2014,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year=2010"))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(getReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, resp.statusCode(), "GET /movies?year=2010 должен вернуть 200");

        List<Movie> movies = gson.fromJson(resp.body(), new ListOfMoviesTypeToken().getType());
        assertEquals(1, movies.size(),
                "Ожидается JSON-массив");
        assertEquals("Начало", movies.get(0).getTitle(),
                "Фильм 2010 года должен присутствовать в выдаче");
        assertTrue(movies.stream().noneMatch(m -> "Интерстеллар".equals(m.getTitle())),
                "Фильм 2014 года не должен присутствовать в выдаче за 2010");
    }

    @Test
    void addMovie_whenNoContentType_returns415() throws Exception {
        String body = "{\"title\":\"Мстители: Финал\",\"year\":2019}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(415, resp.statusCode(),
                "Без заголовка Content-Type: application/json должен вернуться 415");
    }

    @Test
    void addMovie_whenInvalidJson_returns400() throws Exception {
        String body = "{not a json}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp;
        resp = client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Некорректный JSON должен вернуть 400");
    }

    @Test
    void addMovie_whenBlankTitle_returns422() throws Exception {
        String body = "{\"title\":\"   \",\"year\":2026}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(422, resp.statusCode(),
                "Пустое/пробельное название должно вернуть 422");
    }

    @Test
    void addMovie_when101Symbols_returns422() throws Exception {
        String body = "{\"title\":\"" + "f".repeat(101) + "\",\"year\":2026}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(422, resp.statusCode(),
                "Название в 101 символ должно вернуть 422");

        ErrorResponse er = gson.fromJson(resp.body(), ErrorResponse.class);
        assertEquals(
                "\"title\" должен содержать не более 100 символов",
                er.getDetails().getFirst(),
                "details должно содержать сообщение про длину title");
    }

    @Test
    void addMovie_whenEmptyBody_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Пустое тело должно возвращать 400");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Ответ должен содержать JSON-ошибку");
    }

    @Test
    void addMovie_whenJsonNullBody_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("null", StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "JSON null должно возвращать 400");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Ответ должен содержать JSON-ошибку");
    }

    @Test
    void addMovie_whenYearTooOld_returns422() throws Exception {
        String body = "{\"title\":\"Старый фильм\",\"year\":1800}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(422, resp.statusCode(),
                "Год меньше 1888 должен вернуть 422");
    }

    @Test
    void addMovie_whenYearTooFarInFuture_returns422() throws Exception {
        String body = "{\"title\":\"Фильм из будущего\",\"year\":" + (Year.now().getValue() + 2) + "}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(422, resp.statusCode(),
                "Год больше текущего+2 должен вернуть 422");
    }

    @Test
    void addMovie_whenYearPlusOne_returns422() throws Exception {
        String body = "{\"title\":\"Фильм\",\"year\":" + (Year.now().getValue() + 1) + "}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(201, resp.statusCode(),
                "Год больше текущего+1 должен вернуть 201");
    }

    @Test
    void getMoviesByYear_whenNonNumeric_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year=abc"))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Нечисловое значение year должно вернуть 400");
    }

    @Test
    void getMoviesByYear_whenWrongParamName_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?foo=2020"))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Некорректное имя query-параметра должно вернуть 400");
    }

    @Test
    void getMoviesByYear_whenEmptyYearValue_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year="))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Пустое значение year должно вернуть 400");
    }

    @Test
    void getMoviesByYear_whenExtraParams_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies?year=2020&other=1"))
                .GET()
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Дополнительные query-параметры должны вернуть 400");
    }

    @Test
    void movies_whenUnsupportedMethod_returns405() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .PUT(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> resp =
                client.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(405, resp.statusCode(),
                "PUT /movies должен вернуть 405 (метод не поддерживается)");
    }

    @Test
    void getMovieById_whenExists_returns200WithMovieJson() throws Exception {
        int expectedId = store.getId();
        String body = "{\"title\":\"Начало\",\"year\":2010}";
        HttpRequest postReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> postResp = client.send(postReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(201, postResp.statusCode(), "POST должен вернуть 201");

        HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + expectedId))
                .GET()
                .build();
        HttpResponse<String> resp = client.send(getReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(200, resp.statusCode(), "GET /movies/{id} для существующего фильма должен вернуть 200");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен быть application/json; charset=UTF-8");

        String respBody = resp.body().trim();
        assertTrue(respBody.contains("\"id\":" + expectedId),
                "Ответ должен содержать id=" + expectedId);
        assertTrue(respBody.contains("\"title\":\"Начало\""),
                "Ответ должен содержать title фильма");
        assertTrue(respBody.contains("\"year\":2010"),
                "Ответ должен содержать year фильма");
    }

    @Test
    void getMovieById_whenNotFound_returns404WithErrorJson() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/999"))
                .GET()
                .build();
        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(404, resp.statusCode(),
                "GET /movies/999 для несуществующего фильма должен вернуть 404");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен быть application/json; charset=UTF-8");

        String respBody = resp.body().trim();
        assertTrue(respBody.contains("\"error\""),
                "Ответ должен содержать поле error");
    }

    @Test
    void getMovieById_whenNonNumericId_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/abc"))
                .GET()
                .build();
        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Нечисловой ID в пути должен вернуть 400");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен быть application/json; charset=UTF-8");
    }

    @Test
    void getMovieById_whenIdZero_returns404() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/0"))
                .GET()
                .build();
        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(404, resp.statusCode(),
                "GET /movies/0 должен вернуть 404 — фильма с таким ID нет");
    }

    @Test
    void getMovieById_afterDeletingIt_returns404() throws Exception {
        int expectedId = store.getId();
        String body = "{\"title\":\"Временный\",\"year\":2020}";
        HttpRequest postReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        assertEquals(201, client.send(postReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest deleteReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + expectedId))
                .DELETE()
                .build();
        assertEquals(204, client.send(deleteReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + expectedId))
                .GET()
                .build();
        HttpResponse<String> resp = client.send(getReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(404, resp.statusCode(),
                "После удаления GET по тому же ID должен вернуть 404");
    }

    @Test
    void deleteMovieById_whenExists_returns204AndRemovesMovie() throws Exception {
        int expectedId = store.getId();
        String body = "{\"title\":\"Маяк\",\"year\":2019}";
        HttpRequest postReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        assertEquals(201, client.send(postReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest deleteReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + expectedId))
                .DELETE()
                .build();
        HttpResponse<String> deleteResp = client.send(deleteReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(204, deleteResp.statusCode(),
                "DELETE /movies/{id} для существующего фильма должен вернуть 204");
        assertTrue(deleteResp.body().isEmpty(),
                "Ответ 204 не должен содержать тело");

        HttpRequest getAllReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();
        HttpResponse<String> getAllResp = client.send(getAllReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, getAllResp.statusCode(), "GET /movies должен вернуть 200");

        List<Movie> remaining =
                gson.fromJson(getAllResp.body(), new ListOfMoviesTypeToken().getType());
        assertTrue(remaining.isEmpty(),
                "После удаления единственного фильма список должен быть пуст");
    }

    @Test
    void deleteMovieById_whenExists_doesNotRemoveOtherMovies() throws Exception {
        int firstId = store.getId();
        String firstBody = "{\"title\":\"Первый\",\"year\":2010}";
        HttpRequest postFirst = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(firstBody, StandardCharsets.UTF_8))
                .build();
        assertEquals(201, client.send(postFirst,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        int secondId = store.getId();
        String secondBody = "{\"title\":\"Второй\",\"year\":2011}";
        HttpRequest postSecond = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(secondBody, StandardCharsets.UTF_8))
                .build();
        assertEquals(201, client.send(postSecond,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest deleteReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + firstId))
                .DELETE()
                .build();
        assertEquals(204, client.send(deleteReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest getAllReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .GET()
                .build();
        HttpResponse<String> getAllResp = client.send(getAllReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        assertEquals(200, getAllResp.statusCode(), "GET /movies должен вернуть 200");

        List<Movie> remaining =
                gson.fromJson(getAllResp.body(), new ListOfMoviesTypeToken().getType());
        assertEquals(1, remaining.size(),
                "После удаления первого фильма должен остаться ровно один фильм");
        assertEquals("Второй",  remaining.get(0).getTitle(),
                "Ответ должен содержать данные второго фильма");
    }

    @Test
    void deleteMovieById_whenNotFound_returns404WithErrorJson() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/999"))
                .DELETE()
                .build();
        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(404, resp.statusCode(),
                "DELETE /movies/999 для несуществующего фильма должен вернуть 404");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен быть application/json; charset=UTF-8");

        String respBody = resp.body().trim();
        assertTrue(respBody.contains("\"error\""),
                "Ответ должен содержать поле error");
    }

    @Test
    void deleteMovieById_whenNonNumericId_returns400() throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/abc"))
                .DELETE()
                .build();
        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "Нечисловой ID в DELETE-запросе должен вернуть 400");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Content-Type должен быть application/json; charset=UTF-8");
    }

    @Test
    void deleteMovieById_whenCalledTwice_secondReturns404() throws Exception {
        int expectedId = store.getId();
        String body = "{\"title\":\"Одноразовый\",\"year\":2021}";
        HttpRequest postReq = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        assertEquals(201, client.send(postReq,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest deleteFirst = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + expectedId))
                .DELETE()
                .build();
        assertEquals(204, client.send(deleteFirst,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).statusCode());

        HttpRequest deleteSecond = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies/" + expectedId))
                .DELETE()
                .build();
        HttpResponse<String> secondResp = client.send(deleteSecond,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(404, secondResp.statusCode(),
                "Повторное удаление того же фильма должно вернуть 404");
    }

    @Test
    void addMovie_whenUnquotedJson_returns400() throws Exception {
        // Нестандартный JSON (одинарные кавычки, ключи без кавычек) не должен приниматься.
        String body = "{title:'Фильм',year:2000}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(400, resp.statusCode(),
                "JSON ({title:'...',year:2000}) должен возвращать 400");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Ответ должен содержать JSON-ошибку");
    }

    @Test
    void addMovie_whenDecimalYear_returns422() throws Exception {
        String body = "{\"title\":\"Фильм\",\"year\":2000.5}";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE + "/movies"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> resp = client.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        assertEquals(422, resp.statusCode(),
                "Дробный год должен возвращать 422");
        assertEquals("application/json; charset=UTF-8",
                resp.headers().firstValue("Content-Type").orElse(""),
                "Ответ должен содержать JSON-ошибку");
    }
}