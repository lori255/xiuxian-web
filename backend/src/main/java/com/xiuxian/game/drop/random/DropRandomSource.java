package com.xiuxian.game.drop.random;

public interface DropRandomSource {
    double nextDouble();

    int nextIntInclusive(int min, int max);
}
