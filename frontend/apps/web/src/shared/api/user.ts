import request from '@/core/http/request'
import type { Result, UserInfoVO } from '@/shared/types'

export const getUserInfoApi = async (): Promise<Result<UserInfoVO>> => {
  return request.get('/user/info')
}
