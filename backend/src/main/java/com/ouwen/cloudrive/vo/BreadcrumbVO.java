package com.ouwen.cloudrive.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 面包屑节点（根目录 id=0）。 */
@Data
@AllArgsConstructor
public class BreadcrumbVO {
    private Long id;
    private String name;
}
