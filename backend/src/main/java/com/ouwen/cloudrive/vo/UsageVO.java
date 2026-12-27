package com.ouwen.cloudrive.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 空间用量统计。 */
@Data
@AllArgsConstructor
public class UsageVO {
    private Long usedBytes;
    private Long fileCount;
    private Long folderCount;
    private Long trashBytes;
    private Long totalBytes;
}
