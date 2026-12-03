package io.github.kedmeade.ledger.eventstore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kedmeade.ledger.TestcontainersConfiguration;
import io.github.kedmeade.ledger.exception.StreamVersionConflictException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class EventStoreIntegrationTest {

    private static final NewEvent FIRST = new NewEvent("JournalEntryPosted", "{\"amount\": 100}");
    private static final NewEvent SECOND = new NewEvent("JournalEntryReversed", "{\"amount\": 100}");

    @Autowired
    private EventStore eventStore;

    @Test
    void appendedEventsAreReadBackInVersionOrder() {
        UUID streamId = UUID.randomUUID();

        eventStore.append(streamId, 0, List.of(FIRST, SECOND));

        List<StoredEvent> events = eventStore.read(streamId);
        assertThat(events).extracting(StoredEvent::version).containsExactly(1L, 2L);
        assertThat(events).extracting(StoredEvent::type).containsExactly("JournalEntryPosted", "JournalEntryReversed");
        assertThat(events.getFirst().payload()).isEqualTo("{\"amount\": 100}");
        assertThat(events.getFirst().recordedAt()).isNotNull();
    }

    @Test
    void appendingToAnExistingStreamContinuesItsVersions() {
        UUID streamId = UUID.randomUUID();
        eventStore.append(streamId, 0, List.of(FIRST));

        eventStore.append(streamId, 1, List.of(SECOND));

        assertThat(eventStore.read(streamId)).extracting(StoredEvent::version).containsExactly(1L, 2L);
    }

    @Test
    void appendingAtAStaleVersionThrowsConflictAndWritesNothing() {
        UUID streamId = UUID.randomUUID();
        eventStore.append(streamId, 0, List.of(FIRST));

        assertThatThrownBy(() -> eventStore.append(streamId, 0, List.of(SECOND)))
                .isInstanceOf(StreamVersionConflictException.class)
                .hasMessageContaining("is no longer at expected version 0");

        List<StoredEvent> events = eventStore.read(streamId);
        assertThat(events).hasSize(1);
        assertThat(events.getFirst().type()).isEqualTo("JournalEntryPosted");
    }

    @Test
    void sameJournalIdAppendedTwiceIsRejected() {
        UUID journalId = UUID.randomUUID();
        eventStore.append(journalId, 0, List.of(FIRST));

        assertThatThrownBy(() -> eventStore.append(journalId, 0, List.of(FIRST)))
                .isInstanceOf(StreamVersionConflictException.class);

        assertThat(eventStore.read(journalId)).hasSize(1);
    }

    @Test
    void readingAnUnknownStreamReturnsNoEvents() {
        assertThat(eventStore.read(UUID.randomUUID())).isEmpty();
    }

    @Test
    void negativeExpectedVersionIsInvalid() {
        assertThatThrownBy(() -> eventStore.append(UUID.randomUUID(), -1, List.of(FIRST)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Expected version cannot be negative");
    }

    @Test
    void emptyEventsListIsInvalid() {
        assertThatThrownBy(() -> eventStore.append(UUID.randomUUID(), 0, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Events cannot be empty");
    }
}
