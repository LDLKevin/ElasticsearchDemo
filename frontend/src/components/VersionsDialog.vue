<template>
  <el-dialog model-value :title="`版本歷史 — ${doc.filename}`" width="560" @close="$emit('close')">
    <div class="new-ver">
      <el-upload :auto-upload="false" :limit="1" :show-file-list="false" :on-change="onNewVersion">
        <el-button type="primary" :loading="uploading">上傳新版本</el-button>
      </el-upload>
    </div>
    <el-table :data="versions" v-loading="loading" size="small">
      <el-table-column label="版本" width="70" align="center">
        <template #default="{ row }">
          v{{ row.versionNo }}
          <el-tag v-if="row.versionNo === currentVersion" size="small" type="success">目前</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="filename" label="檔名" min-width="160" />
      <el-table-column label="大小" width="90">
        <template #default="{ row }">{{ formatSize(row.sizeBytes) }}</template>
      </el-table-column>
      <el-table-column prop="uploadedBy" label="上傳者" width="90" />
      <el-table-column label="時間" width="150">
        <template #default="{ row }">{{ formatTime(row.uploadedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="80">
        <template #default="{ row }">
          <el-button link type="primary"
                     @click="downloadFile(doc.id, row.versionNo, row.filename)">下載</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-dialog>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getDocument, uploadVersion, downloadFile, formatSize, formatTime } from '../api/dms'

const props = defineProps({ doc: { type: Object, required: true } })
const emit = defineEmits(['close', 'changed'])

const versions = ref([])
const currentVersion = ref(null)
const loading = ref(false)
const uploading = ref(false)

onMounted(load)

async function load() {
  loading.value = true
  try {
    const detail = await getDocument(props.doc.id)
    versions.value = detail.versions
    currentVersion.value = detail.document.currentVersion
  } finally {
    loading.value = false
  }
}

async function onNewVersion(uploadFile) {
  uploading.value = true
  try {
    await uploadVersion(props.doc.id, uploadFile.raw)
    ElMessage.success('新版本已上傳')
    await load()
    emit('changed')
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.new-ver { margin-bottom: 12px; }
</style>
