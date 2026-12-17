package org.lab.kpoproject.service.notification;

import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.config.NotificationQueueConfig;
import org.lab.kpoproject.dto.EmailNotification;
import org.lab.kpoproject.dto.report.OrdersReportEmail;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final EmailService emailService;

    @RabbitListener(queues = NotificationQueueConfig.QUEUE)
    public void deliver(final EmailNotification notification) {
        emailService.sendNotification(notification);
    }

    @RabbitListener(queues = NotificationQueueConfig.REPORT_QUEUE)
    public void deliverReport(final OrdersReportEmail report) {
        emailService.sendOrdersReport(report);
    }
}
