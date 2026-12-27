package com.ouwen.cloudrive.vo;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 列表返回：条目 + 面包屑（搜索模式面包屑为空数组）。 */
@Data
@AllArgsConstructor
public class DriveListVO {
    private List<DriveItemVO> items;
    private List<BreadcrumbVO> breadcrumb;
}
