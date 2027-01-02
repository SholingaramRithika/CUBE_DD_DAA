package com.cubeverse.solver;

import com.cubeverse.puzzles.PuzzleDefinition;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs solvers on background threads so a long search never blocks the HTTP handler.
 * A job can be polled for progress and cancelled. Results are kept in memory for the session.
 */
public final class SolverJobs {

    public enum State { RUNNING, DONE }

    public static final class Job {
        final String id;
        final String kind;
        final String algorithm;
        final AtomicBoolean cancel = new AtomicBoolean(false);
        volatile State state = State.RUNNING;
        volatile SolverResult result;
        volatile List<SolverResult> comparison;
        volatile String error;

        Job(String id, String kind, String algorithm) {
            this.id = id;
            this.kind = kind;
            this.algorithm = algorithm;
        }

        public String id() { return id; }
        public String kind() { return kind; }
        public String algorithm() { return algorithm; }
        public State state() { return state; }
        public SolverResult result() { return result; }
        public List<SolverResult> comparison() { return comparison; }
        public String error() { return error; }
        public boolean cancelRequested() { return cancel.get(); }
        public void requestCancel() { cancel.set(true); }
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789".toCharArray();

    private final ExecutorService pool = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "solver-job");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, Job> jobs = new ConcurrentHashMap<>();

    public Job submitRun(PuzzleDefinition puzzle, Solver solver, SearchLimits limits) {
        Job job = newJob("run", solver.info().id());
        pool.submit(() -> {
            try {
                job.result = solver.solve(puzzle, new SearchContext(limits, job.cancel));
            } catch (RuntimeException | OutOfMemoryError e) {
                job.error = e.getClass().getSimpleName() + ": " + e.getMessage();
            } finally {
                job.state = State.DONE;
            }
        });
        return job;
    }

    /** Runs every implemented algorithm on the same puzzle with identical limits, one after another. */
    public Job submitCompare(PuzzleDefinition puzzle, SearchLimits limits) {
        Job job = newJob("compare", "all");
        pool.submit(() -> {
            List<SolverResult> out = new ArrayList<>();
            try {
                for (Solver s : Solvers.all()) {
                    if (job.cancel.get()) break;
                    out.add(s.solve(puzzle, new SearchContext(limits, job.cancel)));
                }
                job.comparison = out;
            } catch (RuntimeException | OutOfMemoryError e) {
                job.error = e.getClass().getSimpleName() + ": " + e.getMessage();
            } finally {
                job.state = State.DONE;
            }
        });
        return job;
    }

    public Job get(String id) {
        return id == null ? null : jobs.get(id);
    }

    private Job newJob(String kind, String algorithm) {
        String id;
        do {
            char[] c = new char[10];
            for (int i = 0; i < c.length; i++) c[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
            id = new String(c);
        } while (jobs.containsKey(id));
        Job job = new Job(id, kind, algorithm);
        jobs.put(id, job);
        return job;
    }

    public void shutdown() {
        pool.shutdownNow();
    }
}
