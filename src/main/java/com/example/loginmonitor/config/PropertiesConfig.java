package com.example.loginmonitor.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({LdapProperties.class, DemoProperties.class, SourceProperties.class, MatchingProperties.class})
public class PropertiesConfig {}
