package com.xiuxian.game.account.service;

import cn.hutool.crypto.SecureUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PasswordHashService {

    private static final String BCRYPT_PREFIX = "{bcrypt}";
    private static final String LEGACY_SHA256_PREFIX = "{sha256}";

    private final BCryptPasswordEncoder encoder;

    public PasswordHashService(@Value("${game.auth.password.bcrypt-strength:10}") int bcryptStrength) {
        this.encoder = new BCryptPasswordEncoder(normalizeStrength(bcryptStrength));
    }

    public String hash(String password) {
        return BCRYPT_PREFIX + encoder.encode(password);
    }

    public boolean matches(String password, String storedHash) {
        if (storedHash == null || storedHash.isBlank()) {
            return false;
        }
        if (storedHash.startsWith(BCRYPT_PREFIX)) {
            return encoder.matches(password, storedHash.substring(BCRYPT_PREFIX.length()));
        }
        if (storedHash.startsWith(LEGACY_SHA256_PREFIX)) {
            return legacyHash(password).equals(storedHash.substring(LEGACY_SHA256_PREFIX.length()));
        }
        return legacyHash(password).equals(storedHash);
    }

    public boolean needsRehash(String storedHash) {
        return storedHash == null || !storedHash.startsWith(BCRYPT_PREFIX);
    }

    private String legacyHash(String password) {
        return SecureUtil.sha256("xiuxian:" + password);
    }

    private int normalizeStrength(int bcryptStrength) {
        if (bcryptStrength < 4) {
            return 4;
        }
        return Math.min(bcryptStrength, 31);
    }
}
