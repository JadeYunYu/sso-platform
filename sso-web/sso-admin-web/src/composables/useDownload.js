/**
 * 文件下载 composable
 *
 * 用于各种文件下载操作（OSS、资源、ZIP 等）
 *
 * 用法：
 * import { useDownload } from '@/composables'
 * const download = useDownload()
 * download.oss(ossId) // 下载 OSS 文件
 * download.resource(resource) // 下载资源文件
 * download.zip(url, name) // 下载 ZIP 文件
 */
import axios from 'axios'
import { ElLoading, ElMessage } from 'element-plus'
import { saveAs } from 'file-saver'
import { getToken } from 'sso-shared/utils/auth'
import errorCode from 'sso-shared/constants/errorCode'
import { blobValidate } from 'sso-shared/utils/common'

const baseURL = import.meta.env.VITE_APP_BASE_API

export function useDownload() {
  let downloadLoadingInstance = null

  /**
   * 下载 OSS 文件
   * @param {string} ossId - OSS 文件 ID
   */
  function oss(ossId) {
    const url = baseURL + "/resource/oss/download/" + ossId
    downloadLoadingInstance = ElLoading.service({ text: "正在下载文件，请稍候", background: "rgba(0, 0, 0, 0.7)" })
    axios({
      method: 'get',
      url: url,
      responseType: 'blob',
      headers: {
        'Authorization': 'Bearer ' + getToken(),
        'clientid': import.meta.env.VITE_APP_CLIENT_ID
      }
    }).then((res) => {
      const isBlob = blobValidate(res.data)
      if (isBlob) {
        const blob = new Blob([res.data])
        saveAs(blob, decodeURIComponent(res.headers['download-filename']))
      } else {
        printErrMsg(res.data)
      }
      downloadLoadingInstance.close()
    }).catch((r) => {
      console.error(r)
      ElMessage.error('下载文件出现错误，请联系管理员！')
      downloadLoadingInstance.close()
    })
  }

  /**
   * 下载资源文件
   * @param {string} resource - 资源路径
   */
  function resource(resource) {
    const url = baseURL + "/common/download/resource?resource=" + encodeURIComponent(resource)
    axios({
      method: 'get',
      url: url,
      responseType: 'blob',
      headers: { 'Authorization': 'Bearer ' + getToken() }
    }).then((res) => {
      const isBlob = blobValidate(res.data)
      if (isBlob) {
        const blob = new Blob([res.data])
        saveAs(blob, decodeURIComponent(res.headers['download-filename']))
      } else {
        printErrMsg(res.data)
      }
    })
  }

  /**
   * 下载普通文件
   * @param {string} name - 文件名
   * @param {boolean} isDelete - 是否删除临时文件
   */
  function name(name, isDelete = true) {
    const url = baseURL + "/common/download?fileName=" + encodeURIComponent(name) + "&delete=" + isDelete
    axios({
      method: 'get',
      url: url,
      responseType: 'blob',
      headers: { 'Authorization': 'Bearer ' + getToken() }
    }).then((res) => {
      const isBlob = blobValidate(res.data)
      if (isBlob) {
        const blob = new Blob([res.data])
        saveAs(blob, decodeURIComponent(res.headers['download-filename']))
      } else {
        printErrMsg(res.data)
      }
    })
  }

  /**
   * 下载 ZIP 文件
   * @param {string} url - 下载 URL
   * @param {string} name - 文件名
   */
  function zip(url, name) {
    const fullUrl = baseURL + url
    downloadLoadingInstance = ElLoading.service({ text: "正在下载数据，请稍候", background: "rgba(0, 0, 0, 0.7)" })
    axios({
      method: 'get',
      url: fullUrl,
      responseType: 'blob',
      headers: { 'Authorization': 'Bearer ' + getToken() }
    }).then((res) => {
      const isBlob = blobValidate(res.data)
      if (isBlob) {
        const blob = new Blob([res.data], { type: 'application/zip' })
        saveAs(blob, name)
      } else {
        printErrMsg(res.data)
      }
      downloadLoadingInstance.close()
    }).catch((r) => {
      console.error(r)
      ElMessage.error('下载文件出现错误，请联系管理员！')
      downloadLoadingInstance.close()
    })
  }

  /**
   * 下载 Blob 数据
   * @param {Blob} blobData - Blob 数据
   * @param {string} name - 文件名
   */
  function blob(blobData, name) {
    if (!blobValidate(blobData)) {
      printErrMsg(blobData)
      return
    }
    const blob = new Blob([blobData])
    saveAs(blob, name)
  }

  /**
   * 解析错误信息
   */
  async function printErrMsg(data) {
    const resText = await data.text()
    const rspObj = JSON.parse(resText)
    const errMsg = errorCode[rspObj.code] || rspObj.msg || errorCode['default']
    ElMessage.error(errMsg)
  }

  return {
    oss,
    resource,
    name,
    zip,
    blob,
    saveAs
  }
}