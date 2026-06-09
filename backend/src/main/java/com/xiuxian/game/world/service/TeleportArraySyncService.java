package com.xiuxian.game.world.service;

import com.xiuxian.game.world.mapper.MapNodeMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TeleportArraySyncService {
    private static final Logger log = LoggerFactory.getLogger(TeleportArraySyncService.class);

    private final MapNodeMapper mapNodeMapper;

    public TeleportArraySyncService(MapNodeMapper mapNodeMapper) {
        this.mapNodeMapper = mapNodeMapper;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void syncOnStartup() {
        int updated = syncMissingZoneTeleportArrays();
        if (updated > 0) {
            log.info("Synced {} missing zone teleport arrays", updated);
        }
    }

    @Transactional
    public int syncMissingZoneTeleportArrays() {
        return mapNodeMapper.ensureTeleportArrayForEachZone();
    }
}
