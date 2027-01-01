package io.github.felipecoletti.fcminesclassic.storage;

import io.github.felipecoletti.libraries.places.Area;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteApprovalsTest {
    private static final Area AREA = new Area("world", 0, 1, 2, 3, 4, 5);
    private static final Area MOVED = new Area("other", 0, 1, 2, 3, 4, 5);

    @TempDir
    private Path folder;

    @Test
    void remembersTheLastAreaOfEachMine() {
        try (SqliteApprovals approvals = new SqliteApprovals(folder.resolve("approvals.db"))) {
            assertFalse(approvals.isApproved("a", AREA));
            approvals.approve("a", AREA);
            approvals.approve("b", AREA);
            approvals.approve("b", MOVED);
        }

        try (SqliteApprovals approvals = new SqliteApprovals(folder.resolve("approvals.db"))) {
            assertTrue(approvals.isApproved("a", AREA));
            assertFalse(approvals.isApproved("a", MOVED));
            assertFalse(approvals.isApproved("b", AREA));
            assertTrue(approvals.isApproved("b", MOVED));
        }
    }
}
