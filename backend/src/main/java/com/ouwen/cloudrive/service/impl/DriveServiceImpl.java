package com.ouwen.cloudrive.service.impl;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ouwen.cloudrive.common.BizException;
import com.ouwen.cloudrive.common.UserContext;
import com.ouwen.cloudrive.config.DriveProperties;
import com.ouwen.cloudrive.entity.DriveItem;
import com.ouwen.cloudrive.entity.Share;
import com.ouwen.cloudrive.mapper.DriveItemMapper;
import com.ouwen.cloudrive.mapper.ShareMapper;
import com.ouwen.cloudrive.service.DriveService;
import com.ouwen.cloudrive.storage.StorageService;
import com.ouwen.cloudrive.util.CategoryUtil;
import com.ouwen.cloudrive.util.NameUtil;
import com.ouwen.cloudrive.util.TimeUtil;
import com.ouwen.cloudrive.vo.BreadcrumbVO;
import com.ouwen.cloudrive.vo.DriveItemVO;
import com.ouwen.cloudrive.vo.DriveListVO;
import com.ouwen.cloudrive.vo.TrashItemVO;
import com.ouwen.cloudrive.vo.TrashListVO;
import com.ouwen.cloudrive.vo.UsageVO;

import lombok.RequiredArgsConstructor;

/** 云盘服务实现：目录浏览/全盘搜索、上传下载、回收站整棵子树处理、用量统计。 */
@Service
@RequiredArgsConstructor
public class DriveServiceImpl implements DriveService {

    private static final long MAX_FILE_SIZE = 200L * 1024 * 1024;
    private static final Set<String> CATEGORIES = Set.of("all", "image", "document", "video", "audio", "other");

    private final DriveItemMapper driveItemMapper;
    private final ShareMapper shareMapper;
    private final StorageService storageService;
    private final DriveProperties properties;

    @Override
    public DriveListVO list(Long parentId, String category, String keyword, String sortBy, String sortDir) {
        Long userId = UserContext.getUserId();
        String cat = category == null || category.isBlank() ? "all" : category.trim().toLowerCase();
        if (!CATEGORIES.contains(cat)) {
            throw BizException.badRequest("分类参数错误");
        }
        String kw = keyword == null ? "" : keyword.trim();
        boolean searchMode = !kw.isEmpty() || !"all".equals(cat);

        LambdaQueryWrapper<DriveItem> query = new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getUserId, userId)
                .eq(DriveItem::getDeleted, 0);
        List<BreadcrumbVO> breadcrumb;
        if (searchMode) {
            // 全盘平铺搜索：只查未删除项
            if (!kw.isEmpty()) {
                query.like(DriveItem::getName, kw);
            }
            if (!"all".equals(cat)) {
                query.eq(DriveItem::getCategory, cat);
            }
            breadcrumb = List.of();
        } else {
            long pid = parentId == null ? 0L : parentId;
            if (pid != 0) {
                requireFolder(pid, userId);
            }
            query.eq(DriveItem::getParentId, pid);
            breadcrumb = buildBreadcrumb(pid, userId);
        }
        List<DriveItem> items = driveItemMapper.selectList(query);
        sortItems(items, sortBy, sortDir);
        return new DriveListVO(toVOList(items), breadcrumb);
    }

    @Override
    @Transactional
    public DriveItemVO createFolder(Long parentId, String name) {
        Long userId = UserContext.getUserId();
        long pid = parentId == null ? 0L : parentId;
        if (pid != 0) {
            requireFolder(pid, userId);
        }
        String validName = NameUtil.validate(name);
        DriveItem item = new DriveItem();
        item.setUserId(userId);
        item.setParentId(pid);
        item.setName(NameUtil.unique(validName, true, siblingNames(userId, pid, null)));
        item.setIsFolder(true);
        item.setSize(0L);
        item.setCategory("folder");
        item.setDeleted(0);
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());
        driveItemMapper.insert(item);
        return toVO(item);
    }

    @Override
    @Transactional
    public DriveItemVO rename(Long id, String name) {
        Long userId = UserContext.getUserId();
        DriveItem item = requireItem(id, userId);
        if (Objects.equals(item.getDeleted(), 1)) {
            throw BizException.badRequest("回收站中的文件不能重命名");
        }
        String validName = NameUtil.validate(name);
        item.setName(NameUtil.unique(validName, Boolean.TRUE.equals(item.getIsFolder()),
                siblingNames(userId, item.getParentId(), id)));
        driveItemMapper.updateById(item);
        return toVO(driveItemMapper.selectById(id));
    }

    @Override
    @Transactional
    public DriveItemVO upload(MultipartFile file, Long parentId) {
        Long userId = UserContext.getUserId();
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("请选择要上传的文件");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw BizException.badRequest("文件过大，单文件上限为 200MB");
        }
        long pid = parentId == null ? 0L : parentId;
        if (pid != 0) {
            requireFolder(pid, userId);
        }
        // 取原始文件名并去掉浏览器可能带上的路径
        String original = file.getOriginalFilename() == null ? "未命名文件" : file.getOriginalFilename();
        original = original.replace("\\", "/");
        original = original.substring(original.lastIndexOf('/') + 1);
        String validName = NameUtil.validate(original);
        String mimeType = CategoryUtil.guessMimeType(validName, file.getContentType());

        String storageKey;
        try {
            storageKey = storageService.save(file.getInputStream(), validName);
        } catch (IOException e) {
            throw BizException.badRequest("文件上传失败，请重试");
        }
        DriveItem item = new DriveItem();
        item.setUserId(userId);
        item.setParentId(pid);
        item.setName(NameUtil.unique(validName, false, siblingNames(userId, pid, null)));
        item.setIsFolder(false);
        item.setSize(file.getSize());
        item.setMimeType(mimeType);
        item.setCategory(CategoryUtil.categorize(mimeType, validName));
        item.setStorageKey(storageKey);
        item.setDeleted(0);
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());
        try {
            driveItemMapper.insert(item);
        } catch (RuntimeException e) {
            storageService.delete(storageKey);
            throw e;
        }
        return toVO(item);
    }

    @Override
    public DriveItem requireFile(Long id) {
        DriveItem item = requireItem(id, UserContext.getUserId());
        if (Boolean.TRUE.equals(item.getIsFolder())) {
            throw BizException.badRequest("文件夹不能直接下载");
        }
        if (Objects.equals(item.getDeleted(), 1)) {
            throw BizException.notFound("文件不存在或已被删除");
        }
        return item;
    }

    @Override
    public Resource loadResource(DriveItem item) {
        return storageService.load(item.getStorageKey());
    }

    @Override
    @Transactional
    public void batchDelete(List<Long> ids) {
        Long userId = UserContext.getUserId();
        List<DriveItem> roots = resolveTopItems(ids, userId, false);
        LocalDateTime now = LocalDateTime.now();
        for (DriveItem root : roots) {
            // 整棵子树标记删除，子项 trash_root_id 指向顶层项
            for (DriveItem node : collectSubtree(root, userId)) {
                driveItemMapper.update(null, new LambdaUpdateWrapper<DriveItem>()
                        .eq(DriveItem::getId, node.getId())
                        .set(DriveItem::getDeleted, 1)
                        .set(DriveItem::getDeletedAt, now)
                        .set(DriveItem::getTrashRootId, root.getId()));
            }
        }
    }

    @Override
    public TrashListVO trashList() {
        Long userId = UserContext.getUserId();
        List<DriveItem> tops = driveItemMapper.selectList(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getUserId, userId)
                .eq(DriveItem::getDeleted, 1)
                .apply("trash_root_id = id")
                .orderByDesc(DriveItem::getDeletedAt));
        List<TrashItemVO> result = new ArrayList<>();
        for (DriveItem item : tops) {
            TrashItemVO vo = new TrashItemVO();
            copyToVO(item, vo, childCount(item));
            vo.setDeletedAt(TimeUtil.format(item.getDeletedAt()));
            vo.setExpireAt(item.getDeletedAt() == null ? null
                    : TimeUtil.format(item.getDeletedAt().plusDays(properties.getTrashRetentionDays())));
            result.add(vo);
        }
        return new TrashListVO(result);
    }

    @Override
    @Transactional
    public void trashRestore(List<Long> ids) {
        Long userId = UserContext.getUserId();
        for (Long rootId : resolveTrashRootIds(ids, userId)) {
            DriveItem root = driveItemMapper.selectById(rootId);
            if (root == null) {
                continue;
            }
            // 原父文件夹不存在或在回收站时还原到根目录
            long targetParent = root.getParentId() == null ? 0L : root.getParentId();
            if (targetParent != 0) {
                DriveItem parent = driveItemMapper.selectById(targetParent);
                if (parent == null || Objects.equals(parent.getDeleted(), 1)
                        || !Boolean.TRUE.equals(parent.getIsFolder())) {
                    targetParent = 0L;
                }
            }
            String restoredName = NameUtil.unique(root.getName(), Boolean.TRUE.equals(root.getIsFolder()),
                    siblingNames(userId, targetParent, rootId));
            driveItemMapper.update(null, new LambdaUpdateWrapper<DriveItem>()
                    .eq(DriveItem::getTrashRootId, rootId)
                    .set(DriveItem::getDeleted, 0)
                    .set(DriveItem::getDeletedAt, null)
                    .set(DriveItem::getTrashRootId, null));
            driveItemMapper.update(null, new LambdaUpdateWrapper<DriveItem>()
                    .eq(DriveItem::getId, rootId)
                    .set(DriveItem::getParentId, targetParent)
                    .set(DriveItem::getName, restoredName));
        }
    }

    @Override
    @Transactional
    public void trashDelete(List<Long> ids) {
        Long userId = UserContext.getUserId();
        for (Long rootId : resolveTrashRootIds(ids, userId)) {
            permanentlyDelete(rootId, userId);
        }
    }

    @Override
    @Transactional
    public void trashEmpty() {
        Long userId = UserContext.getUserId();
        for (Long rootId : trashRootIds(userId, null)) {
            permanentlyDelete(rootId, userId);
        }
    }

    @Override
    public UsageVO usage() {
        Long userId = UserContext.getUserId();
        List<DriveItem> all = driveItemMapper.selectList(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getUserId, userId)
                .select(DriveItem::getIsFolder, DriveItem::getSize, DriveItem::getDeleted));
        long used = 0;
        long trash = 0;
        long files = 0;
        long folders = 0;
        for (DriveItem item : all) {
            long size = item.getSize() == null ? 0 : item.getSize();
            if (Objects.equals(item.getDeleted(), 1)) {
                if (!Boolean.TRUE.equals(item.getIsFolder())) {
                    trash += size;
                }
            } else if (Boolean.TRUE.equals(item.getIsFolder())) {
                folders++;
            } else {
                files++;
                used += size;
            }
        }
        return new UsageVO(used, files, folders, trash, properties.getTotalBytes());
    }

    @Override
    @Transactional
    public void cleanupExpiredTrash() {
        LocalDateTime deadline = LocalDateTime.now().minusDays(properties.getTrashRetentionDays());
        List<DriveItem> expired = driveItemMapper.selectList(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getDeleted, 1)
                .apply("trash_root_id = id")
                .lt(DriveItem::getDeletedAt, deadline)
                .select(DriveItem::getId, DriveItem::getUserId));
        for (DriveItem root : expired) {
            permanentlyDelete(root.getId(), root.getUserId());
        }
    }

    @Override
    public DriveItemVO toVO(DriveItem item) {
        DriveItemVO vo = new DriveItemVO();
        copyToVO(item, vo, childCount(item));
        return vo;
    }

    // ---------- 内部工具方法 ----------

    /** 彻底删除一个回收站顶层项的整棵子树（含物理文件与相关分享）。 */
    private void permanentlyDelete(Long rootId, Long userId) {
        List<DriveItem> nodes = driveItemMapper.selectList(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getUserId, userId)
                .eq(DriveItem::getTrashRootId, rootId));
        if (nodes.isEmpty()) {
            return;
        }
        List<Long> nodeIds = nodes.stream().map(DriveItem::getId).toList();
        shareMapper.delete(new LambdaQueryWrapper<Share>().in(Share::getItemId, nodeIds));
        for (DriveItem node : nodes) {
            if (!Boolean.TRUE.equals(node.getIsFolder())) {
                storageService.delete(node.getStorageKey());
            }
        }
        driveItemMapper.delete(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getUserId, userId)
                .eq(DriveItem::getTrashRootId, rootId));
    }

    /** 把传入 ids 归一为回收站顶层 id 集合（去重）。 */
    private List<Long> resolveTrashRootIds(List<Long> ids, Long userId) {
        Set<Long> rootIds = new LinkedHashSet<>();
        for (Long id : ids) {
            DriveItem item = driveItemMapper.selectOne(new LambdaQueryWrapper<DriveItem>()
                    .eq(DriveItem::getId, id)
                    .eq(DriveItem::getUserId, userId));
            if (item == null || !Objects.equals(item.getDeleted(), 1)) {
                throw BizException.notFound("回收站中不存在该文件");
            }
            rootIds.add(item.getTrashRootId() == null ? item.getId() : item.getTrashRootId());
        }
        return new ArrayList<>(rootIds);
    }

    private List<Long> trashRootIds(Long userId, LocalDateTime before) {
        LambdaQueryWrapper<DriveItem> query = new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getUserId, userId)
                .eq(DriveItem::getDeleted, 1)
                .apply("trash_root_id = id")
                .select(DriveItem::getId);
        if (before != null) {
            query.lt(DriveItem::getDeletedAt, before);
        }
        return driveItemMapper.selectList(query).stream().map(DriveItem::getId).toList();
    }

    /** 批量删除时只保留顶层项（父子同时选中时子项随父项一起处理）。 */
    private List<DriveItem> resolveTopItems(List<Long> ids, Long userId, boolean includeDeleted) {
        Map<Long, DriveItem> byId = new HashMap<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            DriveItem item = requireItem(id, userId);
            if (!includeDeleted && Objects.equals(item.getDeleted(), 1)) {
                throw BizException.badRequest("文件已在回收站中");
            }
            byId.put(id, item);
        }
        List<DriveItem> roots = new ArrayList<>();
        for (DriveItem item : byId.values()) {
            boolean hasAncestorSelected = false;
            Long parentId = item.getParentId();
            Set<Long> seen = new HashSet<>();
            while (parentId != null && parentId != 0 && seen.add(parentId)) {
                if (byId.containsKey(parentId)) {
                    hasAncestorSelected = true;
                    break;
                }
                DriveItem parent = driveItemMapper.selectById(parentId);
                parentId = parent == null ? null : parent.getParentId();
            }
            if (!hasAncestorSelected) {
                roots.add(item);
            }
        }
        return roots;
    }

    /** BFS 收集整棵子树（含根节点本身）。 */
    private List<DriveItem> collectSubtree(DriveItem root, Long userId) {
        List<DriveItem> result = new ArrayList<>();
        Deque<DriveItem> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            DriveItem current = queue.poll();
            result.add(current);
            if (Boolean.TRUE.equals(current.getIsFolder())) {
                queue.addAll(driveItemMapper.selectList(new LambdaQueryWrapper<DriveItem>()
                        .eq(DriveItem::getUserId, userId)
                        .eq(DriveItem::getParentId, current.getId())
                        .eq(DriveItem::getDeleted, 0)));
            }
        }
        return result;
    }

    private DriveItem requireItem(Long id, Long userId) {
        DriveItem item = driveItemMapper.selectOne(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getId, id)
                .eq(DriveItem::getUserId, userId));
        if (item == null) {
            throw BizException.notFound("文件不存在");
        }
        return item;
    }

    private DriveItem requireFolder(Long id, Long userId) {
        DriveItem item = requireItem(id, userId);
        if (!Boolean.TRUE.equals(item.getIsFolder()) || Objects.equals(item.getDeleted(), 1)) {
            throw BizException.notFound("文件夹不存在");
        }
        return item;
    }

    private Set<String> siblingNames(Long userId, Long parentId, Long excludeId) {
        LambdaQueryWrapper<DriveItem> query = new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getUserId, userId)
                .eq(DriveItem::getParentId, parentId)
                .eq(DriveItem::getDeleted, 0)
                .select(DriveItem::getName);
        if (excludeId != null) {
            query.ne(DriveItem::getId, excludeId);
        }
        return driveItemMapper.selectList(query).stream()
                .map(DriveItem::getName).collect(Collectors.toSet());
    }

    /** 面包屑：祖先链 -> 当前文件夹（不含根目录，前端自己加根目录一格）。 */
    private List<BreadcrumbVO> buildBreadcrumb(Long folderId, Long userId) {
        List<BreadcrumbVO> path = new ArrayList<>();
        Long current = folderId;
        Set<Long> seen = new HashSet<>();
        while (current != null && current != 0 && seen.add(current)) {
            DriveItem item = requireFolder(current, userId);
            path.add(new BreadcrumbVO(item.getId(), item.getName()));
            current = item.getParentId();
        }
        Collections.reverse(path);
        return path;
    }

    private void sortItems(List<DriveItem> items, String sortBy, String sortDir) {
        boolean asc = "asc".equalsIgnoreCase(sortDir);
        Comparator<DriveItem> comparator = switch (sortBy == null ? "updatedAt" : sortBy) {
            case "name" -> Comparator.comparing(DriveItem::getName, String.CASE_INSENSITIVE_ORDER);
            case "size" -> Comparator.comparing(i -> i.getSize() == null ? 0L : i.getSize());
            default -> Comparator.comparing(DriveItem::getUpdatedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()));
        };
        if (!asc) {
            comparator = comparator.reversed();
        }
        // 文件夹始终排在文件前面
        items.sort(Comparator.comparing((DriveItem i) -> !Boolean.TRUE.equals(i.getIsFolder()))
                .thenComparing(comparator));
    }

    private long childCount(DriveItem item) {
        if (!Boolean.TRUE.equals(item.getIsFolder())) {
            return 0;
        }
        Long count = driveItemMapper.selectCount(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getParentId, item.getId())
                .eq(DriveItem::getDeleted, 0));
        return count == null ? 0 : count;
    }

    /** 批量转 VO：一次查出所有文件夹的子项数，避免 N+1。 */
    private List<DriveItemVO> toVOList(List<DriveItem> items) {
        List<Long> folderIds = items.stream()
                .filter(i -> Boolean.TRUE.equals(i.getIsFolder()))
                .map(DriveItem::getId).toList();
        Map<Long, Long> counts = new HashMap<>();
        if (!folderIds.isEmpty()) {
            List<DriveItem> children = driveItemMapper.selectList(new LambdaQueryWrapper<DriveItem>()
                    .in(DriveItem::getParentId, folderIds)
                    .eq(DriveItem::getDeleted, 0)
                    .select(DriveItem::getParentId));
            for (DriveItem child : children) {
                counts.merge(child.getParentId(), 1L, Long::sum);
            }
        }
        List<DriveItemVO> result = new ArrayList<>();
        for (DriveItem item : items) {
            DriveItemVO vo = new DriveItemVO();
            copyToVO(item, vo, counts.getOrDefault(item.getId(), 0L));
            result.add(vo);
        }
        return result;
    }

    private void copyToVO(DriveItem item, DriveItemVO vo, long childCount) {
        vo.setId(item.getId());
        vo.setParentId(item.getParentId());
        vo.setName(item.getName());
        vo.setIsFolder(Boolean.TRUE.equals(item.getIsFolder()));
        vo.setSize(item.getSize() == null ? 0L : item.getSize());
        vo.setMimeType(item.getMimeType());
        vo.setCategory(item.getCategory());
        vo.setChildCount(childCount);
        vo.setCreatedAt(TimeUtil.format(item.getCreatedAt()));
        vo.setUpdatedAt(TimeUtil.format(item.getUpdatedAt()));
    }
}
