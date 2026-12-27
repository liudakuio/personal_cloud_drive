package com.ouwen.cloudrive.vo;

import lombok.Data;

/** 云盘条目返回结构（时间格式 yyyy-MM-dd HH:mm:ss）。 */
@Data
public class DriveItemVO {

    private Long id;
    private Long parentId;
    private String name;
    private Boolean isFolder;
    private Long size;
    private String mimeType;
    private String category;
    /** 文件夹直接子项数，文件为 0。 */
    private Long childCount;
    private String createdAt;
    private String updatedAt;
}
