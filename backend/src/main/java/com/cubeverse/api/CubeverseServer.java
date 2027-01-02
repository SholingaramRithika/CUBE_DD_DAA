package com.cubeverse.api;

import static com.cubeverse.api.Json.object;

import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.puzzles.PuzzleLibrary;
import com.cubeverse.session.GameRuleException;
import com.cubeverse.session.GameSession;
import com.cubeverse.session.SessionManager;
import com.cubeverse.solver.SearchLimits;
import com.cubeverse.solver.SolverJobs;
import com.cubeverse.solver.Solvers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * REST API. Binds to 127.0.0.1 only, since this is a local single-user backend.
 *
 * Phase 1 (game):
 *   GET  /api/health, GET /api/puzzles
 *   POST /api/game/new, GET /api/game/state, POST /api/game/move, /undo, /restart, /hint, /pause
 *
 * Algorithms (Review 1):
 *   GET  /api/solver/algorithms            implemented Review 1 algorithms (Backtracking, Branch and Bound, BFS)
 *   POST /api/solver/run                   {puzzleId, algorithm, maxStates?, maxMillis?, maxDepth?} -> job (RUNNING)
 *   GET  /api/solver/trace/{jobId}         job state; full trace and result when DONE
 *   POST /api/solver/cancel/{jobId}        request cancellation
 *   POST /api/solver/compare               {puzzleId, maxStates?, maxMillis?, maxDepth?} -> comparison job
 */
public final class CubeverseServer implements AutoCloseable {

    private final HttpServer http;
    private final SessionManager sessions;
    private final SolverJobs jobs = new SolverJobs();

    public CubeverseServer(int port, SessionManager sessions) throws IOException {
        this.sessions = sessions;
        this.http = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        this.http.createContext("/api", this::handle);
        this.http.setExecutor(Executors.newFixedThreadPool(8));
    }

    public int port() {
        return http.getAddress().getPort();
    }

    public void start() {
        http.start();
    }

    @Override
    public void close() {
        http.stop(0);
        jobs.shutdown();
    }

    private void handle(HttpExchange ex) throws IOException {
        try {
            addCors(ex);
            if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
                send(ex, 204, "");
                return;
            }
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Object result = route(ex.getRequestMethod().toUpperCase(), ex.getRequestURI().getPath(),
                    ex.getRequestURI().getRawQuery(), body);
            send(ex, 200, Json.stringify(result));
        } catch (ApiException e) {
            send(ex, e.status(), Json.stringify(error(e.code(), e.getMessage())));
        } catch (GameRuleException e) {
            int status = switch (e.code()) {
                case SESSION_NOT_FOUND, PUZZLE_NOT_FOUND -> 404;
                default -> 409;
            };
            send(ex, status, Json.stringify(error(e.code().name(), e.getMessage())));
        } catch (IllegalArgumentException e) {
            send(ex, 400, Json.stringify(error("BAD_REQUEST", e.getMessage())));
        } catch (RuntimeException e) {
            send(ex, 500, Json.stringify(error("INTERNAL", "unexpected server error: " + e)));
        } finally {
            ex.close();
        }
    }

    Object route(String method, String path, String rawQuery, String body) {
        if (path.startsWith("/api/solver/")) {
            return solverRoute(method, path, body);
        }
        switch (method + " " + path) {
            case "GET /api/health":
                return object("status", "ok", "name", "CUBEVERSE", "phase", 1);
            case "GET /api/puzzles": {
                List<Object> list = new ArrayList<>();
                for (PuzzleDefinition p : PuzzleLibrary.all()) list.add(GameJson.puzzleSummary(p));
                return object("puzzles", list);
            }
            case "POST /api/game/new": {
                Map<String, Object> b = requireBody(body);
                String puzzleId = requireString(b, "puzzleId");
                PuzzleDefinition puzzle = PuzzleLibrary.find(puzzleId).orElseThrow(() ->
                        new GameRuleException(GameRuleException.Code.PUZZLE_NOT_FOUND, "unknown puzzle: " + puzzleId));
                return GameJson.session(sessions.create(puzzle));
            }
            case "GET /api/game/state":
                return GameJson.session(sessions.get(queryParam(rawQuery, "sessionId")));
            case "POST /api/game/move": {
                Map<String, Object> b = requireBody(body);
                GameSession s = sessions.get(requireString(b, "sessionId"));
                Direction d = Direction.parse(requireString(b, "direction"));
                GameSession.MoveResult r = s.move(d);
                return object("moved", r.moved(), "reason", r.reason(), "state", GameJson.session(s));
            }
            case "POST /api/game/undo": {
                GameSession s = sessions.get(requireString(requireBody(body), "sessionId"));
                s.undo();
                return GameJson.session(s);
            }
            case "POST /api/game/restart": {
                GameSession s = sessions.get(requireString(requireBody(body), "sessionId"));
                s.restart();
                return GameJson.session(s);
            }
            case "POST /api/game/hint": {
                GameSession s = sessions.get(requireString(requireBody(body), "sessionId"));
                GameSession.HintResult h = s.hint();
                return object("direction", h.direction().name(), "hintsUsed", h.hintsUsed(), "state", GameJson.session(s));
            }
            case "POST /api/game/pause": {
                Map<String, Object> b = requireBody(body);
                GameSession s = sessions.get(requireString(b, "sessionId"));
                Object flag = b.get("paused");
                if (!(flag instanceof Boolean value)) {
                    throw new IllegalArgumentException("paused must be true or false");
                }
                s.setPaused(value);
                return GameJson.session(s);
            }
            default:
                throw new ApiException(404, "NOT_FOUND", "no such endpoint: " + method + " " + path);
        }
    }

    private Object solverRoute(String method, String path, String body) {
        if ("GET".equals(method) && "/api/solver/algorithms".equals(path)) {
            List<Object> list = new ArrayList<>();
            for (var s : Solvers.all()) list.add(SolverJson.algorithm(s.info()));
            return object("algorithms", list);
        }
        if ("POST".equals(method) && "/api/solver/run".equals(path)) {
            Map<String, Object> b = requireBody(body);
            PuzzleDefinition puzzle = requirePuzzle(b);
            String algorithm = requireString(b, "algorithm");
            var solver = Solvers.find(algorithm).orElseThrow(() ->
                    new IllegalArgumentException("unknown algorithm: " + algorithm));
            return SolverJson.job(jobs.submitRun(puzzle, solver, limitsFrom(b)), false);
        }
        if ("POST".equals(method) && "/api/solver/compare".equals(path)) {
            Map<String, Object> b = requireBody(body);
            PuzzleDefinition puzzle = requirePuzzle(b);
            return SolverJson.job(jobs.submitCompare(puzzle, limitsFrom(b)), false);
        }
        if (path.startsWith("/api/solver/trace/") && "GET".equals(method)) {
            SolverJobs.Job job = jobOr404(path.substring("/api/solver/trace/".length()));
            return SolverJson.job(job, true);
        }
        if (path.startsWith("/api/solver/cancel/") && "POST".equals(method)) {
            SolverJobs.Job job = jobOr404(path.substring("/api/solver/cancel/".length()));
            job.requestCancel();
            return SolverJson.job(job, false);
        }
        throw new ApiException(404, "NOT_FOUND", "no such endpoint: " + method + " " + path);
    }

    private SolverJobs.Job jobOr404(String id) {
        SolverJobs.Job job = jobs.get(id);
        if (job == null) throw new ApiException(404, "JOB_NOT_FOUND", "unknown job: " + id);
        return job;
    }

    private static PuzzleDefinition requirePuzzle(Map<String, Object> b) {
        String id = requireString(b, "puzzleId");
        return PuzzleLibrary.find(id).orElseThrow(() ->
                new GameRuleException(GameRuleException.Code.PUZZLE_NOT_FOUND, "unknown puzzle: " + id));
    }

    /** Reads optional limit fields; missing ones take the defaults. Out-of-range values are rejected by SearchLimits. */
    private static SearchLimits limitsFrom(Map<String, Object> b) {
        SearchLimits d = SearchLimits.DEFAULT;
        long states = number(b, "maxStates", d.maxStates());
        long millis = number(b, "maxMillis", d.maxMillis());
        long depth = number(b, "maxDepth", d.maxDepth());
        return new SearchLimits(states, millis, (int) depth);
    }

    private static long number(Map<String, Object> b, String key, long fallback) {
        Object v = b.get(key);
        if (v == null) return fallback;
        if (v instanceof Long l) return l;
        if (v instanceof Double dv && dv == Math.floor(dv)) return dv.longValue();
        throw new IllegalArgumentException("'" + key + "' must be a whole number");
    }

    private static Map<String, Object> requireBody(String body) {
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("a JSON request body is required");
        }
        Object parsed = Json.parse(body);
        if (!(parsed instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("request body must be a JSON object");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) parsed;
        return m;
    }

    private static String requireString(Map<String, Object> body, String key) {
        Object v = body.get(key);
        if (!(v instanceof String s) || s.isBlank()) {
            throw new IllegalArgumentException("'" + key + "' is required");
        }
        return s;
    }

    private static String queryParam(String rawQuery, String key) {
        if (rawQuery == null) throw new IllegalArgumentException("'" + key + "' query parameter is required");
        for (String part : rawQuery.split("&")) {
            int eq = part.indexOf('=');
            if (eq > 0 && part.substring(0, eq).equals(key)) {
                return java.net.URLDecoder.decode(part.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        throw new IllegalArgumentException("'" + key + "' query parameter is required");
    }

    private static Map<String, Object> error(String code, String message) {
        return object("error", code, "message", message == null ? "" : message);
    }

    private static void addCors(HttpExchange ex) {
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
    }

    private static void send(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }
}
