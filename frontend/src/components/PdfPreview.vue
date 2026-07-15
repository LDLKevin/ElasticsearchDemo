<template>
  <el-dialog model-value :title="doc.filename" width="80%" top="4vh" @close="close">
    <div v-loading="loading" class="preview-body">
      <iframe v-if="url" :src="url" class="frame" />
      <el-empty v-else-if="!loading" description="此檔案格式不支援線上預覽，請下載檢視" />
    </div>
    <template #footer>
      <el-button @click="downloadFile(doc.id, null, doc.filename)">下載</el-button>
      <el-button type="primary" @click="close">關閉</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { fetchFileBlob, downloadFile } from '../api/dms'

// 以 axios（帶 JWT）抓 blob 再用 object URL 餵給 iframe，
// 因為 iframe 的請求無法帶 Authorization header。
const props = defineProps({ doc: { type: Object, required: true } })
const emit = defineEmits(['close'])

const url = ref('')
const loading = ref(true)

const previewable = (mime) =>
  mime === 'application/pdf' || mime?.startsWith('image/') || mime?.startsWith('text/')

onMounted(async () => {
  try {
    if (!previewable(props.doc.mime)) return
    const res = await fetchFileBlob(props.doc.id, { preview: true })
    const type = res.headers['content-type'] || props.doc.mime
    url.value = URL.createObjectURL(new Blob([res.data], { type }))
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  if (url.value) URL.revokeObjectURL(url.value)
})

function close() {
  emit('close')
}
</script>

<style scoped>
.preview-body { min-height: 200px; }
.frame { width: 100%; height: 72vh; border: none; }
</style>
