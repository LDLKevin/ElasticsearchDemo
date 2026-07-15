<template>
  <el-dialog model-value title="上傳文件" width="480" @close="$emit('close')">
    <el-form label-position="top">
      <el-form-item label="檔案">
        <el-upload drag :auto-upload="false" :limit="1" :on-change="onFileChange"
                   :on-remove="() => (file = null)" class="w100">
          <el-icon size="40"><UploadFilled /></el-icon>
          <div class="el-upload__text">拖曳檔案到此，或<em>點擊選擇</em></div>
          <template #tip>
            <div class="el-upload__tip">支援 PDF、Word、Excel、txt 等，上限 100MB</div>
          </template>
        </el-upload>
      </el-form-item>
      <el-form-item label="分類">
        <el-tree-select v-model="categoryId" :data="treeData" check-strictly clearable
                        :props="{ label: 'name', value: 'id' }" placeholder="不指定" class="w100" />
      </el-form-item>
      <el-form-item label="標籤（可輸入新標籤後按 Enter）">
        <el-select v-model="tags" multiple filterable allow-create default-first-option
                   placeholder="選擇或建立標籤" class="w100">
          <el-option v-for="t in allTags" :key="t" :label="t" :value="t" />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="$emit('close')">取消</el-button>
      <el-button type="primary" :loading="uploading" :disabled="!file" @click="doUpload">上傳</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadDocument } from '../api/dms'

const props = defineProps({
  categories: { type: Array, default: () => [] },
  allTags: { type: Array, default: () => [] },
  defaultCategory: { type: String, default: null }
})
const emit = defineEmits(['close', 'uploaded'])

const file = ref(null)
const categoryId = ref(props.defaultCategory)
const tags = ref([])
const uploading = ref(false)

const treeData = computed(() => {
  const byParent = {}
  for (const c of props.categories) {
    const key = c.parentId || ''
    ;(byParent[key] ||= []).push({ ...c })
  }
  const build = (parentKey) =>
    (byParent[parentKey] || []).map((n) => ({ ...n, children: build(n.id) }))
  return build('')
})

function onFileChange(uploadFile) {
  file.value = uploadFile.raw
}

async function doUpload() {
  uploading.value = true
  try {
    await uploadDocument(file.value, categoryId.value, tags.value)
    ElMessage.success('上傳成功')
    emit('uploaded')
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.w100 { width: 100%; }
</style>
