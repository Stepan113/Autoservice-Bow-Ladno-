package org.lab.kpoproject.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationQueueConfig {

    public static final String QUEUE = "email.notifications";
    private static final String FAILED_QUEUE = "email.notifications.failed";

    @Bean
    public Queue emailNotifications() {
        return QueueBuilder.durable(QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FAILED_QUEUE)
                .build();
    }

    @Bean
    public Queue failedEmailNotifications() {
        return QueueBuilder.durable(FAILED_QUEUE).build();
    }

    @Bean
    public JacksonJsonMessageConverter notificationMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
