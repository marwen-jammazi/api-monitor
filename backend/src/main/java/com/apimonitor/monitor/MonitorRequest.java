package com.apimonitor.monitor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MonitorRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 2048) String url,
        @Min(30) @Max(3600) int intervalSeconds,
        boolean active,
        @Email @Size(max = 254) String alertEmail,
        @Size(max = 2048) String alertWebhookUrl) {
}