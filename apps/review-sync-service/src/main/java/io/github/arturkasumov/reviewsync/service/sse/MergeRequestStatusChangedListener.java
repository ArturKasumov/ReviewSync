package io.github.arturkasumov.reviewsync.service.sse;

import io.github.arturkasumov.reviewsync.dto.event.MergeRequestStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class MergeRequestStatusChangedListener {

    private final MergeRequestSseService mergeRequestSseService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMergeRequestStatusChanged(MergeRequestStatusChangedEvent ignoredEvent) {
        mergeRequestSseService.broadcastChange();
    }
}
