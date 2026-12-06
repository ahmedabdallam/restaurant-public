package com.example.loginmonitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties(prefix = "app.ldap")
public record LdapProperties(
        String url,
        String searchBase,
        String userSearchFilter,
        String userDnTemplate,
        String bindDn,
        String bindPassword,
        String groupAttribute,
        Map<String, String> groupRoles,
        boolean enabled,
        String trustStorePath,
        String trustStorePassword
) {}
