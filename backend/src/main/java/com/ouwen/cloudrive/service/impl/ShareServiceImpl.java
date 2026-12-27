package com.ouwen.cloudrive.service.impl;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ouwen.cloudrive.common.BizException;
import com.ouwen.cloudrive.common.UserContext;
import com.ouwen.cloudrive.dto.CreateShareRequest;
import com.ouwen.cloudrive.entity.DriveItem;
import com.ouwen.cloudrive.entity.Share;
import com.ouwen.cloudrive.mapper.DriveItemMapper;
import com.ouwen.cloudrive.mapper.ShareMapper;
import com.ouwen.cloudrive.service.DriveService;
import com.ouwen.cloudrive.service.ShareService;
import com.ouwen.cloudrive.storage.StorageService;
import com.ouwen.cloudrive.util.TimeUtil;
import com.ouwen.cloudrive.vo.BreadcrumbVO;
import com.ouwen.cloudrive.vo.DriveItemVO;
import com.ouwen.cloudrive.vo.DriveListVO;
import com.ouwen.cloudrive.vo.PublicShareVO;
import com.ouwen.cloudrive.vo.ShareVO;

import lombok.RequiredArgsConstructor;

/** 分享服务实现：token 随机串、提取码 BCrypt 存储、公开访问限定在分享子树内。 */
@Service
@RequiredArgsConstructor
public class ShareServiceImpl implements ShareService {

    private static final String TOKEN_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ShareMapper shareMapper;
    private final DriveItemMapper driveItemMapper;
    private final DriveService driveService;
    private final StorageService storageService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    @Transactional
    public ShareVO create(CreateShareRequest request) {
        Long userId = UserContext.getUserId();
        DriveItem item = requireOwnedItem(request.getItemId(), userId);
        if (Objects.equals(item.getDeleted(), 1)) {
            throw BizException.badRequest("回收站中的文件不能分享");
        }
        Share share = new Share();
        share.setUserId(userId);
        share.setItemId(item.getId());
        share.setToken(generateToken());
        if (request.getExtractCode() != null && !request.getExtractCode().isBlank()) {
            share.setExtractCode(passwordEncoder.encode(request.getExtractCode().trim()));
        }
        // expireDays 为空或 0 表示永久有效
        if (request.getExpireDays() != null && request.getExpireDays() > 0) {
            share.setExpireAt(LocalDateTime.now().plusDays(request.getExpireDays()));
        }
        share.setDownloadCount(0L);
        shareMapper.insert(share);
        return toVO(shareMapper.selectById(share.getId()), item);
    }

    @Override
    public List<ShareVO> listMine() {
        Long userId = UserContext.getUserId();
        List<Share> shares = shareMapper.selectList(new LambdaQueryWrapper<Share>()
                .eq(Share::getUserId, userId)
                .orderByDesc(Share::getCreatedAt));
        List<ShareVO> result = new ArrayList<>();
        for (Share share : shares) {
            DriveItem item = driveItemMapper.selectById(share.getItemId());
            result.add(toVO(share, item));
        }
        return result;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Long userId = UserContext.getUserId();
        Share share = shareMapper.selectOne(new LambdaQueryWrapper<Share>()
                .eq(Share::getId, id)
                .eq(Share::getUserId, userId));
        if (share == null) {
            throw BizException.notFound("分享不存在");
        }
        shareMapper.deleteById(id);
    }

    @Override
    public PublicShareVO publicInfo(String token) {
        Share share = requireValidShare(token);
        DriveItem item = requireSharedItem(share);
        PublicShareVO vo = new PublicShareVO();
        vo.setItemId(item.getId());
        vo.setItemName(item.getName());
        vo.setIsFolder(Boolean.TRUE.equals(item.getIsFolder()));
        vo.setSize(item.getSize() == null ? 0L : item.getSize());
        vo.setHasExtractCode(share.getExtractCode() != null);
        vo.setExpireAt(TimeUtil.format(share.getExpireAt()));
        return vo;
    }

    @Override
    public DriveListVO publicList(String token, Long parentId, String extractCode) {
        Share share = requireValidShare(token);
        checkExtractCode(share, extractCode);
        DriveItem shared = requireSharedItem(share);

        if (!Boolean.TRUE.equals(shared.getIsFolder())) {
            // 分享的是单个文件：items 只含该文件
            return new DriveListVO(List.of(driveService.toVO(shared)), List.of());
        }
        long pid = parentId == null || parentId == 0 ? shared.getId() : parentId;
        DriveItem current = driveItemMapper.selectById(pid);
        if (current == null || !Boolean.TRUE.equals(current.getIsFolder())
                || Objects.equals(current.getDeleted(), 1)
                || !isInSubtree(current, shared.getId())) {
            throw BizException.notFound("文件夹不存在");
        }
        List<DriveItem> children = driveItemMapper.selectList(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getParentId, pid)
                .eq(DriveItem::getDeleted, 0)
                .orderByDesc(DriveItem::getIsFolder)
                .orderByDesc(DriveItem::getUpdatedAt));
        List<DriveItemVO> items = new ArrayList<>();
        for (DriveItem child : children) {
            items.add(driveService.toVO(child));
        }
        return new DriveListVO(items, buildShareBreadcrumb(current, shared));
    }

    @Override
    @Transactional
    public PublicDownload publicDownload(String token, Long itemId, boolean inline, String extractCode) {
        Share share = requireValidShare(token);
        checkExtractCode(share, extractCode);
        DriveItem shared = requireSharedItem(share);
        DriveItem item = driveItemMapper.selectById(itemId);
        if (item == null || Boolean.TRUE.equals(item.getIsFolder())
                || Objects.equals(item.getDeleted(), 1)
                || !isInSubtree(item, shared.getId())) {
            throw BizException.notFound("文件不存在");
        }
        if (!inline) {
            shareMapper.update(null, new LambdaUpdateWrapper<Share>()
                    .eq(Share::getId, share.getId())
                    .setSql("download_count = download_count + 1"));
        }
        return new PublicDownload(item, storageService.load(item.getStorageKey()));
    }

    // ---------- 内部工具方法 ----------

    /** 按 token 查分享，不存在或已过期统一返回 404。 */
    private Share requireValidShare(String token) {
        Share share = shareMapper.selectOne(new LambdaQueryWrapper<Share>()
                .eq(Share::getToken, token));
        if (share == null) {
            throw BizException.notFound("分享不存在或已被取消");
        }
        if (share.getExpireAt() != null && share.getExpireAt().isBefore(LocalDateTime.now())) {
            throw BizException.notFound("分享已过期");
        }
        return share;
    }

    private DriveItem requireSharedItem(Share share) {
        DriveItem item = driveItemMapper.selectById(share.getItemId());
        if (item == null || Objects.equals(item.getDeleted(), 1)) {
            throw BizException.notFound("分享的文件不存在或已被删除");
        }
        return item;
    }

    private void checkExtractCode(Share share, String extractCode) {
        if (share.getExtractCode() == null) {
            return;
        }
        if (extractCode == null || extractCode.isBlank()
                || !passwordEncoder.matches(extractCode.trim(), share.getExtractCode())) {
            throw BizException.forbidden("提取码错误");
        }
    }

    /** 判断 item 是否在分享子树内（含分享根节点本身），沿父链向上追溯。 */
    private boolean isInSubtree(DriveItem item, Long shareRootId) {
        DriveItem current = item;
        Set<Long> seen = new HashSet<>();
        while (current != null && seen.add(current.getId())) {
            if (Objects.equals(current.getId(), shareRootId)) {
                return true;
            }
            Long parentId = current.getParentId();
            if (parentId == null || parentId == 0) {
                return false;
            }
            current = driveItemMapper.selectById(parentId);
            if (current != null && Objects.equals(current.getDeleted(), 1)) {
                return false;
            }
        }
        return false;
    }

    /** 面包屑：分享根目录 -> … -> 当前文件夹。 */
    private List<BreadcrumbVO> buildShareBreadcrumb(DriveItem current, DriveItem shared) {
        List<BreadcrumbVO> path = new ArrayList<>();
        DriveItem node = current;
        Set<Long> seen = new HashSet<>();
        // 不含分享根目录本身（前端自己加根目录一格）
        while (node != null && !Objects.equals(node.getId(), shared.getId())
                && seen.add(node.getId())) {
            path.add(new BreadcrumbVO(node.getId(), node.getName()));
            node = driveItemMapper.selectById(node.getParentId());
        }
        Collections.reverse(path);
        return path;
    }

    private DriveItem requireOwnedItem(Long id, Long userId) {
        DriveItem item = driveItemMapper.selectOne(new LambdaQueryWrapper<DriveItem>()
                .eq(DriveItem::getId, id)
                .eq(DriveItem::getUserId, userId));
        if (item == null) {
            throw BizException.notFound("文件不存在");
        }
        return item;
    }

    /** 生成 24 位随机 token。 */
    private String generateToken() {
        StringBuilder sb = new StringBuilder(24);
        for (int i = 0; i < 24; i++) {
            sb.append(TOKEN_CHARS.charAt(RANDOM.nextInt(TOKEN_CHARS.length())));
        }
        return sb.toString();
    }

    private ShareVO toVO(Share share, DriveItem item) {
        ShareVO vo = new ShareVO();
        vo.setId(share.getId());
        vo.setToken(share.getToken());
        vo.setItemId(share.getItemId());
        vo.setItemName(item == null ? "" : item.getName());
        vo.setIsFolder(item != null && Boolean.TRUE.equals(item.getIsFolder()));
        vo.setHasExtractCode(share.getExtractCode() != null);
        vo.setExpireAt(TimeUtil.format(share.getExpireAt()));
        vo.setDownloadCount(share.getDownloadCount() == null ? 0L : share.getDownloadCount());
        vo.setCreatedAt(TimeUtil.format(share.getCreatedAt()));
        vo.setExpired(share.getExpireAt() != null && share.getExpireAt().isBefore(LocalDateTime.now()));
        return vo;
    }
}
