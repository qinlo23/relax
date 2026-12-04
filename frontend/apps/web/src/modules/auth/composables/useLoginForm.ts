import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import type { LoginOrRegisterParams, SendCodeParams } from '@kite/contracts'
import { loginMailApi, loginPasswordApi, resetPasswordApi, sendCodeApi } from '@kite/platform/auth-api'
import { getUserInfoApi } from '@kite/platform/user-api'
import { setCurrentUser, setToken } from '@kite/platform/auth'

export function useLoginForm(onAuthenticated: () => void) {
  const submitting = ref(false)
  const showReset = ref(false)
  const resetSubmitting = ref(false)
  const activeTab = ref('mail')

  const loginForm = reactive<LoginOrRegisterParams>({
    email: '',
    password: '',
    code: '',
    role: '',
  })

  const resetForm = reactive({
    email: '',
    code: '',
    newPassword: '',
  })

  const submitLoginOrRegister = async (type: 'login' | 'register') => {
    submitting.value = true

    try {
      const result = type === 'register' || activeTab.value === 'mail'
        ? await loginMailApi({ email: loginForm.email, code: loginForm.code ?? '' })
        : await loginPasswordApi({ email: loginForm.email, password: loginForm.password ?? '' })

      if (result.code === 200) {

        loginForm.email = ''
        loginForm.password = ''
        loginForm.code = ''

        setToken(result.data)
        const userInfoResult = await getUserInfoApi()

        if (userInfoResult.code === 200) {
          setCurrentUser(userInfoResult.data)
          onAuthenticated()
        }
      } else {
        ElMessage.error(result.message || '登录失败，请重试')
      }
    } catch (error) {
      ElMessage.error((error instanceof Error ? error.message : '') || '登录失败，请重试')
    } finally {
      submitting.value = false
    }
  }

  const sendCode = async () => {
    if (!loginForm.email) {
      ElMessage.error('请输入邮箱地址')
      return
    }

    submitting.value = true
    try {
      const sendCodeData: SendCodeParams = {
        email: loginForm.email,
      }
      const result = await sendCodeApi(sendCodeData)

      if (result.code === 200) {
        ElMessage.success('验证码已发送，请检查邮箱')
      } else {
        ElMessage.error(result.message || '发送验证码失败，请重试')
      }
    } catch (error) {
      ElMessage.error((error instanceof Error ? error.message : '') || '发送验证码失败，请重试')
    } finally {
      submitting.value = false
    }
  }

  const switchToReset = () => {
    showReset.value = true
    resetForm.email = loginForm.email
    resetSubmitting.value = false
  }

  const backToLogin = () => {
    showReset.value = false
    resetForm.code = ''
    resetForm.newPassword = ''
  }

  const sendResetCode = async () => {
    if (!resetForm.email) {
      ElMessage.error('请输入邮箱地址')
      return
    }

    resetSubmitting.value = true
    try {
      const result = await sendCodeApi({ email: resetForm.email })
      if (result.code === 200) {
        ElMessage.success('验证码已发送，请检查邮箱')
      } else {
        ElMessage.error(result.message || '发送验证码失败，请重试')
      }
    } catch (error) {
      ElMessage.error((error instanceof Error ? error.message : '') || '发送验证码失败，请重试')
    } finally {
      resetSubmitting.value = false
    }
  }

  const submitResetPassword = async () => {
    if (!resetForm.email || !resetForm.code || !resetForm.newPassword) {
      ElMessage.error('请填写完整信息')
      return
    }

    resetSubmitting.value = true
    try {
      const result = await resetPasswordApi({
        email: resetForm.email,
        code: resetForm.code,
        newPassword: resetForm.newPassword,
      })
      if (result.code === 200) {
        ElMessage.success('密码已重置，请使用新密码登录')
        backToLogin()
        resetForm.email = ''
      } else {
        ElMessage.error(result.message || '重置密码失败，请重试')
      }
    } catch (error) {
      ElMessage.error((error instanceof Error ? error.message : '') || '重置密码失败，请重试')
    } finally {
      resetSubmitting.value = false
    }
  }

  return {
    submitting,
    showReset,
    resetSubmitting,
    activeTab,
    loginForm,
    resetForm,
    submitLoginOrRegister,
    sendCode,
    switchToReset,
    backToLogin,
    sendResetCode,
    submitResetPassword,
  }
}
