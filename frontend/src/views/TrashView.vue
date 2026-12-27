<!-- 回收站页：还原、彻底删除、清空、批量操作，显示过期时间。 -->
<template>
  <AppLayout title="回收站">
    <div class="toolbar">
      <el-button type="primary" :disabled="!selectedIds.length" @click="onRestore(selectedIds)">
        还原所选（{{ selectedIds.length }}）
      </el-button>
      <el-button type="danger" :disabled="!selectedIds.length" @click="onDelete(selectedIds)">
        彻底删除所选
      </el-button>
      <el-button :disabled="!items.length" @click="onEmpty">清空回收站</el-button>
      <span class="tip">回收站文件过期后将自动彻底删除</span>
    </div>

    <el-table v-loading="loading" :data="items" @selection-change="onSelectionChange">
      <el-table-column type="selection" width="48" />
      <el-table-column label="名称" min-width="220">
        <template #default="{ row }">
          <span class="name-cell">
            <el-icon :size="20" :color="row.isFolder ? '#e6a23c' : '#409eff'">
              <Folder v-if="row.isFolder" /><Document v-else />
            </el-icon>
            <span>{{ row.name }}</span>
          </span>
        </template>
      </el-table-column>
      <el-table-column label="大小" width="110">
        <template #default="{ row }">{{ row.isFolder ? '-' : formatSize(row.size) }}</template>
      </el-table-column>
      <el-table-column label="删除时间" width="170">
        <template #default="{ row }">{{ formatTime(row.deletedAt) }}</template>
      </el-table-column>
      <el-table-column label="过期时间" width="200">
        <template #default="{ row }">
          {{ formatTime(row.expireAt) }}
          <el-tag v-if="daysUntil(row.expireAt) !== null" size="small" type="warning" class="expire-tag">
            {{ daysUntil(row.expireAt) }} 天后删除
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="onRestore([row.id])">还原</el-button>
          <el-button link type="danger" @click="onDelete([row.id])">彻底删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="回收站是空的" /></template>
    </el-table>
  </AppLayout>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Document, Folder } from '@element-plus/icons-vue'
import AppLayout from '@/components/AppLayout.vue'
import { deleteTrash, emptyTrash, listTrash, restoreTrash } from '@/api/drive'
import { daysUntil, formatSize, formatTime } from '@/utils/format'
import { refreshUsage } from '@/utils/file'

const items = ref([])
const loading = ref(false)
const selectedIds = ref([])

// 加载回收站列表。
async function load() {
  loading.value = true
  try {
    const data = await listTrash()
    items.value = data.items || []
    selectedIds.value = []
  } catch { /* 拦截器已提示 */ } finally {
    loading.value = false
  }
}
function onSelectionChange(rows) {
  selectedIds.value = rows.map((r) => r.id)
}

// 还原文件到原位置。
async function onRestore(ids) {
  try {
    await restoreTrash(ids)
    ElMessage.success('已还原')
    load()
    refreshUsage()
  } catch { /* 拦截器已提示 */ }
}
// 彻底删除（不可恢复，二次确认）。
async function onDelete(ids) {
  const ok = await ElMessageBox.confirm(
    `确定彻底删除这 ${ids.length} 项吗？此操作不可恢复。`, '彻底删除', {
      type: 'warning', confirmButtonText: '彻底删除', cancelButtonText: '取消'
    }).catch(() => false)
  if (!ok) return
  try {
    await deleteTrash(ids)
    ElMessage.success('已彻底删除')
    load()
    refreshUsage()
  } catch { /* 拦截器已提示 */ }
}
// 清空回收站（二次确认）。
async function onEmpty() {
  const ok = await ElMessageBox.confirm('确定清空回收站吗？所有文件将被彻底删除，不可恢复。', '清空回收站', {
    type: 'warning', confirmButtonText: '清空', cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await emptyTrash()
    ElMessage.success('回收站已清空')
    load()
    refreshUsage()
  } catch { /* 拦截器已提示 */ }
}

onMounted(load)
</script>

<style scoped>
.toolbar { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-bottom: 14px; }
.tip { margin-left: 8px; font-size: 13px; color: #909399; }
.name-cell { display: flex; align-items: center; gap: 8px; word-break: break-all; }
.expire-tag { margin-left: 6px; }
</style>
