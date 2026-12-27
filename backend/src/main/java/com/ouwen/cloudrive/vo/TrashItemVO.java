package com.ouwen.cloudrive.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/** 回收站条目：在 DriveItem 基础上加删除时间与过期时间。 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TrashItemVO extends DriveItemVO {

    private String deletedAt;
    private String expireAt;
}
