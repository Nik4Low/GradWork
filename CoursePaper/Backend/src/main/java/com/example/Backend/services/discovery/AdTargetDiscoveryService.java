package com.example.Backend.services.discovery;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.naming.directory.Attributes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.ldap.core.AttributesMapper;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.stereotype.Service;

import com.example.Backend.config.MonitoringProperties;

@Service
@ConditionalOnProperty(name = "monitoring.discovery.ad.enabled", havingValue = "true")
public class AdTargetDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(AdTargetDiscoveryService.class);

    private final LdapTemplate ldapTemplate;
    private final MonitoringProperties monitoringProperties;

    public AdTargetDiscoveryService(LdapTemplate ldapTemplate, MonitoringProperties monitoringProperties) {
        this.ldapTemplate = ldapTemplate;
        this.monitoringProperties = monitoringProperties;
    }

    public List<DiscoveredTarget> discover() {
        MonitoringProperties.Discovery.Ad ad = monitoringProperties.getDiscovery().getAd();
        if (!ad.isConfigured()) {
            log.warn("AD discovery enabled but monitoring.discovery.ad.user/password not set");
            return List.of();
        }
        try {
            return ldapTemplate.search(ad.getBase(), ad.getFilter(), (AttributesMapper<DiscoveredTarget>) attrs -> {
                String cn = attribute(attrs, "cn");
                String dns = attribute(attrs, "dNSHostName");
                String hostname = dns != null && !dns.isBlank() ? dns : cn;
                if (hostname == null || hostname.isBlank()) {
                    return null;
                }
                String id = sanitizeId(cn != null ? cn : hostname);
                String ip = attribute(attrs, "ipHostNumber");
                return new DiscoveredTarget(id, hostname.trim(), ip != null ? ip.trim() : null, "ad");
            }).stream().filter(t -> t != null).toList();
        } catch (Exception e) {
            log.warn("AD discovery failed: {}", e.getMessage());
            return List.of();
        }
    }

    private static String attribute(Attributes attrs, String name) {
        try {
            if (attrs.get(name) != null) {
                Object v = attrs.get(name).get();
                return v != null ? v.toString() : null;
            }
        } catch (Exception ignored) {
            // skip attribute
        }
        return null;
    }

    static String sanitizeId(String raw) {
        if (raw == null) {
            return "unknown";
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        int dot = s.indexOf('.');
        if (dot > 0) {
            s = s.substring(0, dot);
        }
        return s.replaceAll("[^a-z0-9_-]", "-");
    }
}
