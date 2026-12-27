package com.ouwen.cloudrive.vo;

import lombok.Data;

/** 分享返回结构（列表时另带 expired）。 */
@Data
public class ShareVO {

    private Long id;
    private String token;
    private Long itemId;
    private String itemName;
    private Boolean isFolder;
    private Boolean hasExtractCode;
    /** 为空表示永久有效。 */
    private String expireAt;
    private Long downloadCount;
    private String createdAt;
    private Boolean expired;
}
