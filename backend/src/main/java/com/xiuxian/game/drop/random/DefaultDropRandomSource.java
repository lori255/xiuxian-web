package com.xiuxian.game.drop.random;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class DefaultDropRandomSource implements DropRandomSource {

    private final SecureRandom random = new SecureRandom();

    @Override
    public double nextDouble() {
        return random.nextDouble();
    }

    @Override
    public int nextIntInclusive(int min, int max) {
        if (max <= min) {
            return min;
        }
        return min + random.nextInt(max - min + 1);
    }
}
