package com.ouwen.cloudrive.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ouwen.cloudrive.common.FileResponseUtil;
import com.ouwen.cloudrive.common.R;
import com.ouwen.cloudrive.dto.BatchIdsRequest;
import com.ouwen.cloudrive.dto.CreateFolderRequest;
import com.ouwen.cloudrive.dto.RenameRequest;
import com.ouwen.cloudrive.entity.DriveItem;
import com.ouwen.cloudrive.service.DriveService;
import com.ouwen.cloudrive.vo.DriveItemVO;
import com.ouwen.cloudrive.vo.DriveListVO;
import com.ouwen.cloudrive.vo.TrashListVO;
import com.ouwen.cloudrive.vo.UsageVO;

import lombok.RequiredArgsConstructor;

/** 云盘接口：列表/搜索、新建、重命名、上传、下载/预览、回收站、用量。 */
@RestController
@RequestMapping("/api/drive")
@RequiredArgsConstructor
public class DriveController {

    private final DriveService driveService;

    @GetMapping("/list")
    public R<DriveListVO> list(
            @RequestParam(defaultValue = "0") Long parentId,
            @RequestParam(defaultValue = "all") String category,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return R.ok(driveService.list(parentId, category, keyword, sortBy, sortDir));
    }

    @PostMapping("/folders")
    public R<DriveItemVO> createFolder(@Validated @RequestBody CreateFolderRequest request) {
        return R.ok(driveService.createFolder(request.getParentId(), request.getName()));
    }

    @PutMapping("/items/{id}/rename")
    public R<DriveItemVO> rename(@PathVariable Long id, @Validated @RequestBody RenameRequest request) {
        return R.ok(driveService.rename(id, request.getName()));
    }

    @PostMapping("/upload")
    public R<DriveItemVO> upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam(defaultValue = "0") Long parentId) {
        return R.ok(driveService.upload(file, parentId));
    }

    @GetMapping("/items/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        DriveItem item = driveService.requireFile(id);
        return FileResponseUtil.fileResponse(item, driveService.loadResource(item), false);
    }

    @GetMapping("/items/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable Long id) {
        DriveItem item = driveService.requireFile(id);
        return FileResponseUtil.fileResponse(item, driveService.loadResource(item), true);
    }

    /** 视频/音频在线播放：Range 分段流式返回，边下边播、可拖进度。 */
    @GetMapping("/items/{id}/stream")
    public ResponseEntity<StreamingResponseBody> stream(
            @PathVariable Long id,
            @RequestHeader(value = "Range", required = false) String range) throws java.io.IOException {
        DriveItem item = driveService.requireFile(id);
        return FileResponseUtil.streamResponse(item, driveService.loadResource(item), range);
    }

    @PostMapping("/items/batch-delete")
    public R<Void> batchDelete(@Validated @RequestBody BatchIdsRequest request) {
        driveService.batchDelete(request.getIds());
        return R.ok();
    }

    @GetMapping("/trash")
    public R<TrashListVO> trash() {
        return R.ok(driveService.trashList());
    }

    @PostMapping("/trash/restore")
    public R<Void> trashRestore(@Validated @RequestBody BatchIdsRequest request) {
        driveService.trashRestore(request.getIds());
        return R.ok();
    }

    @PostMapping("/trash/delete")
    public R<Void> trashDelete(@Validated @RequestBody BatchIdsRequest request) {
        driveService.trashDelete(request.getIds());
        return R.ok();
    }

    @PostMapping("/trash/empty")
    public R<Void> trashEmpty() {
        driveService.trashEmpty();
        return R.ok();
    }

    @GetMapping("/usage")
    public R<UsageVO> usage() {
        return R.ok(driveService.usage());
    }
}
