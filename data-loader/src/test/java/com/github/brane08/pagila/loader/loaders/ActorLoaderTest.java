package com.github.brane08.pagila.loader.loaders;

import com.github.brane08.pagila.actor.entities.Actor;
import io.ebean.Database;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ActorLoaderTest {

    private final ActorLoader loader = new ActorLoader();

    private record Result(int inserted, List<String> names, List<Integer> batchSizes) {}

    @SuppressWarnings("unchecked")
    private Result run(int count, long seed) {
        Database db = mock(Database.class);
        List<String> names = new ArrayList<>();
        List<Integer> batchSizes = new ArrayList<>();
        when(db.saveAll(anyCollection())).thenAnswer(inv -> {
            java.util.Collection<Actor> batch = inv.getArgument(0);
            batchSizes.add(batch.size());
            batch.forEach(a -> names.add(a.getFirstName() + " " + a.getLastName()));
            return batch.size();
        });
        int inserted = loader.load(db, count, seed);
        return new Result(inserted, names, batchSizes);
    }

    @Test
    void tableNameIsActor() {
        assertEquals("actor", loader.tableName());
    }

    @Test
    void sameSeedProducesSameRows() {
        assertEquals(run(50, 42).names(), run(50, 42).names());
    }

    @Test
    void differentSeedProducesDifferentRows() {
        assertNotEquals(run(50, 42).names(), run(50, 43).names());
    }

    @Test
    void insertsExactlyCountRowsWithNames() {
        Result r = run(25, 1);
        assertEquals(25, r.inserted());
        assertEquals(25, r.names().size());
        assertTrue(r.names().stream().noneMatch(n -> n.contains("null")));
    }

    @Test
    void batchesInChunksOf200() {
        Result r = run(450, 7);
        assertEquals(450, r.inserted());
        assertEquals(List.of(200, 200, 50), r.batchSizes());
    }

    @Test
    void exactMultipleOfBatchSizeDoesNotSaveEmptyBatch() {
        Result r = run(400, 7);
        assertEquals(List.of(200, 200), r.batchSizes());
    }

    @Test
    void zeroCountSavesNothing() {
        Database db = mock(Database.class);
        assertEquals(0, loader.load(db, 0, 1));
        verify(db, never()).saveAll(anyCollection());
    }
}
