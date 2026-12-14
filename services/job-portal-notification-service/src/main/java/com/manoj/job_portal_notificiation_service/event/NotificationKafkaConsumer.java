package com.manoj.job_portal_notificiation_service.event;

import com.manoj.job.event.ApplicationStatusChangedEvent;
import com.manoj.job_portal_notificiation_service.service.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationKafkaConsumer {


    private EmailNotificationService emailNotificationService;

    @KafkaListener(
            topics="application.status.changed",
            groupId = "notificaton-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void handleStatusChanged(ApplicationStatusChangedEvent event) throws Exception {
        emailNotificationService.sendStatusChangedEmail(event);
    }
}
