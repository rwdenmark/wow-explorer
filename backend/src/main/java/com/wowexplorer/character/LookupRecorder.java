package com.wowexplorer.character;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Records a character lookup and prunes old history in one short transaction.
 * Lives in its own bean so the transaction opens only after the remote API calls
 * finish, instead of pinning a DB connection across every round-trip, and so the
 * annotation is not lost to self-invocation inside CharacterService.
 */
@Component
public class LookupRecorder {

    private static final int MAX_LOOKUP_HISTORY = 50;

    private final CharacterLookupRepository lookupRepo;

    public LookupRecorder(CharacterLookupRepository lookupRepo) {
        this.lookupRepo = lookupRepo;
    }

    @Transactional
    public void record(String realmSlug, String name) {
        lookupRepo.save(new CharacterLookup(realmSlug, name));
        pruneLookupHistory();
    }

    private void pruneLookupHistory() {
        List<Long> cutoff = lookupRepo.findIdsNewestFirst(PageRequest.of(MAX_LOOKUP_HISTORY - 1, 1));
        if (cutoff != null && !cutoff.isEmpty()) {
            lookupRepo.deleteByIdLessThan(cutoff.get(0));
        }
    }
}
