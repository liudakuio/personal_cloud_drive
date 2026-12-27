package com.ouwen.cloudrive.service;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import com.ouwen.cloudrive.entity.DriveItem;
import com.ouwen.cloudrive.vo.DriveItemVO;
import com.ouwen.cloudrive.vo.DriveListVO;
import com.ouwen.cloudrive.vo.TrashListVO;
import com.ouwen.cloudrive.vo.UsageVO;

/** 云盘服务：列表/搜索、新建、重命名、上传下载、回收站与用量。 */
public interface DriveService {

    DriveListVO list(Long parentId, String category, String keyword, String sortBy, String sortDir);

    DriveItemVO createFolder(Long parentId, String name);

    DriveItemVO rename(Long id, String name);

    DriveItemVO upload(MultipartFile file, Long parentId);

    /** 取文件实体（校验归属、未删除、是文件），供下载/预览用。 */
    DriveItem requireFile(Long id);

    Resource loadResource(DriveItem item);

    void batchDelete(List<Long> ids);

    TrashListVO trashList();

    void trashRestore(List<Long> ids);

    void trashDelete(List<Long> ids);

    void trashEmpty();

    UsageVO usage();

    /** 定时清理回收站超期项（含物理文件）。 */
    void cleanupExpiredTrash();

    /** 实体转 VO（含子项数统计）。 */
    DriveItemVO toVO(DriveItem item);
}
