package io.github.kedmeade.ledger.eventstore;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class NewEventTest {

    private static final String PAYLOAD = "{\"amount\": 100}";

    @Test
    void newEventWithValidFieldsIsCreated() {
        NewEvent event = new NewEvent("JournalEntryPosted", PAYLOAD);

        assertThat(event.type()).isEqualTo("JournalEntryPosted");
        assertThat(event.payload()).isEqualTo(PAYLOAD);
    }

    @Test
    void nullTypeIsInvalid() {
        assertThatThrownBy(() -> new NewEvent(null, PAYLOAD))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Event type cannot be null");
    }

    @Test
    void blankTypeIsInvalid() {
        assertThatThrownBy(() -> new NewEvent("   ", PAYLOAD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Event type cannot be blank");
    }

    @Test
    void nullPayloadIsInvalid() {
        assertThatThrownBy(() -> new NewEvent("JournalEntryPosted", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Event payload cannot be null");
    }

    @Test
    void blankPayloadIsInvalid() {
        assertThatThrownBy(() -> new NewEvent("JournalEntryPosted", "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Event payload cannot be blank");
    }
}
