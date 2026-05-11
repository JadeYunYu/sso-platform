import { ref } from 'vue'
import { useDictStore } from '../store/modules'

/**
 * 字典数据 Composable
 *
 * 用法：
 * // 单个字典
 * const { sys_normal_disable } = useDict('sys_normal_disable', getDicts)
 *
 * // 多个字典
 * const { sys_normal_disable, sys_user_sex } = useDict('sys_normal_disable', 'sys_user_sex', getDicts)
 *
 * // 获取字典标签
 * const label = getDictLabel(sys_normal_disable.value, '0')
 *
 * @param {...string} dictTypes 字典类型
 * @param {Function} getDictsFn 获取字典数据的API函数（最后一个参数）
 */
export function useDict(...args) {
  // 最后一个参数是 getDicts 函数
  const getDictsFn = args[args.length - 1]
  const dictTypes = typeof getDictsFn === 'function' ? args.slice(0, -1) : args

  const dictStore = useDictStore()
  const result = {}

  dictTypes.forEach(dictType => {
    // 创建响应式数组
    const dictData = ref([])

    // 先从缓存获取
    const cached = dictStore.getDict(dictType)
    if (cached) {
      dictData.value = cached
    } else if (getDictsFn) {
      // 从API获取并缓存
      getDictsFn(dictType).then(res => {
        dictData.value = res.data.map(item => ({
          label: item.dictLabel,
          value: item.dictValue,
          // 简化属性名：若依风格 elTagType/elTagClass → type/class
          type: item.listClass || '',
          class: item.cssClass || ''
        }))
        dictStore.setDict(dictType, dictData.value)
      })
    }

    result[dictType] = dictData
  })

  return result
}

/**
 * 获取字典标签（替代若依的 selectDictLabel）
 * @param {Array} dictData 字典数据数组
 * @param {String|Number} value 要查找的值
 * @returns {String} 对应的标签，未找到返回原值
 */
export function getDictLabel(dictData, value) {
  if (!dictData || !dictData.length || value === undefined || value === null) {
    return ''
  }
  const item = dictData.find(d => d.value === String(value))
  return item ? item.label : String(value)
}

/**
 * 获取多个字典标签（逗号分隔）
 * @param {Array} dictData 字典数据数组
 * @param {String|Array} values 要查找的值（字符串或数组）
 * @param {String} separator 分隔符
 * @returns {String} 对应的标签，逗号分隔
 */
export function getDictLabels(dictData, values, separator = ',') {
  if (!dictData || !dictData.length || !values) {
    return ''
  }
  const valueArr = Array.isArray(values) ? values : String(values).split(separator)
  return valueArr
    .map(v => getDictLabel(dictData, v))
    .filter(Boolean)
    .join(separator)
}

/**
 * 获取字典项对象
 * @param {Array} dictData 字典数据数组
 * @param {String|Number} value 要查找的值
 * @returns {Object|null} 对应的字典项对象
 */
export function getDictItem(dictData, value) {
  if (!dictData || !dictData.length || value === undefined || value === null) {
    return null
  }
  return dictData.find(d => d.value === String(value))
}

/**
 * 清除字典缓存（用于字典数据更新后刷新）
 * @param {String} dictType 字典类型，不传则清空全部
 */
export function clearDictCache(dictType) {
  const dictStore = useDictStore()
  if (dictType) {
    dictStore.removeDict(dictType)
  } else {
    dictStore.cleanDict()
  }
}