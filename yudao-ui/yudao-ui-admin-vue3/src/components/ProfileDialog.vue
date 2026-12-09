<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import AvatarUpload from '@/components/AvatarUpload.vue'
import { updateProfile } from '@/api/system/user'
import { errorText } from '@/config/axios/request'
import { useSession } from '@/store/modules/user'

const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean] }>()
const session = useSession()
const busy = ref(false)
const error = ref('')
const form = ref({
  displayName: '',
  phone: '',
  email: '',
  avatar: '',
  sex: '未知',
  unit: '',
  remark: '',
})

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    const user = session.user
    form.value = {
      displayName: user?.displayName || '',
      phone: user?.phone || '',
      email: user?.email || '',
      avatar: user?.avatar || '',
      sex: user?.sex || '未知',
      unit: user?.unit || '',
      remark: user?.remark || '',
    }
    error.value = ''
  },
)

async function save() {
  busy.value = true
  error.value = ''
  try {
    await updateProfile({ ...form.value })
    await session.refresh()
    ElMessage.success('个人资料已更新')
    emit('update:modelValue', false)
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <el-dialog
    :model-value="props.modelValue"
    title="个人资料"
    width="640px"
    destroy-on-close
    @close="emit('update:modelValue', false)"
  >
    <p class="profile-meta">
      {{ session.user?.username }} · {{ session.user?.roleName }}
    </p>
    <form class="stack" @submit.prevent="save">
      <AvatarUpload v-model="form.avatar" />
      <div class="form-grid">
        <label>
          姓名
          <el-input v-model="form.displayName" required maxlength="64" />
        </label>
        <label>
          手机
          <el-input v-model="form.phone" maxlength="20" placeholder="选填" />
        </label>
        <label>
          邮箱
          <el-input v-model="form.email" maxlength="100" placeholder="选填" />
        </label>
        <label>
          性别
          <el-select v-model="form.sex">
            <el-option v-for="s in ['男', '女', '未知']" :key="s" :value="s" />
          </el-select>
        </label>
        <label>
          所属单位
          <el-input v-model="form.unit" maxlength="120" placeholder="选填" />
        </label>
        <label class="full">
          备注
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" />
        </label>
      </div>
      <el-alert v-if="error" type="error" :title="error" :closable="false" />
      <div class="actions">
        <el-button @click="emit('update:modelValue', false)">取消</el-button>
        <el-button type="primary" native-type="submit" :loading="busy">保存资料</el-button>
      </div>
    </form>
  </el-dialog>
</template>
<style scoped>
.profile-meta {
  margin: 0 0 16px;
  color: var(--muted);
  font-size: 13px;
}
</style>
