package com.sairaj.document.orchestrator.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * Resolves (and creates if necessary) the report queue lazily.
 */
@Slf4j
@Component
public class ReportQueueResolver {

    private final SqsClient sqsClient;

    @Value("${aws.sqs.queue-name}")
    private String queueName;

    private volatile String queueUrl;

    public ReportQueueResolver(SqsClient sqsClient) {
        this.sqsClient = sqsClient;
    }

    public String resolve() {
        String resolved = queueUrl;
        if (resolved == null) {
            synchronized (this) {
                if (queueUrl == null) {
                    queueUrl = sqsClient.createQueue(builder -> builder.queueName(queueName)).queueUrl();
                    log.info("Resolved SQS queue '{}' at {}", queueName, queueUrl);
                }
                resolved = queueUrl;
            }
        }
        return resolved;
    }
}
