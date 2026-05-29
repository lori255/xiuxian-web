package com.xiuxian.game.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import cn.hutool.crypto.SecureUtil;
import org.junit.jupiter.api.Test;

class PasswordHashServiceTest {

    private final PasswordHashService passwordHashService = new PasswordHashService(10);

    @Test
    void hashesNewPasswordsWithBcrypt() {
        String hash = passwordHashService.hash("password123");

        assertThat(hash).startsWith("{bcrypt}$2");
        assertThat(passwordHashService.matches("password123", hash)).isTrue();
        assertThat(passwordHashService.matches("wrong-password", hash)).isFalse();
        assertThat(passwordHashService.needsRehash(hash)).isFalse();
    }

    @Test
    void verifiesLegacySha256HashAndMarksForRehash() {
        String legacyHash = SecureUtil.sha256("xiuxian:password123");

        assertThat(passwordHashService.matches("password123", legacyHash)).isTrue();
        assertThat(passwordHashService.matches("wrong-password", legacyHash)).isFalse();
        assertThat(passwordHashService.needsRehash(legacyHash)).isTrue();
    }

    @Test
    void verifiesPrefixedLegacySha256HashAndMarksForRehash() {
        String legacyHash = "{sha256}" + SecureUtil.sha256("xiuxian:password123");

        assertThat(passwordHashService.matches("password123", legacyHash)).isTrue();
        assertThat(passwordHashService.needsRehash(legacyHash)).isTrue();
    }
}
