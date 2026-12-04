import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getCurrentUser, logout, onAuthChange } from '@kite/platform/auth'
import type { UserInfoVO } from '@kite/contracts'

export function useAdminDashboard() {
  const router = useRouter()
  const currentUser = ref<UserInfoVO | null>(getCurrentUser())
  let removeAuthListener = () => {}

  const profileName = computed(
    () => currentUser.value?.nickname || currentUser.value?.userName || '管理员',
  )

  const profileEmail = computed(() => currentUser.value?.email || '')

  const profileAvatar = computed(() => currentUser.value?.avatarUrl || '')

  const handleLogout = () => {
    void logout().then(() => router.replace('/admin/login'))
  }

  onMounted(() => {
    removeAuthListener = onAuthChange((user) => {
      currentUser.value = user as UserInfoVO | null
    })
  })

  onBeforeUnmount(() => {
    removeAuthListener()
  })

  return {
    currentUser,
    profileName,
    profileEmail,
    profileAvatar,
    handleLogout,
  }
}
