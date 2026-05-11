import JSEncrypt from 'jsencrypt'

// RSA公钥（从环境变量获取）
const getPublicKey = () => import.meta.env.VITE_APP_RSA_PUBLIC_KEY

// 加密
export const encrypt = (txt) => {
  const publicKey = getPublicKey()
  if (!publicKey) {
    console.warn('RSA公钥未配置，跳过加密')
    return txt
  }
  const encryptor = new JSEncrypt()
  encryptor.setPublicKey(publicKey)
  return encryptor.encrypt(txt)
}

// 解密（前端一般不解密）
export const decrypt = (txt) => {
  const privateKey = import.meta.env.VITE_APP_RSA_PRIVATE_KEY
  if (!privateKey) {
    console.warn('RSA私钥未配置')
    return null
  }
  const encryptor = new JSEncrypt()
  encryptor.setPrivateKey(privateKey)
  return encryptor.decrypt(txt)
}