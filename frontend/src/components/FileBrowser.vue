<!-- 文件浏览器：网格/列表两种展示，支持多选和每项操作菜单（预览/下载/分享/重命名/删除）。 -->
<template>
  <div v-loading="loading" class="browser">
    <el-empty v-if="!loading && !items.length" description="这里空空如也" />

    <!-- 网格视图 -->
    <div v-else-if="viewMode === 'grid'" class="grid">
      <div
        v-for="item in items" :key="item.id"
        class="card" :class="{ selected: selectedIds.includes(item.id) }"
        @click="onCardClick(item)"
      >
        <el-checkbox
          v-if="selectionMode" class="card-check"
          :model-value="selectedIds.includes(item.id)"
          @click.stop @change="$emit('toggle-select', item)"
        />
        <el-icon :size="52" :color="iconColor(item)"><component :is="iconOf(item)" /></el-icon>
        <div class="card-name" :title="item.name">{{ item.name }}</div>
        <div class="card-meta">{{ metaText(item) }}</div>
        <el-dropdown v-if="actions.length" class="card-menu" trigger="click" @command="(cmd) => $emit('action', cmd, item)">
          <el-icon class="more" @click.stop><MoreFilled /></el-icon>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-for="a in actionDefsOf(item)" :key="a.cmd" :command="a.cmd" :divided="a.cmd === 'delete'">
                {{ a.label }}
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <!-- 列表视图 -->
    <table v-else class="list">
      <thead>
        <tr>
          <th v-if="selectionMode" class="col-check"></th>
          <th>名称</th><th class="col-size">大小</th><th class="col-time">修改时间</th>
          <th v-if="actions.length" class="col-actions">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.id" :class="{ selected: selectedIds.includes(item.id) }"
          @click="onCardClick(item)">
          <td v-if="selectionMode" class="col-check" @click.stop>
            <el-checkbox :model-value="selectedIds.includes(item.id)" @change="$emit('toggle-select', item)" />
          </td>
          <td>
            <span class="name-cell">
              <el-icon :size="22" :color="iconColor(item)"><component :is="iconOf(item)" /></el-icon>
              <span :title="item.name">{{ item.name }}</span>
            </span>
          </td>
          <td class="col-size">{{ item.isFolder ? '-' : formatSize(item.size) }}</td>
          <td class="col-time">{{ formatTime(item.updatedAt) }}</td>
          <td v-if="actions.length" class="col-actions" @click.stop>
            <el-button v-for="a in actionDefsOf(item)" :key="a.cmd" link :type="a.cmd === 'delete' ? 'danger' : 'primary'"
              @click="$emit('action', a.cmd, item)">{{ a.label }}</el-button>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup>
import { Document, Files, Folder, Headset, MoreFilled, Picture, VideoPlay } from '@element-plus/icons-vue'
import { formatSize, formatTime } from '@/utils/format'

const props = defineProps({
  items: { type: Array, default: () => [] },
  viewMode: { type: String, default: 'grid' },
  loading: { type: Boolean, default: false },
  selectionMode: { type: Boolean, default: false },
  selectedIds: { type: Array, default: () => [] },
  // 可用操作：preview/download/share/rename/delete，公开分享页只传前两个。
  actions: { type: Array, default: () => ['preview', 'download', 'share', 'rename', 'delete'] }
})
const emit = defineEmits(['open', 'toggle-select', 'action'])

const ACTION_LABELS = { preview: '预览', download: '下载', share: '分享', rename: '重命名', delete: '删除' }
// 每项的操作菜单：文件夹不显示预览/下载。
function actionDefsOf(item) {
  return props.actions
    .filter((cmd) => ACTION_LABELS[cmd] && !(item.isFolder && (cmd === 'preview' || cmd === 'download')))
    .map((cmd) => ({ cmd, label: ACTION_LABELS[cmd] }))
}

// 按分类选图标和颜色。
const CATEGORY_ICONS = { image: Picture, document: Document, video: VideoPlay, audio: Headset, other: Files }
const CATEGORY_COLORS = { image: '#67c23a', document: '#409eff', video: '#e6a23c', audio: '#9b59b6', other: '#909399' }
function iconOf(item) {
  return item.isFolder ? Folder : CATEGORY_ICONS[item.category] || Files
}
function iconColor(item) {
  return item.isFolder ? '#e6a23c' : CATEGORY_COLORS[item.category] || '#909399'
}
// 网格卡片下方的小字：文件夹显示子项数，文件显示大小。
function metaText(item) {
  if (item.isFolder) return item.childCount != null ? `${item.childCount} 项` : '文件夹'
  return formatSize(item.size)
}
// 点击卡片/行：选择模式下切换选中，否则打开（文件夹进入、文件预览由父级决定）。
function onCardClick(item) {
  if (props.selectionMode) emit('toggle-select', item)
  else emit('open', item)
}
</script>

<style scoped>
.browser { min-height: 240px; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 14px; }
.card {
  position: relative; display: flex; flex-direction: column; align-items: center; gap: 8px;
  padding: 22px 12px 16px; background: #fff; border: 1px solid #e4e7ed; border-radius: 10px;
  cursor: pointer; transition: box-shadow .15s, border-color .15s;
}
.card:hover { box-shadow: 0 4px 16px rgba(0, 0, 0, .08); }
.card.selected { border-color: #409eff; background: #ecf5ff; }
.card-check { position: absolute; top: 8px; left: 10px; }
.card-menu { position: absolute; top: 6px; right: 8px; }
.more { color: #909399; cursor: pointer; padding: 4px; }
.card-name {
  max-width: 100%; font-size: 14px; text-align: center; word-break: break-all;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.card-meta { font-size: 12px; color: #909399; }
.list { width: 100%; border-collapse: collapse; background: #fff; border-radius: 10px; overflow: hidden; }
.list th, .list td { padding: 10px 14px; text-align: left; font-size: 14px; border-bottom: 1px solid #ebeef5; }
.list th { color: #909399; font-weight: 500; background: #fafafa; }
.list tbody tr { cursor: pointer; }
.list tbody tr:hover { background: #f5f7fa; }
.list tbody tr.selected { background: #ecf5ff; }
.name-cell { display: flex; align-items: center; gap: 10px; word-break: break-all; }
.col-check { width: 40px; }
.col-size { width: 110px; color: #606266; }
.col-time { width: 160px; color: #606266; }
.col-actions { width: 220px; white-space: nowrap; }
</style>
