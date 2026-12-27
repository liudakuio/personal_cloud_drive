<!-- 我的分享页：分享列表、状态、下载次数、复制链接、取消分享。 -->
<template>
  <AppLayout title="我的分享">
    <div class="toolbar">
      <el-button :icon="Refresh" @click="load">刷新</el-button>
    </div>
    <el-table v-loading="loading" :data="shares">
      <el-table-column label="文件" min-width="200">
        <template #default="{ row }">
          <span class="name-cell">
            <el-icon :size="20" :color="row.isFolder ? '#e6a23c' : '#409eff'">
              <Folder v-if="row.isFolder" /><Document v-else />
            </el-icon>
            <span>{{ row.itemName }}</span>
          </span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.expired ? 'danger' : 'success'">{{ row.expired ? '已过期' : '有效' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="提取码" width="90">
        <template #default="{ row }">{{ row.hasExtractCode ? '有' : '无' }}</template>
      </el-table-column>
      <el-table-column label="下载次数" width="100" prop="downloadCount" />
      <el-table-column label="过期时间" width="170">
        <template #default="{ row }">{{ row.expireAt ? formatTime(row.expireAt) : '永久有效' }}</template>
      </el-table-column>
      <el-table-column label="创建时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="copyLink(row)">复制链接</el-button>
          <el-button link type="danger" @click="onCancel(row)">取消分享</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="还没有分享，去文件列表里分享吧" /></template>
    </el-table>
  </AppLayout>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Folder, Refresh } from '@element-plus/icons-vue'
import AppLayout from '@/components/AppLayout.vue'
import { deleteShare, listShares } from '@/api/share'
import { formatTime } from '@/utils/format'
import { copyText } from '@/utils/file'

const shares = ref([])
const loading = ref(false)

// 加载分享列表。
async function load() {
  loading.value = true
  try {
    shares.value = (await listShares()) || []
  } catch { /* 拦截器已提示 */ } finally {
    loading.value = false
  }
}
// 复制完整分享链接。
async function copyLink(row) {
  const ok = await copyText(`${location.origin}/share/${row.token}`)
  ElMessage[ok ? 'success' : 'error'](ok ? '链接已复制' : '复制失败，请手动复制')
}
// 取消分享（二次确认）。
async function onCancel(row) {
  const ok = await ElMessageBox.confirm(`确定取消「${row.itemName}」的分享吗？链接将立即失效。`, '取消分享', {
    type: 'warning', confirmButtonText: '取消分享', cancelButtonText: '保留'
  }).catch(() => false)
  if (!ok) return
  try {
    await deleteShare(row.id)
    ElMessage.success('分享已取消')
    load()
  } catch { /* 拦截器已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.toolbar { margin-bottom: 14px; }
.name-cell { display: flex; align-items: center; gap: 8px; word-break: break-all; }
</style>
