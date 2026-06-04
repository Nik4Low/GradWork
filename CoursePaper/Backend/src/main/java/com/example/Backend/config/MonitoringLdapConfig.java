package com.example.Backend.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.ldap.core.support.LdapContextSource;

@Configuration
@ConditionalOnProperty(name = "monitoring.discovery.ad.enabled", havingValue = "true")
@EnableConfigurationProperties(MonitoringProperties.class)
public class MonitoringLdapConfig {

    @Bean
    public LdapContextSource monitoringLdapContextSource(MonitoringProperties monitoringProperties) {
        MonitoringProperties.Discovery.Ad ad = monitoringProperties.getDiscovery().getAd();
        LdapContextSource source = new LdapContextSource();
        source.setUrl(ad.getUrl());
        source.setBase(ad.getBase());
        if (ad.isConfigured()) {
            source.setUserDn(ad.getUser());
            source.setPassword(ad.getPassword());
        }
        try {
            source.afterPropertiesSet();
        } catch (Exception ex) {
            throw new IllegalStateException("LDAP context for monitoring discovery failed: " + ex.getMessage(), ex);
        }
        return source;
    }

    @Bean
    public LdapTemplate monitoringLdapTemplate(LdapContextSource monitoringLdapContextSource) {
        return new LdapTemplate(monitoringLdapContextSource);
    }
}
