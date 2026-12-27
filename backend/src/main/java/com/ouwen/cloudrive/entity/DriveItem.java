package com.ouwen.cloudrive.entity;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/** 云盘条目实体：文件与文件夹共用一张表，parentId=0 为根目录。 */
@Data
@TableName("drive_item")
public class DriveItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long parentId;
    private String name;
    private Boolean isFolder;
    private Long size;
    private String mimeType;
    /** folder/image/document/video/audio/other */
    private String category;
    private String storageKey;
    /** 1 表示在回收站。 */
    private Integer deleted;
    private LocalDateTime deletedAt;
    /** 回收站顶层项 id：顶层项指向自身，子项指向顶层项。 */
    private Long trashRootId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
