package com.ouwen.cloudrive.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

/** 批量操作请求（删除/还原/彻底删除共用）。 */
@Data
public class BatchIdsRequest {

    @NotEmpty(message = "请选择要操作的文件")
    private List<Long> ids;
}
