package org.lab.kpoproject.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.Constant;
import org.lab.kpoproject.dto.notification.NotificationInput;
import org.lab.kpoproject.dto.notification.NotificationRecipient;
import org.lab.kpoproject.service.notification.AdminNotificationService;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(Constant.API + "/admin/notifications")
@SecurityRequirement(name = "bearerAuth")
@RequiredArgsConstructor
public class AdminNotificationController {

    private final AdminNotificationService service;

    @GetMapping("/recipients")
    public PagedModel<NotificationRecipient> recipients(
            @RequestParam(name = "page", defaultValue = "0") final int page,
            @RequestParam(name = "size", defaultValue = "20") final int size) {
        return new PagedModel<>(service.getRecipients(page, size));
    }

    @PostMapping
    public ResponseEntity<Void> send(
            @Valid @RequestBody final NotificationInput input) {
        service.send(input);
        return ResponseEntity.accepted().build();
    }
}
