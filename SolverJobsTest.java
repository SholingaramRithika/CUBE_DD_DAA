package com.cubeverse.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.puzzles.PuzzleLibrary;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SolverJobsTest {

    private final SolverJobs jobs = new SolverJobs();

    @AfterEach
    void tearDown() {
        jobs.shutdown();
    }

    private static void awaitDone(SolverJobs.Job job) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 20_000;
        while (job.state() != SolverJobs.State.DONE && System.currentTimeMillis() < deadline) {
            Thread.sleep(10);
        }
        assertEquals(SolverJobs.State.DONE, job.state(), "job did not finish in time");
    }

    @Test
    void runJobCompletesAndExposesResult() throws Exception {
        var job = jobs.submitRun(PuzzleLibrary.find("easy-1").orElseThrow(),
                new BfsSolver(), SearchLimits.DEFAULT);
        awaitDone(job);
        assertNotNull(job.result());
        assertEquals(SolverResult.Status.SOLVED, job.result().status());
        assertEquals(job, jobs.get(job.id()));
    }

    @Test
    void cancelStopsALongSearch() throws Exception {
        var job = jobs.submitRun(PuzzleLibrary.find("expert-2").orElseThrow(),
                new BacktrackingSolver(), new SearchLimits(2_000_000L, 60_000L, 40));
        Thread.sleep(50);
        job.cancel.set(true);
        awaitDone(job);
        assertEquals(SolverResult.Status.CANCELLED, job.result().status());
    }

    @Test
    void compareJobRunsEveryAlgorithmWithSameLimits() throws Exception {
        var job = jobs.submitCompare(PuzzleLibrary.find("easy-2").orElseThrow(), SearchLimits.DEFAULT);
        awaitDone(job);
        assertEquals(Solvers.all().size(), job.comparison().size());
        assertTrue(job.comparison().stream().allMatch(r -> r.status() == SolverResult.Status.SOLVED));
    }
}
