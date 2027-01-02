package com.cubeverse.api;

import static com.cubeverse.api.Json.object;

import com.cubeverse.engine.GameState;
import com.cubeverse.solver.AlgorithmInfo;
import com.cubeverse.solver.ComplexityCatalog;
import com.cubeverse.solver.SearchNode;
import com.cubeverse.solver.SolverJobs;
import com.cubeverse.solver.SolverResult;
import com.cubeverse.solver.TraceEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** JSON views of solver results and traces. Values are copied from the recorded search; nothing is derived here. */
public final class SolverJson {

    private SolverJson() {
    }

    public static Map<String, Object> algorithm(AlgorithmInfo i) {
        return object(
                "id", i.id(), "name", i.name(), "review", i.review(), "paradigm", i.paradigm(),
                "bestCase", i.bestCase(), "averageCase", i.averageCase(), "worstCase", i.worstCase(),
                "space", i.spaceCase(), "optimality", i.optimality(), "summary", i.summary(),
                "timeFormula", i.timeFormula(), "spaceFormula", i.spaceFormula(),
                "beginner", i.beginner(), "analysis", i.analysis(),
                "details", detailView(ComplexityCatalog.forAlgorithm(i.id())),
                "status", "IMPLEMENTED");
    }

    static Map<String, Object> detailView(ComplexityCatalog.Detail d) {
        if (d == null) return null;
        return object(
                "notation", d.notation(),
                "timeFormula", d.timeFormula(), "timeSteps", d.timeSteps(),
                "bestCase", d.bestCase(), "averageCase", d.averageCase(), "worstCase", d.worstCase(),
                "spaceFormula", d.spaceFormula(), "spaceSteps", d.spaceSteps(),
                "example", d.example(), "optimizations", d.optimizations());
    }

    public static Map<String, Object> job(SolverJobs.Job job, boolean includeTrace) {
        Map<String, Object> out = object(
                "jobId", job.id(),
                "kind", job.kind(),
                "algorithm", job.algorithm(),
                "state", job.state().name(),
                "cancelRequested", job.cancelRequested(),
                "error", job.error());
        if (job.result() != null) {
            out.put("result", result(job.result(), includeTrace));
        }
        if (job.comparison() != null) {
            List<Object> list = new ArrayList<>();
            for (SolverResult r : job.comparison()) list.add(result(r, false));
            out.put("comparison", list);
        }
        return out;
    }

    public static Map<String, Object> result(SolverResult r, boolean includeTrace) {
        Map<String, Object> out = object(
                "algorithmId", r.algorithmId(),
                "algorithmName", r.algorithmName(),
                "status", r.status().name(),
                "solutionMoves", r.solutionMoves(),
                "solutionLength", r.solutionLength(),
                "provenOptimal", r.provenOptimal(),
                "stopReason", r.stopReason(),
                "generated", r.generated(),
                "expanded", r.expanded(),
                "visited", r.visited(),
                "pruned", r.pruned(),
                "duplicates", r.duplicates(),
                "transitions", r.transitions(),
                "cacheHits", r.cacheHits(),
                "cacheMisses", r.cacheMisses(),
                "backtracks", r.backtracks(),
                "peakFrontier", r.peakFrontier(),
                "executionMillis", r.executionNanos() / 1_000_000.0,
                "memoryEstimateBytes", r.memoryEstimateBytes(),
                "heapDeltaBytes", r.heapDeltaBytes(),
                "solutionNodeIds", r.solutionNodeIds());
        if (includeTrace) {
            List<Object> events = new ArrayList<>();
            for (TraceEvent e : r.events()) events.add(event(e));
            List<Object> nodes = new ArrayList<>();
            for (SearchNode n : r.nodes()) nodes.add(node(n));
            List<Object> states = new ArrayList<>();
            for (GameState s : r.solutionStates()) states.add(stateView(s));
            out.put("events", events);
            out.put("eventsTruncated", r.eventsTruncated());
            out.put("nodes", nodes);
            out.put("nodesTruncated", r.nodesTruncated());
            out.put("solutionStates", states);
        }
        return out;
    }

    static Map<String, Object> event(TraceEvent e) {
        return object(
                "step", e.step(), "type", e.type().name(), "nodeId", e.nodeId(),
                "status", e.status().name(), "g", e.g(), "h", e.h(), "bound", e.bound(),
                "message", e.message());
    }

    static Map<String, Object> node(SearchNode n) {
        return object(
                "id", n.id(), "parentId", n.parentId(), "depth", n.depth(), "move", n.move(),
                "g", n.g(), "h", n.h(),
                "cube", object("row", n.cubeRow(), "col", n.cubeCol()),
                "slotOfFace", n.slotOfFace(),
                "slotBlue", n.slotBlue(),
                "blueTiles", n.blueTiles());
    }

    static Map<String, Object> stateView(GameState s) {
        boolean[] board = s.boardBlue();
        List<Integer> blue = new ArrayList<>();
        for (int i = 0; i < board.length; i++) if (board[i]) blue.add(i);
        return object(
                "cube", object("row", s.cubeRow(), "col", s.cubeCol()),
                "slotBlue", s.slotBlue(),
                "blueTiles", blue,
                "cols", s.cols(),
                "rows", s.rows());
    }
}
