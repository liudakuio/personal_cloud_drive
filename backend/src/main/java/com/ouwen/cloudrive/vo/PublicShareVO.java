package com.ouwen.cloudrive.vo;

import lombok.Data;

/** 公开分享信息（免登录查看分享基本信息）。 */
@Data
public class PublicShareVO {

    private Long itemId;
    private String itemName;
    private Boolean isFolder;
    private Long size;
    private Boolean hasExtractCode;
    private String expireAt;
}
