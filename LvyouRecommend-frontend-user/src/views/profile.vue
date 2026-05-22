<template>
  <div class="profile-page">
    <div class="card tabs-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="资料与安全" name="basic">
          <div class="panel-grid">
            <div class="card profile-card">
              <p class="eyebrow">User Profile</p>
              <h2>个人资料</h2>
              <p class="tip muted">完善个人信息后，系统会生成更贴合的推荐结果。</p>

              <div class="row">
                <el-upload :show-file-list="false" :auto-upload="false" accept="image/*" :on-change="onAvatarChange">
                  <el-avatar :size="96" :src="avatarUrl" class="avatar" />
                </el-upload>
                <div class="info">
                  <div class="name">{{ form.nickname || form.username }}</div>
                  <div class="muted">{{ form.email }}</div>
                  <div class="muted">注册时间：{{ fmt(form.created_at) }}</div>
                </div>
              </div>

              <el-form :model="form" label-width="120px" class="form-block">
                <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
                <el-form-item label="性别">
                  <el-select v-model="form.gender" placeholder="请选择">
                    <el-option label="未知" :value="0" />
                    <el-option label="男" :value="1" />
                    <el-option label="女" :value="2" />
                  </el-select>
                </el-form-item>
                <el-form-item label="生日">
                  <el-date-picker v-model="form.birthday" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" />
                </el-form-item>
                <el-form-item label="个性签名"><el-input v-model="form.signature" type="textarea" :rows="3" /></el-form-item>
                <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
                </el-form-item>
              </el-form>
            </div>

            <div class="card security-card">
              <h3>账号安全</h3>
              <el-form :model="pwd" label-width="120px" class="form-block">
                <el-form-item label="原密码"><el-input v-model="pwd.old_password" type="password" show-password /></el-form-item>
                <el-form-item label="新密码"><el-input v-model="pwd.new_password" type="password" show-password /></el-form-item>
                <el-form-item>
                  <el-button type="primary" :loading="changing" @click="changePwd">修改密码</el-button>
                </el-form-item>
              </el-form>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="浏览历史" name="view-history">
          <ProfileHistoryPanel v-if="activeTab === 'view-history'" type="view" />
        </el-tab-pane>

        <el-tab-pane label="点赞历史" name="like-history">
          <ProfileHistoryPanel v-if="activeTab === 'like-history'" type="like" />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '../store/user'
import { getProfile, updateProfile, changePassword, uploadAvatar } from '../api/user'
import { assetUrl } from '../api/http'
import ProfileHistoryPanel from '../components/profile-history-panel.vue'

const user = useUserStore()
const activeTab = ref('basic')
const form = ref({})
const saving = ref(false)
const pwd = ref({ old_password: '', new_password: '' })
const changing = ref(false)
const avatarUrl = computed(() => assetUrl(form.value?.avatar || ''))

async function load() {
  try {
    const { data } = await getProfile()
    form.value = data || {}
    user.setProfile(data)
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '获取个人资料失败')
  }
}

async function save() {
  saving.value = true
  try {
    await updateProfile({
      nickname: form.value.nickname,
      gender: form.value.gender,
      birthday: form.value.birthday,
      signature: form.value.signature,
      phone: form.value.phone
    })
    ElMessage.success('保存成功')
    await load()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function changePwd() {
  if (!pwd.value.old_password || !pwd.value.new_password) {
    ElMessage.warning('请完整填写原密码和新密码')
    return
  }
  changing.value = true
  try {
    await changePassword(pwd.value)
    ElMessage.success('修改成功')
    pwd.value = { old_password: '', new_password: '' }
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || '修改失败')
  } finally {
    changing.value = false
  }
}

async function onAvatarChange(file) {
  if (!file?.raw) {
    ElMessage.error('请选择要上传的头像文件')
    return
  }
  if (!String(file.raw.type || '').startsWith('image/')) {
    ElMessage.error('仅支持上传图片文件')
    return
  }
  try {
    await uploadAvatar(file.raw)
    ElMessage.success('上传成功')
    await load()
  } catch {
    ElMessage.error('上传失败')
  }
}

onMounted(load)

function fmt(t) {
  return t?.replace('T', ' ').split('.')[0] || ''
}
</script>

<style scoped>
.profile-page {
  min-height: 420px;
}

.tabs-card {
  padding: 14px;
}

.tabs-card :deep(.el-tabs__header) {
  margin-bottom: 14px;
}

.panel-grid {
  display: grid;
  gap: 12px;
}

.profile-card,
.security-card {
  padding: 16px;
}

.eyebrow {
  margin: 0;
  font-size: 12px;
  letter-spacing: 1.6px;
  text-transform: uppercase;
  color: var(--theme-muted);
}

.tip {
  margin-top: 4px;
}

.row {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 8px;
}

.avatar {
  cursor: pointer;
  border: 2px solid rgba(53, 133, 88, 0.26);
}

.info {
  display: grid;
  gap: 2px;
}

.name {
  font-size: 18px;
  font-weight: 700;
}

.muted {
  color: var(--theme-muted);
}

.form-block {
  margin-top: 14px;
}
</style>
