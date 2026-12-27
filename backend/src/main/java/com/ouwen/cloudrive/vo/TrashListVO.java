package com.ouwen.cloudrive.vo;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 回收站列表返回（只含顶层项）。 */
@Data
@AllArgsConstructor
public class TrashListVO {
    private List<TrashItemVO> items;
}
