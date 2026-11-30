package com.github.brane08.pagila.loader;

import io.ebean.Database;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class DataLoaderAppTest {

    private final ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(outBuf, true, StandardCharsets.UTF_8);
    private final PrintStream err = new PrintStream(errBuf, true, StandardCharsets.UTF_8);
    private final AtomicInteger dbOpens = new AtomicInteger();
    private final AtomicInteger loadedCount = new AtomicInteger(-1);
    private final long[] loadedSeed = {-1};

    private final TableLoader fake = new TableLoader() {
        @Override
        public String tableName() {
            return "actor";
        }

        @Override
        public int load(Database db, int count, long seed) {
            loadedCount.set(count);
            loadedSeed[0] = seed;
            return count;
        }
    };

    private int run(String... args) {
        return DataLoaderApp.run(args, Map.of("actor", fake), () -> {
            dbOpens.incrementAndGet();
            return mock(Database.class);
        }, out, err);
    }

    private String stderr() {
        return errBuf.toString(StandardCharsets.UTF_8);
    }

    @Test
    void missingArgsPrintUsageAndNeverOpenDb() {
        assertEquals(1, run());
        assertTrue(stderr().contains("Usage:"));
        assertEquals(0, dbOpens.get());
    }

    @Test
    void missingCountPrintsUsage() {
        assertEquals(1, run("--table", "actor"));
        assertTrue(stderr().contains("Usage:"));
    }

    @Test
    void unknownTableListsKnownTables() {
        assertEquals(1, run("--table", "film", "--count", "5"));
        assertTrue(stderr().contains("Unknown table 'film'"));
        assertTrue(stderr().contains("actor"));
        assertEquals(0, dbOpens.get());
    }

    @Test
    void nonNumericCountIsRejected() {
        assertEquals(1, run("--table", "actor", "--count", "abc"));
        assertTrue(stderr().contains("must be integers"));
        assertEquals(0, dbOpens.get());
    }

    @Test
    void nonNumericSeedIsRejected() {
        assertEquals(1, run("--table", "actor", "--count", "5", "--seed", "x"));
        assertTrue(stderr().contains("must be integers"));
    }

    @Test
    void negativeCountIsRejected() {
        assertEquals(1, run("--table", "actor", "--count", "-3"));
        assertTrue(stderr().contains("negative"));
        assertEquals(0, dbOpens.get());
    }

    @Test
    void validRunPassesCountAndSeedAndReports() {
        assertEquals(0, run("--table", "actor", "--count", "50", "--seed", "42"));
        assertEquals(1, dbOpens.get());
        assertEquals(50, loadedCount.get());
        assertEquals(42L, loadedSeed[0]);
        assertEquals("Inserted 50 rows into 'actor' (seed=42)", outBuf.toString(StandardCharsets.UTF_8).trim());
    }

    @Test
    void flagFollowedByAnotherFlagIsTreatedAsMissing() {
        assertEquals(1, run("--table", "--count", "5"));
        assertTrue(stderr().contains("Usage:"));
        assertEquals(0, dbOpens.get());
    }

    @Test
    void loaderFailureReturnsCodeAndMessageNotStackTrace() {
        TableLoader failing = new TableLoader() {
            @Override
            public String tableName() {
                return "actor";
            }

            @Override
            public int load(Database db, int count, long seed) {
                throw new IllegalStateException("db down");
            }
        };
        int code = DataLoaderApp.run(new String[]{"--table", "actor", "--count", "5"}, Map.of("actor", failing),
                () -> mock(Database.class), out, err);
        assertEquals(2, code);
        assertTrue(stderr().contains("db down"));
    }

    @Test
    void flagWithoutValueIsTreatedAsMissing() {
        assertEquals(1, run("--table", "actor", "--count"));
        assertTrue(stderr().contains("Usage:"));
    }
}
