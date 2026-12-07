<template>
  <div id="userLoginPage">
    <h2 class="title">ZXY AI 应用生成 - 用户登录</h2>
    <div class="desc">不写一行代码，生成完整应用</div>
    <a-form :model="formState" name="basic" autocomplete="off" @finish="handleSubmit">
      <a-form-item name="userAccount" :rules="[{ required: true, message: '请输入账号' }]">
        <a-input v-model:value="formState.userAccount" placeholder="请输入账号" />
      </a-form-item>
      <a-form-item
        name="userPassword"
        :rules="[
          { required: true, message: '请输入密码' },
          { min: 8, message: '密码长度不能小于 8 位' },
        ]"
      >
        <a-input-password v-model:value="formState.userPassword" placeholder="请输入密码" />
      </a-form-item>
      <div class="tips">
        没有账号
        <RouterLink to="/user/register">去注册</RouterLink>
      </div>
      <a-form-item>
        <a-button type="primary" html-type="submit" :loading="submitting" style="width: 100%">
          登录
        </a-button>
      </a-form-item>
    </a-form>
  </div>
</template>
<script lang="ts" setup>
import { reactive, ref } from 'vue'
import { userLogin } from '@/api/userController.ts'
import { useLoginUserStore } from '@/stores/loginUser.ts'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'

const formState = reactive<API.UserLoginRequest>({
  userAccount: '',
  userPassword: '',
})

const router = useRouter()
const loginUserStore = useLoginUserStore()
const submitting = ref(false)

/**
 * 提交表单
 * @param values
 */
const handleSubmit = async (values: API.UserLoginRequest) => {
  submitting.value = true
  try {
    const res = await userLogin(values)
    if (res.data.code === 0 && res.data.data) {
      loginUserStore.setLoginUser(res.data.data)
      message.success('登录成功')
      await router.push({
        path: '/',
        replace: true,
      })
    } else {
      message.error('登录失败，' + res.data.message)
    }
  } catch {
    message.error('登录失败，无法连接后端服务')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
#userLoginPage {
  background: rgba(255, 255, 255, 0.9);
  max-width: 720px;
  padding: 40px;
  margin: 56px auto;
  border: 1px solid #f3d8e1;
  border-radius: 20px;
  box-shadow: 0 18px 50px rgba(196, 126, 151, 0.14);
}

.title {
  text-align: center;
  margin-bottom: 16px;
  color: #765361;
}

.desc {
  text-align: center;
  color: #a48792;
  margin-bottom: 16px;
}

.tips {
  text-align: right;
  color: #a48792;
  font-size: 13px;
  margin-bottom: 16px;
}
</style>
