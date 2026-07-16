<template>
  <el-dialog model-value :title="doc.filename" width="80%" top="4vh" @close="close">
    <div v-loading="loading" class="preview-body">
      <!-- PDF / 圖片 / 純文字:瀏覽器原生檢視 -->
      <iframe v-if="mode === 'iframe' && url" :src="url" class="frame" />

      <!-- Word (.docx):docx-preview 渲染,v-show 確保容器在渲染前就存在 -->
      <div v-show="mode === 'docx'" ref="docxContainer" class="docx-box" />

      <!-- Excel / CSV:多工作表 tab + 表格 -->
      <template v-if="mode === 'sheet'">
        <div v-if="truncated" class="hint">僅預覽每個工作表前 {{ MAX_ROWS }} 列,完整內容請下載原檔</div>
        <el-tabs v-model="activeSheet">
          <el-tab-pane v-for="s in sheets" :key="s.name" :label="s.name" :name="s.name">
            <div class="sheet-scroll">
              <table class="sheet-table">
                <tbody>
                  <tr v-for="(row, ri) in s.rows" :key="ri">
                    <component :is="ri === 0 ? 'th' : 'td'" v-for="(cell, ci) in row" :key="ci">
                      {{ cell }}
                    </component>
                  </tr>
                </tbody>
              </table>
            </div>
          </el-tab-pane>
        </el-tabs>
      </template>

      <!-- 其他格式:Tika 抽文字 fallback -->
      <template v-if="mode === 'text'">
        <div class="hint">以純文字模式預覽,完整格式請下載原檔</div>
        <pre class="text-box">{{ textContent }}</pre>
      </template>

      <el-empty v-if="mode === 'none' && !loading" description="此檔案無可預覽的內容,請下載檢視" />
    </div>
    <template #footer>
      <el-button @click="downloadFile(doc.id, null, doc.filename)">下載</el-button>
      <el-button type="primary" @click="close">關閉</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { renderAsync } from 'docx-preview'
import * as XLSX from 'xlsx'
import { fetchFileBlob, getDocText, downloadFile } from '../api/dms'

// 以 axios(帶 JWT)抓 blob 再渲染/餵給 iframe,因為 iframe 的請求無法帶 Authorization header。
const props = defineProps({ doc: { type: Object, required: true } })
const emit = defineEmits(['close'])

const MAX_ROWS = 500

const mode = ref('')          // iframe | docx | sheet | text | none
const url = ref('')
const loading = ref(true)
const docxContainer = ref(null)
const sheets = ref([])
const activeSheet = ref('')
const truncated = ref(false)
const textContent = ref('')

const extOf = (name) => {
  const i = (name || '').lastIndexOf('.')
  return i > 0 ? name.slice(i + 1).toLowerCase() : ''
}

const iframeable = (mime) =>
  mime === 'application/pdf' || mime?.startsWith('image/') || mime?.startsWith('text/')

onMounted(async () => {
  const ext = extOf(props.doc.filename)
  try {
    if (ext === 'docx') {
      mode.value = 'docx'
      const res = await fetchFileBlob(props.doc.id, { preview: true })
      await renderAsync(res.data, docxContainer.value)
    } else if (['xlsx', 'xls', 'csv'].includes(ext)) {
      mode.value = 'sheet'
      const res = await fetchFileBlob(props.doc.id, { preview: true })
      const wb = XLSX.read(await res.data.arrayBuffer(), { type: 'array' })
      sheets.value = wb.SheetNames.map((name) => {
        const rows = XLSX.utils.sheet_to_json(wb.Sheets[name], { header: 1, defval: '' })
        if (rows.length > MAX_ROWS) truncated.value = true
        return { name, rows: rows.slice(0, MAX_ROWS) }
      })
      activeSheet.value = wb.SheetNames[0] || ''
    } else if (ext === 'pdf' || iframeable(props.doc.mime)) {
      mode.value = 'iframe'
      const res = await fetchFileBlob(props.doc.id, { preview: true })
      const type = res.headers['content-type'] || props.doc.mime
      url.value = URL.createObjectURL(new Blob([res.data], { type }))
    } else {
      // .doc / .ppt / .pptx 等:後端 Tika 抽純文字
      const text = await getDocText(props.doc.id)
      if (text?.trim()) {
        mode.value = 'text'
        textContent.value = text
      } else {
        mode.value = 'none'
      }
    }
  } catch {
    mode.value = 'none'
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

.hint {
  margin-bottom: 10px; padding: 6px 12px;
  background: var(--eg-accent-bg); border-radius: 6px;
  color: var(--eg-tag-text); font-size: 12px;
}

/* Word */
.docx-box { max-height: 72vh; overflow: auto; background: #f0f2f1; }
.docx-box :deep(.docx-wrapper) { background: transparent; padding: 16px 0; }

/* Excel */
.sheet-scroll { max-height: 62vh; overflow: auto; }
.sheet-table { border-collapse: collapse; font-size: 13px; }
.sheet-table th, .sheet-table td {
  border: 1px solid var(--eg-divider);
  padding: 4px 10px; white-space: nowrap; text-align: left;
}
.sheet-table th {
  background: var(--eg-thead-bg); color: var(--eg-text-secondary);
  font-weight: 700; position: sticky; top: 0;
}

/* 純文字 fallback */
.text-box {
  max-height: 66vh; overflow: auto; margin: 0;
  padding: 14px 16px; background: var(--eg-thead-bg);
  border: 1px solid var(--eg-divider); border-radius: 8px;
  font-family: inherit; font-size: 13px; line-height: 1.8;
  white-space: pre-wrap; word-break: break-word;
  color: var(--eg-ink);
}
</style>
