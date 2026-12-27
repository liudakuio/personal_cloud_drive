package com.ouwen.cloudrive.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ouwen.cloudrive.common.R;
import com.ouwen.cloudrive.dto.CreateShareRequest;
import com.ouwen.cloudrive.service.ShareService;
import com.ouwen.cloudrive.vo.ShareVO;

import lombok.RequiredArgsConstructor;

/** 分享管理接口（需登录）：创建、列表、取消。 */
@RestController
@RequestMapping("/api/shares")
@RequiredArgsConstructor
public class ShareController {

    private final ShareService shareService;

    @PostMapping
    public R<ShareVO> create(@Validated @RequestBody CreateShareRequest request) {
        return R.ok(shareService.create(request));
    }

    @GetMapping
    public R<List<ShareVO>> list() {
        return R.ok(shareService.listMine());
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        shareService.delete(id);
        return R.ok();
    }
}
