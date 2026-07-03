package com.wowexplorer.character;

import com.wowexplorer.error.NotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class CharacterControllerTest {

    @Mock CharacterService characterService;
    @Mock LookupRecorder lookupRecorder;
    @InjectMocks CharacterController controller;

    @Test
    void normalizesRealmAndNameBeforeLookup() {
        controller.getCharacter("  Proudmoore ", " ZeUh ");

        verify(characterService).getSummary("proudmoore", "zeuh");
    }

    // Recording moved out of the cacheable service method, so the controller is the
    // one place that bumps the recent list. Every successful lookup records, cache
    // hit or not, because the controller runs on both.
    @Test
    void recordsEverySuccessfulLookup() {
        controller.getCharacter("Proudmoore", "Zeuh");

        verify(lookupRecorder).record("proudmoore", "zeuh");
    }

    @Test
    void doesNotRecordWhenLookupFails() {
        given(characterService.getSummary("proudmoore", "zeuh"))
                .willThrow(new NotFoundException("no such character"));

        assertThatThrownBy(() -> controller.getCharacter("proudmoore", "zeuh"))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(lookupRecorder);
    }

    @Test
    void rejectsBlankNameBeforeAnyApiSpend() {
        assertThatThrownBy(() -> controller.getCharacter("proudmoore", "   "))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(characterService, lookupRecorder);
    }

    @Test
    void rejectsOverlongRealm() {
        assertThatThrownBy(() -> controller.getCharacter("x".repeat(101), "zeuh"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(characterService);
    }

    @Test
    void rejectsOverlongName() {
        assertThatThrownBy(() -> controller.getCharacter("proudmoore", "x".repeat(101)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(characterService);
    }

    @Test
    void rejectsRecentLimitOutOfRange() {
        assertThatThrownBy(() -> controller.recent(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> controller.recent(101)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(characterService);
    }

    @Test
    void allowsRecentLimitAtTheBounds() {
        controller.recent(1);
        controller.recent(100);

        verify(characterService).recentLookups(1);
        verify(characterService).recentLookups(100);
    }

    @Test
    void normalizesForgetInputs() {
        controller.forget(" Proudmoore", " Zeuh ");

        verify(characterService).forgetLookup("proudmoore", "zeuh");
    }
}
