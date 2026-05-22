<template>
  <div class="forum-page">
    <div class="card toolbar-card">
      <div class="toolbar-left">
        <span class="label">排序方式：</span>
        <el-radio-group v-model="sort" @change="reload">
          <el-radio-button label="latest">最新</el-radio-button>
          <el-radio-button label="hot">热门</el-radio-button>
          <el-radio-button label="replies">回复数</el-radio-button>
        </el-radio-group>
      </div>

      <el-button type="primary" :disabled="!user.isAuthed" @click="creating = true">发布帖子</el-button>
    </div>

    <el-empty v-if="list.length === 0" description="暂无帖子" />

    <div v-else class="posts">
      <div class="post card" v-for="p in list" :key="p.id" @click="$router.push(`/forum/${p.id}`)">
        <div class="title">{{ p.title }}</div>
        <div class="excerpt">{{ p.content?.slice(0, 120) }}</div>
        <div class="meta">
          <span>回复 {{ p.reply_count || 0 }}</span>
          <span>浏览 {{ p.view_count || 0 }}</span>
          <span>{{ fmt(p.created_at) }}</span>
        </div>
      </div>
    </div>

    <div class="pager-wrap">
      <el-pagination
        background
        layout="prev, pager, next"
        :page-size="per_page"
        :total="total"
        :current-page="page"
        @current-change="(p) => { page = p; reload() }"
      />
    </div>

    <el-dialog v-model="creating" title="发布讨论" width="640px">
      <el-form :model="post">
        <el-form-item label="标题">
          <el-input v-model="post.title" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="内容">
          <el-input type="textarea" :rows="8" v-model="post.content" placeholder="写下游玩心得、问题或推荐理由..." />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="creating = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitPost">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getPosts, createPost } from '../api/forum'
import { useUserStore } from '../store/user'

const user = useUserStore()
const list = ref([])
const sort = ref('latest')
const page = ref(1)
const per_page = ref(20)
const total = ref(0)

async function reload() {
  try {
    const { data } = await getPosts({ page: page.value, per_page: per_page.value, sort: sort.value })
    list.value = data?.posts || []
    total.value = data?.total || 0
  } catch {
    list.value = []
    total.value = 0
    ElMessage.error('获取帖子列表失败')
  }
}

onMounted(reload)

const creating = ref(false)
const submitting = ref(false)
const post = ref({ title: '', content: '' })

async function submitPost() {
  if (!user.isAuthed) {
    ElMessage.warning('请先登录后再发帖')
    return
  }
  if (!post.value.title?.trim() || !post.value.content?.trim()) {
    ElMessage.warning('标题和内容不能为空')
    return
  }
  submitting.value = true
  try {
    await createPost({ title: post.value.title.trim(), content: post.value.content.trim() })
    creating.value = false
    post.value = { title: '', content: '' }
    await reload()
    ElMessage.success('帖子发布成功')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '帖子发布失败')
  } finally {
    submitting.value = false
  }
}

function fmt(t) {
  return t?.replace('T', ' ').split('.')[0] || ''
}
</script>

<style scoped>
.forum-page {
  display: grid;
  gap: 12px;
}

.toolbar-card {
  padding: 12px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.label {
  color: var(--theme-muted);
  font-size: 14px;
}

.posts {
  display: grid;
  gap: 12px;
}

.post {
  padding: 14px;
  cursor: pointer;
  border: 1px solid rgba(53, 133, 88, 0.22);
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
}

.post:hover {
  transform: translateY(-3px);
  border-color: rgba(61, 150, 99, 0.44);
  box-shadow: 0 16px 30px rgba(34, 98, 66, 0.18);
}

.title {
  font-size: 18px;
  font-weight: 700;
}

.excerpt {
  margin-top: 7px;
  color: var(--theme-muted);
  line-height: 1.7;
}

.meta {
  margin-top: 10px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
  color: var(--theme-muted);
  font-size: 12px;
}

.pager-wrap {
  display: flex;
  justify-content: center;
}
</style>
