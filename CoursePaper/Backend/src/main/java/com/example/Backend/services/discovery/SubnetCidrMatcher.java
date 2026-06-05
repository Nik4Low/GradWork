package com.example.Backend.services.discovery;

import java.net.InetAddress;
import java.util.Locale;

public final class SubnetCidrMatcher {

    private SubnetCidrMatcher() {}

    public static boolean matches(String ip, String cidr) {
        if (ip == null || ip.isBlank() || cidr == null || cidr.isBlank()) {
            return true;
        }
        String[] parts = cidr.trim().split("/");
        if (parts.length != 2) {
            return true;
        }
        try {
            byte[] network = InetAddress.getByName(parts[0].trim()).getAddress();
            byte[] address = InetAddress.getByName(ip.trim()).getAddress();
            if (network.length != address.length) {
                return false;
            }
            int prefix = Integer.parseInt(parts[1].trim());
            int fullBytes = prefix / 8;
            int remainder = prefix % 8;
            for (int i = 0; i < fullBytes; i++) {
                if (network[i] != address[i]) {
                    return false;
                }
            }
            if (remainder == 0) {
                return true;
            }
            int mask = 0xFF << (8 - remainder);
            return (network[fullBytes] & mask) == (address[fullBytes] & mask);
        } catch (Exception e) {
            return false;
        }
    }

    public static String normalizeCidr(String cidr) {
        return cidr == null ? "" : cidr.trim().toLowerCase(Locale.ROOT);
    }
}
