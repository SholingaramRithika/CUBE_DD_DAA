package com.cubeverse.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.session.SessionManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Starts the real HTTP server on an ephemeral port and exercises the endpoints end to end. */
class ApiIntegrationTest {

    private static CubeverseServer server;
    private static String base;
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    @BeforeAll
    static void start() throws Exception {
        server = new CubeverseServer(0, SessionManager.withDefaults());
        server.start();
        base = "http://127.0.0.1:" + server.port() + "/api";
    }

    @AfterAll
    static void stop() {
        server.close();
    }

    private static HttpResponse<String> get(String path) throws Exception {
        return CLIENT.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static HttpResponse<String> post(String path, String body) throws Exception {
        return CLIENT.send(HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static String sessionFor(String puzzleId) throws Exception {
        HttpResponse<String> r = post("/game/new", "{\"puzzleId\":\"" + puzzleId + "\"}");
        assertEquals(200, r.statusCode(), r.body());
        return (String) ((Map<?, ?>) Json.parse(r.body())).get("sessionId");
    }

    @Test
    void healthAndPuzzleListAreAvailable() throws Exception {
        assertEquals(200, get("/health").statusCode());
        String puzzles = get("/puzzles").body();
        assertTrue(puzzles.contains("\"easy-1\""));
        assertTrue(puzzles.contains("\"expert-2\""));
    }

    @Test
    void solvingEasyPuzzleOverHttpCompletesAndScores() throws Exception {
        String sid = sessionFor("easy-1");
        String solution = "SENENE";
        String last = null;
        for (char c : solution.toCharArray()) {
            String dir = switch (c) {
                case 'N' -> "NORTH";
                case 'S' -> "SOUTH";
                case 'E' -> "EAST";
                default -> "WEST";
            };
            HttpResponse<String> r = post("/game/move", "{\"sessionId\":\"" + sid + "\",\"direction\":\"" + dir + "\"}");
            assertEquals(200, r.statusCode(), r.body());
            last = r.body();
        }
        Map<?, ?> state = (Map<?, ?>) ((Map<?, ?>) Json.parse(last)).get("state");
        assertEquals(Boolean.TRUE, state.get("solved"));
        assertEquals(6L, state.get("moves"));
        Map<?, ?> score = (Map<?, ?>) state.get("score");
        assertEquals(220L, score.get("total"));
        assertEquals(Boolean.TRUE, score.get("completed"));
    }

    @Test
    void moveAfterCompletionIsRejectedWith409() throws Exception {
        String sid = sessionFor("easy-1");
        for (String d : new String[]{"SOUTH", "EAST", "NORTH", "EAST", "NORTH", "EAST"}) {
            post("/game/move", "{\"sessionId\":\"" + sid + "\",\"direction\":\"" + d + "\"}");
        }
        HttpResponse<String> r = post("/game/move", "{\"sessionId\":\"" + sid + "\",\"direction\":\"SOUTH\"}");
        assertEquals(409, r.statusCode());
        assertTrue(r.body().contains("\"COMPLETED\""));
    }

    @Test
    void edgeMoveReturnsMovedFalseWithoutChangingState() throws Exception {
        String sid = sessionFor("easy-1"); // starts at row 1, col 0
        HttpResponse<String> r = post("/game/move", "{\"sessionId\":\"" + sid + "\",\"direction\":\"WEST\"}");
        assertEquals(200, r.statusCode());
        assertTrue(r.body().contains("\"moved\":false"));
        assertTrue(r.body().contains("\"reason\":\"EDGE\""));
    }

    @Test
    void undoRestartPauseAndHintFlow() throws Exception {
        String sid = sessionFor("easy-1");
        assertEquals(200, post("/game/move", "{\"sessionId\":\"" + sid + "\",\"direction\":\"SOUTH\"}").statusCode());
        assertEquals(200, post("/game/undo", "{\"sessionId\":\"" + sid + "\"}").statusCode());
        assertEquals(409, post("/game/undo", "{\"sessionId\":\"" + sid + "\"}").statusCode());

        HttpResponse<String> hint = post("/game/hint", "{\"sessionId\":\"" + sid + "\"}");
        assertTrue(hint.body().contains("\"direction\":\"SOUTH\""));

        assertEquals(200, post("/game/pause", "{\"sessionId\":\"" + sid + "\",\"paused\":true}").statusCode());
        assertEquals(409, post("/game/move", "{\"sessionId\":\"" + sid + "\",\"direction\":\"SOUTH\"}").statusCode());
        assertEquals(200, post("/game/pause", "{\"sessionId\":\"" + sid + "\",\"paused\":false}").statusCode());

        assertEquals(200, post("/game/restart", "{\"sessionId\":\"" + sid + "\"}").statusCode());
    }

    @Test
    void badInputsGiveClearErrors() throws Exception {
        assertEquals(404, post("/game/new", "{\"puzzleId\":\"nope\"}").statusCode());
        assertEquals(400, post("/game/new", "not json").statusCode());
        assertEquals(400, post("/game/new", "{}").statusCode());
        String sid = sessionFor("easy-1");
        assertEquals(400, post("/game/move", "{\"sessionId\":\"" + sid + "\",\"direction\":\"UP\"}").statusCode());
        assertEquals(404, get("/game/state?sessionId=missing").statusCode());
        assertEquals(404, get("/unknown").statusCode());
    }
}
