import {
  getC2cToken,
  setC2cToken,
  removeC2cToken,
  getC2cUser,
  setC2cUser,
  removeC2cUser
} from '@/utils/auth-c2c'
import { c2cLogin, c2cRegister, c2cLogout } from '@/api/shop/auth'

// 闲转 C 端用户登录态 store（与 RuoYi 后台 user store 相互独立）
const useC2cUserStore = defineStore('c2cUser', {
  state: () => {
    const user = getC2cUser()
    return {
      token: getC2cToken(),
      account: user.account,
      nickname: user.nickname
    }
  },
  actions: {
    login({ account, password }) {
      return new Promise((resolve, reject) => {
        c2cLogin(account, password)
          .then(res => {
            const data = res.data // TokenResponse
            setC2cToken(data.accessToken)
            setC2cUser({ account, nickname: '' })
            this.token = data.accessToken
            this.account = account
            this.nickname = ''
            resolve(res)
          })
          .catch(error => reject(error))
      })
    },
    register(payload) {
      return new Promise((resolve, reject) => {
        c2cRegister(payload)
          .then(res => {
            const data = res.data // TokenResponse
            const account = payload.username
            const nickname = payload.nickname || ''
            setC2cToken(data.accessToken)
            setC2cUser({ account, nickname })
            this.token = data.accessToken
            this.account = account
            this.nickname = nickname
            resolve(res)
          })
          .catch(error => reject(error))
      })
    },
    logout() {
      return new Promise(resolve => {
        c2cLogout()
          .then(() => {})
          .catch(() => {})
          .finally(() => {
            removeC2cToken()
            removeC2cUser()
            this.token = ''
            this.account = ''
            this.nickname = ''
            resolve()
          })
      })
    }
  }
})

export default useC2cUserStore
