package org.lab.kpoproject.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationQueueConfig {

    public static final String QUEUE = "email.notifications";
    public static final String REPORT_QUEUE = "email.orders-reports";
    private static final String FAILED_QUEUE = "email.notifications.failed";
    private static final String FAILED_REPORT_QUEUE =
            "email.orders-reports.failed";

    @Bean
    public Queue emailNotifications() {
        return deliveryQueue(QUEUE, FAILED_QUEUE);
    }

    @Bean
    public Queue failedEmailNotifications() {
        return QueueBuilder.durable(FAILED_QUEUE).build();
    }

    @Bean
    public Queue ordersReports() {
        return deliveryQueue(REPORT_QUEUE, FAILED_REPORT_QUEUE);
    }

    @Bean
    public Queue failedOrdersReports() {
        return QueueBuilder.durable(FAILED_REPORT_QUEUE).build();
    }

    @Bean
    public JacksonJsonMessageConverter notificationMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    private Queue deliveryQueue(final String queue, final String failedQueue) {
        return QueueBuilder.durable(queue)
                .deadLetterExchange("")
                .deadLetterRoutingKey(failedQueue)
                .build();
    }
}
