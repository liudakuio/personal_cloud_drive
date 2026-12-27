package com.ouwen.cloudrive.service;

import java.util.List;

import org.springframework.core.io.Resource;

import com.ouwen.cloudrive.dto.CreateShareRequest;
import com.ouwen.cloudrive.entity.DriveItem;
import com.ouwen.cloudrive.vo.DriveListVO;
import com.ouwen.cloudrive.vo.PublicShareVO;
import com.ouwen.cloudrive.vo.ShareVO;

/** 分享服务：创建/列表/取消分享，以及免登录的公开访问。 */
public interface ShareService {

    ShareVO create(CreateShareRequest request);

    List<ShareVO> listMine();

    void delete(Long id);

    /** 公开信息：分享不存在或过期抛 404。 */
    PublicShareVO publicInfo(String token);

    /** 公开列表：校验提取码（错抛 403），只能浏览分享子树。 */
    DriveListVO publicList(String token, Long parentId, String extractCode);

    /** 公开下载：校验提取码与子树范围，inline=false 时下载数 +1。 */
    PublicDownload publicDownload(String token, Long itemId, boolean inline, String extractCode);

    /** 公开下载结果：文件实体 + 文件流。 */
    record PublicDownload(DriveItem item, Resource resource) {
    }
}
