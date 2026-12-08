package com.cityfix.backend.requests.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequestStatusTest {

    @Test
    void allowsValidWorkflowTransitions() {
        assertThat(RequestStatus.NEW.canTransitionTo(RequestStatus.ACCEPTED)).isTrue();
        assertThat(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.IN_PROGRESS)).isTrue();
        assertThat(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.REJECTED)).isTrue();
        assertThat(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.RESOLVED)).isTrue();
        assertThat(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.REJECTED)).isTrue();
    }

    @Test
    void rejectsInvalidSelfSkippingAndTerminalTransitions() {
        assertThat(RequestStatus.NEW.canTransitionTo(RequestStatus.NEW)).isFalse();
        assertThat(RequestStatus.NEW.canTransitionTo(RequestStatus.IN_PROGRESS)).isFalse();
        assertThat(RequestStatus.NEW.canTransitionTo(RequestStatus.RESOLVED)).isFalse();
        assertThat(RequestStatus.NEW.canTransitionTo(RequestStatus.REJECTED)).isFalse();

        assertThat(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.ACCEPTED)).isFalse();
        assertThat(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.RESOLVED)).isFalse();
        assertThat(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.NEW)).isFalse();

        assertThat(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.ACCEPTED)).isFalse();
        assertThat(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.IN_PROGRESS)).isFalse();

        for (RequestStatus target : RequestStatus.values()) {
            assertThat(RequestStatus.RESOLVED.canTransitionTo(target)).isFalse();
            assertThat(RequestStatus.REJECTED.canTransitionTo(target)).isFalse();
        }
    }
}
