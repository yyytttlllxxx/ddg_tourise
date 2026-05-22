<template>
  <div class="card comment-panel">
    <h3>游客短评</h3>

    <div v-if="authed" class="composer">
      <el-input
        v-model="content"
        type="textarea"
        :rows="3"
        maxlength="500"
        show-word-limit
        placeholder="写下你的旅行感受、亮点或注意事项..."
      />
      <div class="composer-actions">
        <el-button type="primary" :loading="submitting" @click="submit">发布短评</el-button>
      </div>
    </div>

    <el-empty v-if="list.length === 0" description="暂无短评" />

    <div v-else class="items">
      <div class="comment" v-for="c in list" :key="c.id">
        <div class="header">
          <strong>{{ c.user?.nickname || c.user?.username || "用户" }}</strong>
          <span class="time">{{ fmt(c.created_at) }}</span>
        </div>
        <div class="body">{{ c.content }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch, computed } from "vue"
import { ElMessage } from "element-plus"
import { getComments, addComment } from "../api/items"
import { useUserStore } from "../store/user"

const props = defineProps({ itemId: { type: [String, Number], required: true } })
const user = useUserStore()
const authed = computed(() => user.isAuthed)

const list = ref([])
const content = ref("")
const submitting = ref(false)
const MAX_COMMENT_LENGTH = 500

async function load() {
  try {
    const { data } = await getComments(props.itemId, { page: 1, per_page: 50 })
    list.value = data?.items || []
  } catch {
    list.value = []
  }
}

async function submit() {
  const normalized = content.value.trim()

  if (!normalized) {
    ElMessage.warning("请输入短评内容")
    return
  }

  if (normalized.length > MAX_COMMENT_LENGTH) {
    ElMessage.warning(`短评内容不能超过 ${MAX_COMMENT_LENGTH} 个字符`)
    return
  }

  submitting.value = true
  try {
    await addComment(props.itemId, { content: normalized })
    content.value = ""
    await load()
    ElMessage.success("短评发布成功")
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || "短评发布失败")
  } finally {
    submitting.value = false
  }
}

onMounted(load)
watch(() => props.itemId, load)

function fmt(t) {
  return t?.replace("T", " ").split(".")[0] || ""
}
</script>

<style scoped>
.comment-panel {
  padding: 16px;
}

.comment-panel h3 {
  margin-bottom: 12px;
}

.composer {
  margin-bottom: 14px;
}

.composer-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}

.comment {
  padding: 12px 0;
  border-bottom: 1px dashed rgba(53, 133, 88, 0.28);
}

.comment:last-child {
  border-bottom: none;
}

.header {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--theme-muted);
}

.body {
  margin-top: 6px;
  font-size: 14px;
  line-height: 1.75;
  color: var(--theme-text);
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  word-break: break-word;
}
</style>
