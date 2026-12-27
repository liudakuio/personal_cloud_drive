package com.ouwen.cloudrive.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 创建分享请求：extractCode 可空，expireDays 可空（null=永久）。 */
@Data
public class CreateShareRequest {

    @NotNull(message = "请选择要分享的文件")
    private Long itemId;

    private String extractCode;

    @Min(value = 1, message = "有效天数至少为 1 天")
    private Integer expireDays;
}
