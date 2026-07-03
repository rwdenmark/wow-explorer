package com.wowexplorer.character;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class LookupRecorderTest {

    @Mock CharacterLookupRepository lookupRepo;
    @InjectMocks LookupRecorder recorder;

    @Test
    void savesLookupAndPrunesBeyondCutoff() {
        given(lookupRepo.findIdsNewestFirst(any(Pageable.class))).willReturn(List.of(42L));

        recorder.record("proudmoore", "zeuh");

        verify(lookupRepo).save(any(CharacterLookup.class));
        verify(lookupRepo).deleteByIdLessThan(42L);
    }

    @Test
    void skipsPruneWhileHistoryIsShort() {
        given(lookupRepo.findIdsNewestFirst(any(Pageable.class))).willReturn(List.of());

        recorder.record("proudmoore", "zeuh");

        verify(lookupRepo).save(any(CharacterLookup.class));
        verify(lookupRepo, never()).deleteByIdLessThan(anyLong());
    }
}
