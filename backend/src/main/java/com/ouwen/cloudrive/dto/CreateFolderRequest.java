package com.ouwen.cloudrive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 新建文件夹请求。 */
@Data
public class CreateFolderRequest {

    /** 父文件夹 id，0 或不传表示根目录。 */
    private Long parentId = 0L;

    @NotBlank(message = "名称不能为空")
    @Size(max = 255, message = "名称不能超过 255 个字符")
    private String name;
}
