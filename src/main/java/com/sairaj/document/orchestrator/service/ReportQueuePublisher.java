package com.sairaj.document.orchestrator.service;

import com.sairaj.document.orchestrator.dto.ReportGenerationMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.sqs.SqsClient;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
public class ReportQueuePublisher {

    private final SqsClient sqsClient;
    private final ReportQueueResolver queueResolver;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ReportQueuePublisher(SqsClient sqsClient, ReportQueueResolver queueResolver) {
        this.sqsClient = sqsClient;
        this.queueResolver = queueResolver;
    }

    public void publish(ReportGenerationMessage message) {
        try {
            String body = objectMapper.writeValueAsString(message);
            sqsClient.sendMessage(builder -> builder
                    .queueUrl(queueResolver.resolve())
                    .messageBody(body));
            log.info("Published report job {} to the report queue", message.getJobId());
        } catch (Exception e) {
            log.error("Failed to publish report job {}", message.getJobId(), e);
            throw new IllegalStateException("Failed to enqueue report job", e);
        }
    }
}
