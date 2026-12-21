package io.github.arturkasumov.reviewsync.service.sse;

import io.github.arturkasumov.reviewsync.dto.event.MergeRequestCommentsChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class MergeRequestCommentsChangedListener {

    private final MergeRequestSseService events;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCommentsChanged(MergeRequestCommentsChangedEvent ignoredEvent) {
        events.broadcastCommentsChange();
    }
}
