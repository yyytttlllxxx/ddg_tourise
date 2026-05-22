<template>
  <div class="forum-detail">
    <el-skeleton v-if="loading" :rows="6" animated />
    <el-empty v-else-if="!post" description="帖子不存在" />

    <div v-else class="card post-card">
      <div class="post-head">
        <h2>{{ post.title }}</h2>
        <el-button :type="liked ? 'success' : 'primary'" @click="toggleLike">
          {{ liked ? '已标记喜欢' : '喜欢' }}
        </el-button>
      </div>
      <div class="meta">浏览 {{ post.view_count || 0 }} · 回复 {{ post.reply_count || 0 }} · {{ fmt(post.created_at) }}</div>
      <div class="content">{{ post.content || '' }}</div>
    </div>

    <div v-if="post" class="card reply-card">
      <h3>社区互动</h3>

      <div v-if="user.isAuthed" class="composer">
        <el-input v-model="reply.content" type="textarea" :rows="4" placeholder="分享你的看法或补充出行建议..." />
        <div class="composer-actions">
          <el-button type="primary" :loading="submitting" @click="submit">发布回复</el-button>
        </div>
      </div>

      <el-empty v-if="replies.length === 0" description="暂无回复" />

      <div v-else class="replies">
        <div v-for="r in replies" :key="r.id" class="reply">
          <div class="head">
            <strong>{{ r.user?.nickname || r.user?.username || '用户' }}</strong>
            <span class="time">{{ fmt(r.created_at) }}</span>
          </div>
          <div class="body">{{ r.content }}</div>
        </div>
      </div>

      <div class="pager-wrap">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="per_page"
          :current-page="page"
          @current-change="(p) => { page = p; loadReplies() }"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { getPostDetail, likePost, unlikePost, getPostReplies, replyToPost } from '../api/forum'
import { useUserStore } from '../store/user'

const route = useRoute()
const user = useUserStore()
const id = computed(() => route.params.id)

const post = ref(null)
const loading = ref(true)
const liked = ref(false)

async function load() {
  loading.value = true
  try {
    const { data } = await getPostDetail(id.value)
    post.value = data
    liked.value = !!data?.is_liked
  } catch (e) {
    post.value = null
    if (e?.response?.status !== 404) {
      ElMessage.error(e?.response?.data?.message || '获取帖子详情失败')
    }
  } finally {
    loading.value = false
  }
}

async function refreshPostMeta() {
  try {
    const { data } = await getPostDetail(id.value)
    if (post.value) {
      post.value = { ...post.value, ...data }
    } else {
      post.value = data
    }
    liked.value = !!data?.is_liked
  } catch (e) {
    console.error('刷新帖子信息失败:', e)
  }
}

async function toggleLike() {
  if (!user.isAuthed) {
    ElMessage.warning('请先登录后再操作')
    return
  }
  try {
    if (liked.value) {
      await unlikePost(id.value)
      liked.value = false
      ElMessage.success('已取消喜欢')
    } else {
      await likePost(id.value)
      liked.value = true
      ElMessage.success('已标记喜欢')
    }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  }
}

const replies = ref([])
const page = ref(1)
const per_page = ref(20)
const total = ref(0)

async function loadReplies() {
  try {
    const { data } = await getPostReplies(id.value, { page: page.value, per_page: per_page.value })
    replies.value = data?.replies || []
    total.value = data?.total || 0
  } catch (e) {
    replies.value = []
    total.value = 0
    if (e?.response?.status !== 404) {
      ElMessage.error('获取回复失败')
    }
  }
}

const submitting = ref(false)
const reply = ref({ content: '' })

async function submit() {
  if (!reply.value.content?.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }
  submitting.value = true
  try {
    await replyToPost(id.value, { content: reply.value.content.trim() })
    reply.value.content = ''
    page.value = 1
    await loadReplies()
    await refreshPostMeta()
    ElMessage.success('回复发布成功')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '回复发布失败')
  } finally {
    submitting.value = false
  }
}

async function bootstrap() {
  await load()
  if (post.value) {
    await loadReplies()
  } else {
    replies.value = []
    total.value = 0
  }
}

onMounted(bootstrap)
watch(id, bootstrap)

function fmt(t) {
  return t?.replace('T', ' ').split('.')[0] || ''
}
</script>

<style scoped>
.forum-detail {
  display: grid;
  gap: 12px;
}

.post-card,
.reply-card {
  padding: 16px;
}

.post-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.post-head h2 {
  margin: 0;
}

.meta {
  margin-top: 8px;
  color: var(--theme-muted);
  font-size: 13px;
}

.content {
  margin-top: 12px;
  line-height: 1.85;
  color: var(--theme-text);
  white-space: pre-wrap;
  word-break: break-word;
}

.reply-card h3 {
  margin-bottom: 10px;
}

.composer {
  margin-bottom: 12px;
}

.composer-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 8px;
}

.reply {
  padding: 12px 0;
  border-bottom: 1px dashed rgba(53, 133, 88, 0.28);
}

.reply:last-child {
  border-bottom: none;
}

.head {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--theme-muted);
}

.body {
  margin-top: 6px;
  line-height: 1.7;
}

.pager-wrap {
  display: flex;
  justify-content: center;
  margin-top: 8px;
}
</style>
