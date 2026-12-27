package com.ouwen.cloudrive.task;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ouwen.cloudrive.service.DriveService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** 回收站清理定时任务：每天凌晨 3 点彻底删除超过保留天数的项。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TrashCleanupTask {

    private final DriveService driveService;

    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanup() {
        log.info("开始清理回收站超期文件");
        driveService.cleanupExpiredTrash();
        log.info("回收站超期文件清理完成");
    }
}
