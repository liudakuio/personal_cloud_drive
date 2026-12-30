package com.ouwen.cloudrive.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.ouwen.cloudrive.common.FileResponseUtil;
import com.ouwen.cloudrive.common.R;
import com.ouwen.cloudrive.service.ShareService;
import com.ouwen.cloudrive.vo.DriveListVO;
import com.ouwen.cloudrive.vo.PublicShareVO;

import lombok.RequiredArgsConstructor;

/** 公开分享接口（免登录）：提取码通过请求头 X-Extract-Code 传递。 */
@RestController
@RequestMapping("/api/public/shares")
@RequiredArgsConstructor
public class PublicShareController {

    private final ShareService shareService;

    @GetMapping("/{token}")
    public R<PublicShareVO> info(@PathVariable String token) {
        return R.ok(shareService.publicInfo(token));
    }

    @GetMapping("/{token}/list")
    public R<DriveListVO> list(@PathVariable String token,
                               @RequestParam(required = false) Long parentId,
                               @RequestHeader(value = "X-Extract-Code", required = false) String extractCode) {
        return R.ok(shareService.publicList(token, parentId, extractCode));
    }

    @GetMapping("/{token}/download/{itemId}")
    public ResponseEntity<Resource> download(@PathVariable String token,
                                             @PathVariable Long itemId,
                                             @RequestParam(defaultValue = "false") boolean inline,
                                             @RequestHeader(value = "X-Extract-Code", required = false) String extractCode) {
        ShareService.PublicDownload download = shareService.publicDownload(token, itemId, inline, extractCode);
        return FileResponseUtil.fileResponse(download.item(), download.resource(), inline);
    }

    /** 分享页视频/音频在线播放：免登录，Range 分段流式返回；提取码可走 ?extractCode=。 */
    @GetMapping("/{token}/stream/{itemId}")
    public ResponseEntity<StreamingResponseBody> stream(
            @PathVariable String token,
            @PathVariable Long itemId,
            @RequestHeader(value = "Range", required = false) String range,
            @RequestHeader(value = "X-Extract-Code", required = false) String extractCodeHeader,
            @RequestParam(required = false) String extractCode) throws java.io.IOException {
        String code = extractCodeHeader != null ? extractCodeHeader : extractCode;
        ShareService.PublicDownload download = shareService.publicDownload(token, itemId, true, code);
        return FileResponseUtil.streamResponse(download.item(), download.resource(), range);
    }
}
