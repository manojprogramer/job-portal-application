package com.manoj.job_portal_notificiation_service.controller;

import com.manoj.job_portal_notificiation_service.service.EmailNotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private EmailNotificationService emailNotificationService;

    @GetMapping("/sent-email")
    public String sendEmail() throws Exception {
//        emailNotificationService.sendStatusChangedEmail();
        return "email sent";

    }
}
