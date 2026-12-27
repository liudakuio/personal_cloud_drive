<!-- 上传队列面板：右下角浮窗，显示每个文件的进度/成功/失败，可取消单个。 -->
<template>
  <div v-if="tasks.length" class="panel">
    <div class="panel-head" @click="collapsed = !collapsed">
      <span>上传队列（{{ doneCount }}/{{ tasks.length }}）</span>
      <span class="head-actions">
        <el-button link size="small" @click.stop="$emit('clear-finished')">清除已完成</el-button>
        <el-icon><ArrowDown v-if="!collapsed" /><ArrowUp v-else /></el-icon>
      </span>
    </div>
    <div v-show="!collapsed" class="panel-body">
      <div v-for="task in tasks" :key="task.id" class="task">
        <div class="task-row">
          <span class="task-name" :title="task.name">{{ task.name }}</span>
          <span class="task-status" :class="task.status">{{ statusText(task) }}</span>
          <el-button
            v-if="task.status === 'uploading' || task.status === 'waiting'"
            link size="small" type="danger" @click="$emit('cancel', task.id)"
          >取消</el-button>
          <el-button v-else link size="small" @click="$emit('remove', task.id)">移除</el-button>
        </div>
        <el-progress
          :percentage="task.progress"
          :status="task.status === 'success' ? 'success' : task.status === 'error' ? 'exception' : undefined"
          :stroke-width="6" :show-text="false"
        />
        <div v-if="task.status === 'error' && task.error" class="task-error">{{ task.error }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ArrowDown, ArrowUp } from '@element-plus/icons-vue'

// task: {id, name, size, progress, status: waiting|uploading|success|error|canceled, error}
const props = defineProps({ tasks: { type: Array, default: () => [] } })
defineEmits(['cancel', 'remove', 'clear-finished'])

const collapsed = ref(false)
const doneCount = computed(() => props.tasks.filter((t) => t.status === 'success').length)

// 状态文案。
function statusText(task) {
  return {
    waiting: '等待中',
    uploading: `${task.progress}%`,
    success: '上传成功',
    error: '上传失败',
    canceled: '已取消'
  }[task.status] || ''
}
</script>

<style scoped>
.panel {
  position: fixed; right: 20px; bottom: 20px; z-index: 2000; width: 360px; max-width: calc(100vw - 40px);
  background: #fff; border: 1px solid #e4e7ed; border-radius: 10px; box-shadow: 0 8px 28px rgba(0, 0, 0, .14);
}
.panel-head {
  display: flex; justify-content: space-between; align-items: center; padding: 12px 16px;
  font-weight: 600; cursor: pointer; border-bottom: 1px solid #ebeef5;
}
.head-actions { display: flex; align-items: center; gap: 6px; }
.panel-body { max-height: 300px; overflow-y: auto; padding: 8px 16px 12px; }
.task { padding: 8px 0; border-bottom: 1px solid #f2f6fc; }
.task:last-child { border-bottom: none; }
.task-row { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; font-size: 13px; }
.task-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.task-status.success { color: #67c23a; }
.task-status.error { color: #f56c6c; }
.task-status.canceled, .task-status.waiting { color: #909399; }
.task-error { margin-top: 4px; font-size: 12px; color: #f56c6c; }
</style>
