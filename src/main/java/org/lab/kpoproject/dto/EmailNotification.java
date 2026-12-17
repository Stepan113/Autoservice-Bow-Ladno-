package org.lab.kpoproject.dto;

import java.util.List;

public record EmailNotification(
        List<String> recipients, String subject, String body) {
}
