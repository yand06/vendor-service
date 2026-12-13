package com.laawe.purchasing.vendor.util;

import com.laawe.purchasing.common.dto.LogRequest;
import com.laawe.purchasing.vendor.service.kafka.producer.LoggerProducerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@RequiredArgsConstructor
public class AuditLogPublisher {

    private final LoggerProducerService loggerProducerService;

    public void publish(LogRequest logRequest) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    loggerProducerService.sendMessage(logRequest);
                }
            });
        } else {
            loggerProducerService.sendMessage(logRequest);
        }
    }
}
