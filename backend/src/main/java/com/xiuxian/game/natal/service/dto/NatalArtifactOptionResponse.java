package com.xiuxian.game.natal.service.dto;

public record NatalArtifactOptionResponse(
        String artifactCode,
        String name,
        String description,
        boolean current
) {
}
