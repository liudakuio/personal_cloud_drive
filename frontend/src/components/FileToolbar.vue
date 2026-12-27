<!-- 文件工具栏：上传/新建文件夹、搜索、排序、视图切换、批量选择操作。 -->
<template>
  <div class="toolbar">
    <div class="toolbar-left">
      <el-button type="primary" :icon="Upload" @click="$emit('upload')">上传文件</el-button>
      <el-button :icon="FolderAdd" @click="$emit('create-folder')">新建文件夹</el-button>
      <template v-if="selectionMode">
        <el-button @click="$emit('select-all')">全选</el-button>
        <el-button type="danger" :disabled="!selectedCount" @click="$emit('batch-delete')">
          删除所选（{{ selectedCount }}）
        </el-button>
        <el-button @click="$emit('exit-selection')">取消选择</el-button>
      </template>
      <el-button v-else :icon="CircleCheck" @click="$emit('enter-selection')">批量选择</el-button>
    </div>
    <div class="toolbar-right">
      <el-input
        :model-value="keyword"
        class="search"
        placeholder="搜索文件名"
        clearable
        :prefix-icon="Search"
        @update:model-value="$emit('update:keyword', $event)"
        @keyup.enter="$emit('search')"
        @clear="$emit('search')"
      />
      <el-select :model-value="sortBy" class="sort" @update:model-value="$emit('update:sortBy', $event)">
        <el-option label="按时间" value="updatedAt" />
        <el-option label="按名称" value="name" />
        <el-option label="按大小" value="size" />
      </el-select>
      <el-button :icon="sortDir === 'desc' ? SortDown : SortUp" title="切换升降序"
        @click="$emit('update:sortDir', sortDir === 'desc' ? 'asc' : 'desc')" />
      <el-button-group>
        <el-button :icon="Grid" :type="viewMode === 'grid' ? 'primary' : ''" title="网格视图"
          @click="$emit('update:viewMode', 'grid')" />
        <el-button :icon="List" :type="viewMode === 'list' ? 'primary' : ''" title="列表视图"
          @click="$emit('update:viewMode', 'list')" />
      </el-button-group>
    </div>
  </div>
</template>

<script setup>
import { CircleCheck, FolderAdd, Grid, List, Search, SortDown, SortUp, Upload } from '@element-plus/icons-vue'

defineProps({
  keyword: { type: String, default: '' },
  sortBy: { type: String, default: 'updatedAt' },
  sortDir: { type: String, default: 'desc' },
  viewMode: { type: String, default: 'grid' },
  selectionMode: { type: Boolean, default: false },
  selectedCount: { type: Number, default: 0 }
})
defineEmits([
  'update:keyword', 'update:sortBy', 'update:sortDir', 'update:viewMode',
  'search', 'upload', 'create-folder', 'enter-selection', 'exit-selection', 'select-all', 'batch-delete'
])
</script>

<style scoped>
.toolbar { display: flex; flex-wrap: wrap; gap: 12px; justify-content: space-between; margin-bottom: 14px; }
.toolbar-left, .toolbar-right { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
.search { width: 200px; }
.sort { width: 100px; }
</style>
