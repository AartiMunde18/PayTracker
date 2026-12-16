
package com.paytrack.messaging;

import com.paytrack.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.retry.support.RetrySynchronizationManager;
import org.springframework.stereotype.Component;

@Component
@Profile("docker")
public class RabbitMQConsumer {

    @RabbitListener(
            queues = RabbitMQConfig.MAIN_QUEUE,
            containerFactory = "rabbitListenerContainerFactory"
    )
    public void receiveMessage(String message) {

        int attempt = RetrySynchronizationManager.getContext()
                .getRetryCount() + 1;

        System.out.println(
                "RabbitMQ message received. Attempt: " + attempt
                        + ", Message: " + message
        );

        if (message.startsWith("SLOW:")) {
            try {
                long delay = Long.parseLong(message.substring(5));

                System.out.println(
                        "Slow test started. Processing for "
                                + delay + " milliseconds."
                );

                Thread.sleep(delay);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "Message processing interrupted", e
                );
            }
        }

        if (message.startsWith("FAIL:")) {
            throw new IllegalStateException(
                    "Intentional test failure for retry and DLQ verification"
            );
        }

        System.out.println(
                "RabbitMQ message processed successfully: " + message
        );
    }
}
