package com.laawe.purchasing.vendor.service.kafka.producer;

import com.laawe.purchasing.common.dto.LogRequest;
import com.laawe.purchasing.common.kafka.properties.RequestTopicProperties;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoggerProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final RequestTopicProperties requestTopicProperties;
    private final Tracer tracer;

    public void sendMessage(LogRequest logRequest) {
        enrichTraceContext(logRequest);
        String topicName = requestTopicProperties.getCreateLogTopic();
        log.info("SENDING LOG TO TOPIC --- {}", topicName);

        CompletableFuture<SendResult<String, Object>> future = kafkaTemplate.send(topicName, logRequest);

        future.whenComplete((result, exception) -> {
            if (exception == null) {
                log.info("SUCCESSFULLY SENT EVENT LOG [TOPIC: {}, PARTITION: {}, OFFSET: {}]",
                        topicName,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset()
                );
            } else {
                log.error("FAILED TO SEND EVENT LOG TO TOPIC [{}]. ERROR MESSAGE: {}",
                        topicName, exception.getMessage()
                );
            }
        });
    }

    private void enrichTraceContext(LogRequest logRequest) {
        if (logRequest.getTraceId() != null || tracer == null) {
            return;
        }
        Span span = tracer.currentSpan();
        if (span == null) {
            return;
        }
        logRequest.setTraceId(span.context().traceId());
        logRequest.setSpanId(span.context().spanId());
    }
}
