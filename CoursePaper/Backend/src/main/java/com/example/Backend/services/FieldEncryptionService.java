package com.example.Backend.services;

import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FieldEncryptionService {

    private final PooledPBEStringEncryptor encryptor;

    public FieldEncryptionService(@Value("${field.encryption.key:}") String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("field.encryption.key (ENCRYPTION_KEY) must be set");
        }
        SimpleStringPBEConfig config = new SimpleStringPBEConfig();
        config.setPassword(key);
        config.setAlgorithm("PBEWithHMACSHA512AndAES_256");
        config.setKeyObtentionIterations("1000");
        config.setPoolSize("1");
        config.setSaltGeneratorClassName("org.jasypt.salt.RandomSaltGenerator");
        config.setIvGeneratorClassName("org.jasypt.iv.RandomIvGenerator");
        config.setStringOutputType("base64");
        encryptor = new PooledPBEStringEncryptor();
        encryptor.setConfig(config);
    }

    public String encrypt(String plain) {
        if (plain == null || plain.isBlank()) {
            return plain;
        }
        return "ENC(" + encryptor.encrypt(plain) + ")";
    }

    public String decrypt(String stored) {
        if (stored == null || stored.isBlank()) {
            return stored;
        }
        if (stored.startsWith("ENC(") && stored.endsWith(")")) {
            return encryptor.decrypt(stored.substring(4, stored.length() - 1));
        }
        return stored;
    }
}
