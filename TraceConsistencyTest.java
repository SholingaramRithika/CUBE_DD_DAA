package com.cubeverse.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.puzzles.PuzzleLibrary;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The trace is the only evidence the Lab shows, so it must agree with the counters and the node list. */
class TraceConsistencyTest {

    @Test
    void stepsAreSequentialAndEveryNodeAppearsInTheTimeline() {
        for (String id : new String[]{"easy-2"}) {
            PuzzleDefinition p = PuzzleLibrary.find(id).orElseThrow();
            for (var solver : Solvers.all()) {
                SolverResult r = solver.solve(p, TestSupport.ctx());
                assertTrue(!r.eventsTruncated() && !r.nodesTruncated(), "fixture must fit the trace caps");
                for (int i = 0; i < r.events().size(); i++) {
                    assertEquals(i + 1, r.events().get(i).step(), solver.info().id() + " step numbering");
                }
                Set<Integer> referenced = new HashSet<>();
                for (TraceEvent e : r.events()) {
                    if (e.nodeId() >= 0) referenced.add(e.nodeId());
                }
                for (SearchNode n : r.nodes()) {
                    assertTrue(referenced.contains(n.id()),
                            solver.info().id() + " node " + n.id() + " was created but never appears in the trace");
                }
            }
        }
    }

    @Test
    void expansionCounterMatchesExpandEvents() {
        // easy-2 keeps every solver's trace under the event cap, so the timeline is complete.
        PuzzleDefinition p = PuzzleLibrary.find("easy-2").orElseThrow();
        for (var solver : Solvers.all()) {
            SolverResult r = solver.solve(p, TestSupport.ctx());
            long expandEvents = r.events().stream()
                    .filter(e -> e.type() == EventType.EXPAND || e.type() == EventType.CACHE_MISS || e.type() == EventType.SELECT)
                    .count();
            assertEquals(r.expanded(), expandEvents, solver.info().id() + " expanded counter");
        }
    }

    @Test
    void nodeParentsAreRecordedBeforeChildren() {
        PuzzleDefinition p = PuzzleLibrary.find("easy-2").orElseThrow();
        for (var solver : Solvers.all()) {
            SolverResult r = solver.solve(p, TestSupport.ctx());
            Set<Integer> seen = new HashSet<>();
            for (SearchNode n : r.nodes()) {
                if (n.parentId() >= 0) {
                    assertTrue(seen.contains(n.parentId()) || n.parentId() < n.id(),
                            solver.info().id() + " node " + n.id() + " has an unknown parent");
                }
                seen.add(n.id());
            }
        }
    }

    @Test
    void solutionNodeChainIsContiguousFromRootToGoal() {
        PuzzleDefinition p = PuzzleLibrary.find("easy-2").orElseThrow();
        for (var solver : Solvers.all()) {
            SolverResult r = solver.solve(p, TestSupport.ctx());
            assertEquals(r.solutionLength() + 1, r.solutionNodeIds().size(), solver.info().id());
            for (int i = 1; i < r.solutionNodeIds().size(); i++) {
                int child = r.solutionNodeIds().get(i);
                int parent = r.solutionNodeIds().get(i - 1);
                SearchNode node = r.nodes().stream().filter(n -> n.id() == child).findFirst().orElseThrow();
                assertEquals(parent, node.parentId(), solver.info().id() + " solution chain link " + i);
            }
        }
    }
}
