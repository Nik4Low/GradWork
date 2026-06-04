package com.example.Backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "field.encryption")
public class FieldEncryptionProperties {

    private String key = "";

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }
}
