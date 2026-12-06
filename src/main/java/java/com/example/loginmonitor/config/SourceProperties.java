package com.example.loginmonitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.source")
public record SourceProperties(
        String mode,
        String jdbcUrl,
        String host,
        Integer port,
        String schema,
        boolean useSsl,
        boolean verifyServerCertificate,
        String username,
        String password,
        String query,
        String timestampColumn,
        String customerColumn,
        String actionColumn,
        String statusColumn,
        String channelColumn
) {}
