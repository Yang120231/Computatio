package com.y271727uy.computatio.api.cycle;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class FailureMemoTest {
    private static FailureMemo.Request<String, String, Long> request(String structure, Map<String, Long> required,
            Map<String, Long> stock, Map<String, Long> caps) {
        return new FailureMemo.Request<>(structure, required, stock, caps);
    }

    @Test
    void exactAnswersNeedEqualRequests() {
        FailureMemo<String, String, Long, String> memo = new FailureMemo<>(0L);
        var failed = request("s", Map.of("a", 5L), Map.of("b", 1L), Map.of());
        memo.recordFailure(failed, "proof");
        assertEquals("proof", memo.exact(request("s", Map.of("a", 5L), Map.of("b", 1L), Map.of())));
        assertNull(memo.exact(request("s", Map.of("a", 6L), Map.of("b", 1L), Map.of())));
        // An explicit zero is a different map, so it is not an exact match, but it is dominated.
        assertNull(memo.exact(request("s", Map.of("a", 5L), Map.of("b", 1L, "c", 0L), Map.of())));
    }

    @Test
    void dominanceFollowsMonotonicity() throws InterruptedException {
        FailureMemo<String, String, Long, String> memo = new FailureMemo<>(0L);
        memo.recordFailure(request("s", Map.of("a", 5L), Map.of("b", 3L), Map.of("c", 4L)), "proof");
        CycleCheck none = CycleCheck.NONE;
        // Harder: more required, less stock, tighter cap.
        assertEquals("proof", memo.dominating(request("s", Map.of("a", 7L), Map.of("b", 2L), Map.of("c", 1L)), none));
        assertEquals("proof", memo.dominating(request("s", Map.of("a", 5L, "x", 1L), Map.of(), Map.of("c", 4L, "d", 0L)), none));
        // Easier in one dimension each: never dominated.
        assertNull(memo.dominating(request("s", Map.of("a", 4L), Map.of("b", 3L), Map.of("c", 4L)), none));
        assertNull(memo.dominating(request("s", Map.of("a", 5L), Map.of("b", 4L), Map.of("c", 4L)), none));
        assertNull(memo.dominating(request("s", Map.of("a", 5L), Map.of("b", 3L, "z", 1L), Map.of("c", 4L)), none));
        assertNull(memo.dominating(request("s", Map.of("a", 5L), Map.of("b", 3L), Map.of("c", 5L)), none));
        assertNull(memo.dominating(request("s", Map.of("a", 5L), Map.of("b", 3L), Map.of()), none), "uncapped is looser");
        assertNull(memo.dominating(request("t", Map.of("a", 9L), Map.of(), Map.of("c", 0L)), none), "other structure");
    }

    @Test
    void keepsTheMostRecentProofsPerStructure() throws InterruptedException {
        FailureMemo<String, String, Long, Integer> memo = new FailureMemo<>(0L, 3);
        for (int i = 0; i < 5; i++) memo.recordFailure(request("s", Map.of("a", (long) i), Map.of(), Map.of()), i);
        assertEquals(java.util.List.of(2, 3, 4), memo.proofs("s"));
        assertEquals(2, memo.dominating(request("s", Map.of("a", 9L), Map.of(), Map.of()), CycleCheck.NONE));
        assertNull(memo.dominating(request("s", Map.of("a", 1L), Map.of(), Map.of()), CycleCheck.NONE));
        assertEquals(0, memo.exact(request("s", Map.of("a", 0L), Map.of(), Map.of())), "exact answers are not evicted");
    }

    @Test
    void checkIsPolledPerProof() {
        FailureMemo<String, String, Long, String> memo = new FailureMemo<>(0L);
        memo.recordFailure(request("s", Map.of("a", 5L), Map.of(), Map.of()), "proof");
        assertThrows(InterruptedException.class, () -> memo.dominating(
            request("s", Map.of("a", 9L), Map.of(), Map.of()), () -> { throw new InterruptedException(); }));
    }
}
