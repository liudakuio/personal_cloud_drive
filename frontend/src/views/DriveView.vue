<!-- 云盘主页：面包屑、搜索排序、上传（选择+拖拽）、新建/重命名/删除、批量选择、预览、分享。 -->
<template>
  <AppLayout :title="categoryLabel">
    <div
      class="drive" :class="{ dragging }"
      @dragenter.prevent="dragging = true"
      @dragover.prevent
      @dragleave="onDragLeave"
      @drop.prevent="onDrop"
    >
      <div v-if="dragging" class="drop-mask">松开鼠标，上传到当前文件夹</div>

      <FileToolbar
        v-model:keyword="keyword" v-model:sort-by="sortBy" v-model:sort-dir="sortDir"
        v-model:view-mode="viewMode" :selection-mode="selectionMode" :selected-count="selectedIds.length"
        @search="load" @upload="pickFiles" @create-folder="onCreateFolder"
        @enter-selection="selectionMode = true" @exit-selection="exitSelection"
        @select-all="selectAll" @batch-delete="onBatchDelete"
      />

      <el-breadcrumb class="breadcrumb" separator="/">
        <el-breadcrumb-item>
          <a @click="goToCrumb(0)">{{ category === 'all' ? '全部文件' : categoryLabel }}</a>
        </el-breadcrumb-item>
        <el-breadcrumb-item v-for="crumb in breadcrumb" :key="crumb.id">
          <a @click="goToCrumb(crumb.id)">{{ crumb.name }}</a>
        </el-breadcrumb-item>
      </el-breadcrumb>

      <FileBrowser
        :items="items" :view-mode="viewMode" :loading="loading"
        :selection-mode="selectionMode" :selected-ids="selectedIds"
        @open="onOpen" @toggle-select="toggleSelect" @action="onAction"
      />

      <input ref="fileInput" type="file" multiple hidden @change="onFilesPicked" />
    </div>

    <UploadPanel :tasks="uploadTasks" @cancel="cancelUpload" @remove="removeTask" @clear-finished="clearFinished" />
    <PreviewDialog v-model="previewVisible" :item="currentItem" :loader="(item) => previewItem(item.id)" :stream-url="(item) => streamItemUrl(item.id)" @download="onDownload" />
    <ShareDialog v-model="shareVisible" :item="currentItem" />
  </AppLayout>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import AppLayout from '@/components/AppLayout.vue'
import FileToolbar from '@/components/FileToolbar.vue'
import FileBrowser from '@/components/FileBrowser.vue'
import UploadPanel from '@/components/UploadPanel.vue'
import PreviewDialog from '@/components/PreviewDialog.vue'
import ShareDialog from '@/components/ShareDialog.vue'
import {
  batchDelete, createFolder, downloadItem, listItems, previewItem, renameItem, streamItemUrl, uploadFile
} from '@/api/drive'
import { refreshUsage, saveBlob } from '@/utils/file'

const route = useRoute()
const router = useRouter()

const CATEGORY_LABELS = { all: '全部文件', image: '图片', document: '文档', video: '视频', audio: '音频', other: '其他' }
const category = computed(() => route.query.category || 'all')
const categoryLabel = computed(() => CATEGORY_LABELS[category.value] || '全部文件')

const items = ref([])
const breadcrumb = ref([])
const parentId = ref(0)
const keyword = ref('')
const sortBy = ref('updatedAt')
const sortDir = ref('desc')
const viewMode = ref(localStorage.getItem('viewMode') || 'grid')
const loading = ref(false)
const selectionMode = ref(false)
const selectedIds = ref([])
const currentItem = ref(null)
const previewVisible = ref(false)
const shareVisible = ref(false)
const dragging = ref(false)
const fileInput = ref(null)

// 加载当前目录/分类的文件列表。
async function load() {
  loading.value = true
  try {
    const data = await listItems({
      parentId: parentId.value,
      category: category.value,
      keyword: keyword.value.trim(),
      sortBy: sortBy.value,
      sortDir: sortDir.value
    })
    items.value = data.items || []
    breadcrumb.value = data.breadcrumb || []
    selectedIds.value = selectedIds.value.filter((id) => items.value.some((i) => i.id === id))
  } catch { /* 拦截器已提示 */ } finally {
    loading.value = false
  }
}

// 排序/分类变化自动刷新；分类切换回到根目录。
watch([sortBy, sortDir], load)
let pendingParentId = null // 分类里点开文件夹时，切换视图后要进入的目录
watch(category, () => {
  parentId.value = pendingParentId ?? 0
  pendingParentId = null
  keyword.value = ''
  exitSelection()
  load()
})
// 记住视图模式。
watch(viewMode, (v) => localStorage.setItem('viewMode', v))

// 点击面包屑跳转目录（分类视图下点根目录回到分类列表）。
function goToCrumb(id) {
  parentId.value = id
  load()
}
// 打开文件/文件夹：文件夹进入，文件预览。
function onOpen(item) {
  if (item.isFolder) {
    if (category.value !== 'all') {
      // 分类里点开文件夹时切回全部文件视图再进入。
      pendingParentId = item.id
      router.push({ path: '/drive', query: { category: 'all' } })
      return // 分类 watcher 会带着 pendingParentId 加载
    }
    parentId.value = item.id
    load()
  } else {
    currentItem.value = item
    previewVisible.value = true
  }
}

// ---- 多选 ----
function toggleSelect(item) {
  const i = selectedIds.value.indexOf(item.id)
  if (i >= 0) selectedIds.value.splice(i, 1)
  else selectedIds.value.push(item.id)
}
function selectAll() {
  selectedIds.value = items.value.map((i) => i.id)
}
function exitSelection() {
  selectionMode.value = false
  selectedIds.value = []
}

// ---- 文件操作菜单 ----
function onAction(cmd, item) {
  currentItem.value = item
  if (cmd === 'preview') onOpen(item)
  else if (cmd === 'download') onDownload(item)
  else if (cmd === 'share') shareVisible.value = true
  else if (cmd === 'rename') onRename(item)
  else if (cmd === 'delete') onDelete([item])
}

// 下载文件（axios blob，带 token）。
async function onDownload(item) {
  if (!item || item.isFolder) return
  try {
    saveBlob(await downloadItem(item.id), item.name)
  } catch { /* 拦截器已提示 */ }
}

// 新建文件夹（建在当前目录）。
async function onCreateFolder() {
  const { value } = await ElMessageBox.prompt('请输入文件夹名称', '新建文件夹', {
    inputPattern: /\S+/, inputErrorMessage: '名称不能为空'
  }).catch(() => ({}))
  if (!value) return
  try {
    await createFolder(parentId.value, value.trim())
    ElMessage.success('文件夹已创建')
    load()
    refreshUsage()
  } catch { /* 拦截器已提示 */ }
}

// 重命名。
async function onRename(item) {
  const { value } = await ElMessageBox.prompt('请输入新名称', '重命名', {
    inputValue: item.name, inputPattern: /\S+/, inputErrorMessage: '名称不能为空'
  }).catch(() => ({}))
  if (!value || value.trim() === item.name) return
  try {
    await renameItem(item.id, value.trim())
    ElMessage.success('已重命名')
    load()
  } catch { /* 拦截器已提示 */ }
}

// 删除（进回收站），单个和批量共用。
async function onDelete(targets) {
  const names = targets.length === 1 ? `「${targets[0].name}」` : `${targets.length} 个文件`
  const ok = await ElMessageBox.confirm(`确定删除${names}吗？删除后可在回收站还原。`, '删除确认', {
    type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return
  try {
    await batchDelete(targets.map((i) => i.id))
    ElMessage.success('已移入回收站')
    exitSelection()
    load()
    refreshUsage()
  } catch { /* 拦截器已提示 */ }
}
function onBatchDelete() {
  onDelete(items.value.filter((i) => selectedIds.value.includes(i.id)))
}

// ---- 上传队列（多文件逐个上传，带进度，可取消） ----
const uploadTasks = ref([])
let taskSeq = 0
let uploading = false

function pickFiles() {
  fileInput.value?.click()
}
function onFilesPicked(e) {
  enqueueFiles([...e.target.files])
  e.target.value = ''
}
function onDragLeave(e) {
  if (!e.currentTarget.contains(e.relatedTarget)) dragging.value = false
}
function onDrop(e) {
  dragging.value = false
  enqueueFiles([...e.dataTransfer.files])
}
// 把文件加入队列并开始处理。
function enqueueFiles(files) {
  if (!files.length) return
  for (const file of files) {
    uploadTasks.value.push({
      id: ++taskSeq, file, name: file.name, size: file.size,
      progress: 0, status: 'waiting', error: '', parentId: parentId.value, controller: null
    })
  }
  processQueue()
}
// 逐个上传等待中的文件。
async function processQueue() {
  if (uploading) return
  uploading = true
  let task
  while ((task = uploadTasks.value.find((t) => t.status === 'waiting'))) {
    task.status = 'uploading'
    task.controller = new AbortController()
    try {
      await uploadFile(task.file, task.parentId, (p) => { task.progress = p }, task.controller.signal)
      task.progress = 100
      task.status = 'success'
      load()
      refreshUsage()
    } catch (e) {
      if (e.canceled) task.status = 'canceled'
      else { task.status = 'error'; task.error = e.message || '上传失败' }
    }
  }
  uploading = false
}
// 取消单个上传（等待中直接标记，上传中中断请求）。
function cancelUpload(id) {
  const task = uploadTasks.value.find((t) => t.id === id)
  if (!task) return
  if (task.status === 'waiting') task.status = 'canceled'
  else task.controller?.abort()
}
function removeTask(id) {
  uploadTasks.value = uploadTasks.value.filter((t) => t.id !== id)
}
function clearFinished() {
  uploadTasks.value = uploadTasks.value.filter((t) => t.status === 'waiting' || t.status === 'uploading')
}

onMounted(load)
</script>

<style scoped>
.drive { position: relative; min-height: 60vh; }
.drop-mask {
  position: absolute; inset: 0; z-index: 10; display: flex; align-items: center; justify-content: center;
  background: rgba(64, 158, 255, .1); border: 2px dashed #409eff; border-radius: 12px;
  font-size: 18px; color: #409eff; pointer-events: none;
}
.breadcrumb { margin-bottom: 16px; font-size: 14px; }
.breadcrumb a { cursor: pointer; }
.breadcrumb a:hover { color: #409eff; }
</style>
