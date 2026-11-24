package com.fitmix.analysis.application;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AnalysisTaskEventListener {
    private final AnalysisTaskWorker worker;

    public AnalysisTaskEventListener(AnalysisTaskWorker worker) {
        this.worker = worker;
    }

    @Async("analysisTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(AnalysisTaskCreatedEvent event) {
        worker.process(event.taskId());
    }
}
