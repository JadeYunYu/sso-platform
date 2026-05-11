import { defineStore } from 'pinia'

const useDictStore = defineStore('dict', {
  state: () => ({
    dict: new Map()
  }),
  actions: {
    getDict(key) {
      if (this.dict.has(key)) {
        return this.dict.get(key)
      }
      return null
    },
    setDict(key, value) {
      this.dict.set(key, value)
    },
    removeDict(key) {
      if (this.dict.has(key)) {
        this.dict.delete(key)
      }
    },
    cleanDict() {
      this.dict.clear()
    }
  }
})

export default useDictStore