<template>
  <el-dialog
    :model-value="modelValue"
    title="举报内容"
    width="440px"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <div class="target-box">
      <span class="target-label">举报对象</span>
      <span class="target-title">{{ targetTitle || targetTypeText }}</span>
    </div>
    <el-form label-position="top">
      <el-form-item label="违规类型">
        <el-select v-model="reasonType" style="width: 100%">
          <el-option label="广告营销" value="广告营销" />
          <el-option label="人身攻击" value="人身攻击" />
          <el-option label="色情低俗" value="色情低俗" />
          <el-option label="侵权或抄袭" value="侵权或抄袭" />
          <el-option label="其他违规" value="其他违规" />
        </el-select>
      </el-form-item>
      <el-form-item label="补充说明">
        <el-input v-model="detail" type="textarea" :rows="3" placeholder="请简要描述问题（选填）" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button round @click="emit('update:modelValue', false)">取消</el-button>
      <el-button round type="primary" :loading="submitting" @click="submit">提交举报</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { submitReport } from '@/api/report'

const props = defineProps<{
  modelValue: boolean
  targetType: string
  targetId: number
  targetTitle?: string
}>()

const emit = defineEmits<{ 'update:modelValue': [boolean]; submitted: [] }>()

const reasonType = ref('其他违规')
const detail = ref('')
const submitting = ref(false)

const targetTypeText = computed(() => {
  const map: Record<string, string> = { review: '书评', post: '帖子', book_list: '书单' }
  return map[props.targetType] || '内容'
})

async function submit() {
  submitting.value = true
  try {
    const reason = detail.value ? `${reasonType.value}：${detail.value}` : reasonType.value
    await submitReport({ targetType: props.targetType, targetId: props.targetId, reason })
    ElMessage.success('举报已提交，管理员会尽快处理')
    emit('update:modelValue', false)
    emit('submitted')
    detail.value = ''
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.target-box {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--paper-soft);
  border: 1px solid var(--line);
  margin-bottom: 16px;
  font-size: 13px;
}

.target-label {
  color: var(--muted);
  flex-shrink: 0;
}

.target-title {
  color: var(--ink);
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
