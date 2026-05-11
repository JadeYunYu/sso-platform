<template>
  <div class="user-info-head" @click="editCropper()">
    <img v-if="imageUrl" :src="imageUrl" class="img-circle img-lg" title="点击上传头像" />
    <div v-else class="avatar-placeholder">
      <el-icon><Plus /></el-icon>
    </div>
    <el-dialog
      :title="title"
      v-model="open"
      width="800px"
      append-to-body
      @opened="modalOpened"
      @close="closeDialog"
    >
      <el-row>
        <el-col :xs="24" :md="12" :style="{ height: '350px' }">
          <vue-cropper
            ref="cropper"
            :img="options.img"
            :info="true"
            :autoCrop="options.autoCrop"
            :autoCropWidth="options.autoCropWidth"
            :autoCropHeight="options.autoCropHeight"
            :fixedBox="options.fixedBox"
            :outputType="options.outputType"
            @realTime="realTime"
            v-if="visible"
          />
        </el-col>
        <el-col :xs="24" :md="12" :style="{ height: '350px' }">
          <div class="avatar-upload-preview">
            <img :src="options.previews.url" :style="options.previews.img" />
          </div>
        </el-col>
      </el-row>
      <br />
      <el-row>
        <el-col :lg="2" :md="2">
          <el-upload
            action="#"
            :http-request="requestUpload"
            :show-file-list="false"
            :before-upload="beforeUpload"
          >
            <el-button>
              选择
              <el-icon class="el-icon--right"><Upload /></el-icon>
            </el-button>
          </el-upload>
        </el-col>
        <el-col :lg="{ span: 1, offset: 2 }" :md="2">
          <el-button icon="Plus" @click="changeScale(1)"></el-button>
        </el-col>
        <el-col :lg="{ span: 1, offset: 1 }" :md="2">
          <el-button icon="Minus" @click="changeScale(-1)"></el-button>
        </el-col>
        <el-col :lg="{ span: 1, offset: 1 }" :md="2">
          <el-button icon="RefreshLeft" @click="rotateLeft()"></el-button>
        </el-col>
        <el-col :lg="{ span: 1, offset: 1 }" :md="2">
          <el-button icon="RefreshRight" @click="rotateRight()"></el-button>
        </el-col>
        <el-col :lg="{ span: 2, offset: 6 }" :md="2">
          <el-button type="primary" @click="uploadImg()" :loading="uploading">提 交</el-button>
        </el-col>
      </el-row>
    </el-dialog>
  </div>
</template>

<script setup>
import 'vue-cropper/dist/index.css'
import { VueCropper } from 'vue-cropper'
import { Plus, Upload } from '@element-plus/icons-vue'
import { uploadAvatar } from '../../api/user'
import { getToken } from '../../utils/auth'
import { useMessage } from '../../composables'

const props = defineProps({
  modelValue: {
    type: String,
    default: ''
  },
  maxSize: {
    type: Number,
    default: 2  // MB
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const message = useMessage()
const cropper = ref(null)
const uploading = ref(false)
const open = ref(false)
const visible = ref(false)
const title = ref('修改头像')

// 图片裁剪配置
const options = reactive({
  img: props.modelValue || '',   // 裁剪图片的地址
  autoCrop: true,                // 是否默认生成截图框
  autoCropWidth: 200,            // 默认生成截图框宽度
  autoCropHeight: 200,           // 默认生成截图框高度
  fixedBox: true,                // 固定截图框大小 不允许改变
  outputType: 'png',             // 默认生成截图为PNG格式
  filename: 'avatar',            // 文件名称
  previews: {}                   // 预览数据
})

const imageUrl = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

/** 编辑头像 */
function editCropper() {
  open.value = true
  options.img = props.modelValue || ''
}

/** 打开弹出层结束时的回调 */
function modalOpened() {
  visible.value = true
}

/** 覆盖默认上传行为 */
function requestUpload() {}

/** 向左旋转 */
function rotateLeft() {
  cropper.value?.rotateLeft()
}

/** 向右旋转 */
function rotateRight() {
  cropper.value?.rotateRight()
}

/** 图片缩放 */
function changeScale(num) {
  num = num || 1
  cropper.value?.changeScale(num)
}

/** 上传预处理 */
function beforeUpload(file) {
  if (file.type.indexOf('image/') === -1) {
    message.error('文件格式错误，请上传图片类型，如：JPG，PNG后缀的文件。')
    return false
  }
  if (file.size / 1024 / 1024 > props.maxSize) {
    message.error(`图片大小不能超过 ${props.maxSize}MB!`)
    return false
  }
  const reader = new FileReader()
  reader.readAsDataURL(file)
  reader.onload = () => {
    options.img = reader.result
    options.filename = file.name
  }
  return false
}

/** 上传图片 */
async function uploadImg() {
  if (!options.img) {
    message.error('请先选择图片')
    return
  }

  uploading.value = true
  cropper.value?.getCropBlob(async (data) => {
    try {
      const formData = new FormData()
      formData.append('avatarfile', data, options.filename)

      const res = await uploadAvatar(formData)
      if (res.code === 200) {
        open.value = false
        visible.value = false
        const imgUrl = res.data?.imgUrl || res.data?.url
        if (imgUrl) {
          imageUrl.value = imgUrl.startsWith('http') ? imgUrl : (import.meta.env.VITE_APP_BASE_API + imgUrl)
        }
        emit('success', { url: imageUrl.value })
        message.success('头像修改成功')
      } else {
        message.error(res.msg || '上传失败')
      }
    } catch (error) {
      console.error('上传头像失败:', error)
      message.error('上传头像失败')
    } finally {
      uploading.value = false
    }
  })
}

/** 实时预览 */
function realTime(data) {
  options.previews = data
}

/** 关闭窗口 */
function closeDialog() {
  options.img = props.modelValue || ''
  visible.value = false
}
</script>

<style lang="scss" scoped>
.user-info-head {
  position: relative;
  display: inline-block;
  height: 120px;
  cursor: pointer;
}

.user-info-head:hover::after {
  content: '+';
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  color: #eee;
  background: rgba(0, 0, 0, 0.5);
  font-size: 24px;
  font-style: normal;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  cursor: pointer;
  line-height: 110px;
  border-radius: 50%;
}

.img-circle {
  border-radius: 50%;
}

.img-lg {
  width: 120px;
  height: 120px;
  object-fit: cover;
}

.avatar-placeholder {
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: #e4e7ed;
  display: flex;
  align-items: center;
  justify-content: center;

  .el-icon {
    font-size: 32px;
    color: #909399;
  }
}

.avatar-upload-preview {
  position: relative;
  top: 50%;
  transform: translate(50%, -50%);
  display: block;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  overflow: hidden;
  border: 1px solid #ddd;
  background: #f5f7fa;

  img {
    position: absolute;
    top: 0;
    left: 0;
  }
}
</style>