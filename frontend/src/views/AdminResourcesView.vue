<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  api,
  type AdminResource,
  type AdminResourceType,
  type ConfigVersion
} from '../services/api'
import SplitLayout from '../components/SplitLayout.vue'
import Modal from '../components/Modal.vue'

const types = ref<AdminResourceType[]>([])
const resources = ref<AdminResource[]>([])
const selectedType = ref('')
const loading = ref(true)
const resourcesLoading = ref(false)
const error = ref('')

const selectedTypeInfo = computed(() => types.value.find((type) => type.type === selectedType.value) || null)
const canEdit = computed(() => selectedTypeInfo.value?.writable === true && selectedTypeInfo.value?.hasCode === true)
const canToggle = computed(() => selectedTypeInfo.value?.writable === true && selectedTypeInfo.value?.hasEnabled === true)

const summaryText = (resource: AdminResource) => {
  const entries = Object.entries(resource.summary || {}).filter(([, value]) => value !== null && value !== undefined && value !== '')
  if (entries.length === 0) return '无摘要'
  return entries.map(([key, value]) => `${key}: ${String(value)}`).join(' / ')
}

// ---- 编辑 / 草稿 / 校验 / 发布 ----
const editorOpen = ref(false)
const editorType = ref('')
const editorCode = ref('')
const editorJson = ref('')

const formData = computed({
  get: () => {
    try {
      return JSON.parse(editorJson.value)
    } catch {
      return {}
    }
  },
  set: (val) => {
    editorJson.value = JSON.stringify(val, null, 2)
  }
})

const supportsFormMode = computed(() => ['items', 'skills', 'npcTemplates'].includes(editorType.value))
const editorMsg = ref('')
const editorBusy = ref(false)
const validateResult = ref<{ valid: boolean; errors: string[] } | null>(null)
const diffText = ref('')

const openEditor = async (resource: AdminResource) => {
  editorType.value = selectedType.value
  editorCode.value = resource.code
  editorMsg.value = ''
  validateResult.value = null
  diffText.value = ''
  editorBusy.value = true
  try {
    // 优先加载已有草稿，否则以当前生效值作为编辑起点
    let base: Record<string, unknown> | null = null
    try {
      const draft = await api.adminResourceGetDraft(selectedType.value, resource.code)
      base = JSON.parse(draft.draftData)
      editorMsg.value = '已加载未发布草稿'
    } catch {
      const diff = await api.adminResourceDiff(selectedType.value, resource.code)
      base = diff.current
    }
    editorJson.value = JSON.stringify(base ?? {}, null, 2)
    editorOpen.value = true
  } catch (err) {
    error.value = err instanceof Error ? err.message : '加载配置失败'
  } finally {
    editorBusy.value = false
  }
}

const parseEditor = (): Record<string, unknown> | null => {
  try {
    return JSON.parse(editorJson.value)
  } catch {
    editorMsg.value = 'JSON 格式错误，无法解析'
    return null
  }
}

const saveDraft = async () => {
  const data = parseEditor()
  if (!data) return
  editorBusy.value = true
  try {
    await api.adminResourceSaveDraft(editorType.value, editorCode.value, data)
    editorMsg.value = '草稿已保存'
  } catch (err) {
    editorMsg.value = err instanceof Error ? err.message : '保存草稿失败'
  } finally {
    editorBusy.value = false
  }
}

const doValidate = async () => {
  const data = parseEditor()
  if (!data) return
  editorBusy.value = true
  try {
    validateResult.value = await api.adminResourceValidate(editorType.value, editorCode.value, data)
    editorMsg.value = validateResult.value.valid ? '校验通过' : '校验未通过'
  } catch (err) {
    editorMsg.value = err instanceof Error ? err.message : '校验失败'
  } finally {
    editorBusy.value = false
  }
}

const showDiff = async () => {
  const data = parseEditor()
  if (!data) return
  try {
    const diff = await api.adminResourceDiff(editorType.value, editorCode.value)
    const current = diff.current || {}
    const lines: string[] = []
    const keys = new Set([...Object.keys(current), ...Object.keys(data)])
    keys.forEach((k) => {
      const cur = JSON.stringify((current as Record<string, unknown>)[k])
      const next = JSON.stringify(data[k])
      if (cur !== next) lines.push(`${k}: ${cur ?? 'null'} → ${next ?? 'null'}`)
    })
    diffText.value = lines.length ? lines.join('\n') : '与当前生效值无差异'
  } catch (err) {
    diffText.value = err instanceof Error ? err.message : 'diff 失败'
  }
}

const publish = async () => {
  const data = parseEditor()
  if (!data) return
  if (!confirm(`确认发布 ${editorCode.value}？将先保存草稿再发布生效并生成版本。`)) return
  editorBusy.value = true
  try {
    await api.adminResourceSaveDraft(editorType.value, editorCode.value, data)
    await api.adminResourcePublish(editorType.value, editorCode.value, '后台发布')
    editorMsg.value = '已发布生效'
    editorOpen.value = false
    await loadResources(selectedType.value)
  } catch (err) {
    editorMsg.value = err instanceof Error ? err.message : '发布失败'
  } finally {
    editorBusy.value = false
  }
}

// ---- 版本 / 回滚 ----
const versionsOpen = ref(false)
const versionsCode = ref('')
const versions = ref<ConfigVersion[]>([])
const versionsBusy = ref(false)

const openVersions = async (resource: AdminResource) => {
  versionsCode.value = resource.code
  versionsBusy.value = true
  versionsOpen.value = true
  try {
    versions.value = await api.adminResourceVersions(selectedType.value, resource.code)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '版本加载失败'
  } finally {
    versionsBusy.value = false
  }
}

const rollback = async (versionNumber: number) => {
  if (!confirm(`确认回滚到版本 ${versionNumber}？将生成一条新的回滚版本。`)) return
  versionsBusy.value = true
  try {
    await api.adminResourceRollback(selectedType.value, versionsCode.value, versionNumber)
    versions.value = await api.adminResourceVersions(selectedType.value, versionsCode.value)
    await loadResources(selectedType.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '回滚失败'
  } finally {
    versionsBusy.value = false
  }
}

// ---- 启停 ----
const toggleEnabled = async (resource: AdminResource) => {
  try {
    await api.adminResourceToggleEnabled(selectedType.value, resource.code, !resource.enabled)
    await loadResources(selectedType.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '启停失败'
  }
}

const loadResources = async (type: string) => {
  if (!type) return
  resourcesLoading.value = true
  error.value = ''
  try {
    resources.value = await api.adminResources(type)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '资源加载失败'
  } finally {
    resourcesLoading.value = false
  }
}

const selectType = async (type: string) => {
  selectedType.value = type
  await loadResources(type)
}

const load = async () => {
  loading.value = true
  error.value = ''
  try {
    types.value = await api.adminResourceTypes()
    selectedType.value = types.value[0]?.type || ''
    await loadResources(selectedType.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '资源目录加载失败'
  } finally {
    loading.value = false
  }
}

const reload = async () => {
  loading.value = true
  error.value = ''
  try {
    types.value = await api.reloadAdminResources()
    if (!types.value.some((type) => type.type === selectedType.value)) {
      selectedType.value = types.value[0]?.type || ''
    }
    await loadResources(selectedType.value)
  } catch (err) {
    error.value = err instanceof Error ? err.message : '资源重载失败'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <SplitLayout :error="error" narrow-title="资源目录">
    <template #aside>
      <div v-if="loading" class="state-panel state-panel--loading">
        <strong>正在读取资源类型</strong>
        <span>从数据库模板表汇总当前可配置资源。</span>
      </div>

      <div v-else class="scroll-area flex-col gap-2">
        <button
          v-for="type in types"
          :key="type.type"
          class="btn btn-spread"
          :class="selectedType === type.type ? 'btn-primary' : 'btn-ghost'"
          @click="selectType(type.type)"
        >
          <span>{{ type.name }}</span>
          <span>{{ type.enabledCount }}/{{ type.count }}</span>
        </button>
      </div>
    </template>

    <template #default>
      <div class="page-section-head">
        <div>
          <h2>{{ selectedTypeInfo?.name || '资源' }}</h2>
          <span class="text-label">
            <template v-if="canEdit">支持草稿 → 校验 → 发布 → 版本 → 回滚，所有写操作均审计。</template>
            <template v-else>该类型暂为只读（无 code 标识，不支持版本流）。</template>
          </span>
        </div>
        <button class="btn btn-small btn-ghost" :disabled="loading || resourcesLoading" @click="reload">重载</button>
      </div>

      <div class="scroll-area item-list">
        <div v-if="resourcesLoading" class="state-panel">
          <strong>正在读取资源</strong>
          <span>查询 {{ selectedTypeInfo?.name || selectedType }} 列表。</span>
        </div>

        <article v-for="resource in resources" v-else :key="resource.type + resource.id" class="item-row">
          <div class="item-row__main">
            <div class="item-row__title">
              <span class="text-value">{{ resource.name }}</span>
              <span class="tag" :class="resource.enabled ? 'tag-success' : 'tag-danger'">{{ resource.enabled ? '启用' : '停用' }}</span>
            </div>
            <span class="text-label">{{ resource.code }}</span>
            <span class="text-label">{{ summaryText(resource) }}</span>
          </div>
          <div class="item-row__actions flex-col gap-1">
            <button v-if="canEdit" class="btn btn-small btn-primary" @click="openEditor(resource)">编辑</button>
            <button v-if="canEdit" class="btn btn-small btn-ghost" @click="openVersions(resource)">历史</button>
            <button v-if="canToggle" class="btn btn-small btn-ghost" @click="toggleEnabled(resource)">
              {{ resource.enabled ? '禁用' : '启用' }}
            </button>
          </div>
        </article>

        <div v-if="!resourcesLoading && resources.length === 0" class="state-panel">
          <strong>暂无资源</strong>
          <span>当前类型还没有数据库记录。</span>
        </div>
      </div>
    </template>
  </SplitLayout>

  <!-- 编辑 / 草稿 / 校验 / 发布 -->
  <Modal v-model:show="editorOpen" :title="`编辑 ${editorCode}`" tag="配置发布">
    <div class="flex-col gap-2">
      <!-- 表单模式(items/skills/npcTemplates) -->
      <div v-if="supportsFormMode" class="config-form">
        <div v-if="editorType === 'items'" class="form-grid">
          <div><label>名称</label><input v-model="formData.name" @input="formData = {...formData}" /></div>
          <div><label>类型</label>
            <select v-model="formData.itemType" @change="formData = {...formData}">
              <option value="CONSUMABLE">消耗品</option>
              <option value="EQUIPMENT">装备</option>
              <option value="MATERIAL">材料</option>
              <option value="MANUAL">功法玉简</option>
            </select>
          </div>
          <div><label>品质</label>
            <select v-model="formData.rarity" @change="formData = {...formData}">
              <option value="COMMON">普通</option>
              <option value="UNCOMMON">良品</option>
              <option value="RARE">稀有</option>
              <option value="EPIC">史诗</option>
              <option value="LEGENDARY">传说</option>
            </select>
          </div>
          <div><label>境界要求</label><input v-model="formData.realmRequired" @input="formData = {...formData}" /></div>
          <div><label>基础价格</label><input v-model.number="formData.basePrice" type="number" @input="formData = {...formData}" /></div>
          <div><label>堆叠上限</label><input v-model.number="formData.stackSize" type="number" @input="formData = {...formData}" /></div>
          <div style="grid-column: 1/-1;"><label>描述</label><textarea v-model="formData.description" rows="2" @input="formData = {...formData}"></textarea></div>
        </div>

        <div v-else-if="editorType === 'skills'" class="form-grid">
          <div><label>名称</label><input v-model="formData.name" @input="formData = {...formData}" /></div>
          <div><label>类型</label><input v-model="formData.type" @input="formData = {...formData}" /></div>
          <div><label>元素</label><input v-model="formData.element" @input="formData = {...formData}" /></div>
          <div><label>境界要求</label><input v-model="formData.realmRequired" @input="formData = {...formData}" /></div>
          <div><label>伤害</label><input v-model.number="formData.damage" type="number" @input="formData = {...formData}" /></div>
          <div><label>MP消耗</label><input v-model.number="formData.mpCost" type="number" @input="formData = {...formData}" /></div>
          <div style="grid-column: 1/-1;"><label>描述</label><textarea v-model="formData.description" rows="2" @input="formData = {...formData}"></textarea></div>
        </div>

        <div v-else-if="editorType === 'npcTemplates'" class="form-grid">
          <div><label>名称</label><input v-model="formData.name" @input="formData = {...formData}" /></div>
          <div><label>境界</label><input v-model="formData.realm" @input="formData = {...formData}" /></div>
          <div><label>境界等级</label><input v-model.number="formData.realmLevel" type="number" @input="formData = {...formData}" /></div>
          <div><label>HP</label><input v-model.number="formData.hp" type="number" @input="formData = {...formData}" /></div>
          <div><label>攻击</label><input v-model.number="formData.attack" type="number" @input="formData = {...formData}" /></div>
          <div><label>防御</label><input v-model.number="formData.defense" type="number" @input="formData = {...formData}" /></div>
          <div style="grid-column: 1/-1;"><label>描述</label><textarea v-model="formData.description" rows="2" @input="formData = {...formData}"></textarea></div>
        </div>
        <div class="text-label" style="margin-top: 8px;">↑ 表单改动会实时同步到下方JSON</div>
      </div>

      <textarea v-model="editorJson" class="config-editor" rows="16" spellcheck="false"></textarea>
      <p v-if="editorMsg" class="text-label">{{ editorMsg }}</p>
      <div v-if="validateResult && !validateResult.valid" class="state-panel state-panel--loading">
        <strong>校验未通过</strong>
        <span v-for="(e, i) in validateResult.errors" :key="i">{{ e }}</span>
      </div>
      <pre v-if="diffText" class="config-diff">{{ diffText }}</pre>
    </div>
    <template #footer>
      <button class="btn btn-small btn-ghost" :disabled="editorBusy" @click="showDiff">查看 diff</button>
      <button class="btn btn-small btn-ghost" :disabled="editorBusy" @click="doValidate">校验</button>
      <button class="btn btn-small btn-ghost" :disabled="editorBusy" @click="saveDraft">存草稿</button>
      <button class="btn btn-small btn-primary" :disabled="editorBusy" @click="publish">发布</button>
    </template>
  </Modal>

  <!-- 版本历史 / 回滚 -->
  <Modal v-model:show="versionsOpen" :title="`版本历史 ${versionsCode}`" tag="可回滚">
    <div v-if="versionsBusy" class="state-panel"><strong>加载中</strong></div>
    <div v-else class="flex-col gap-2">
      <article v-for="v in versions" :key="v.id" class="item-row">
        <div class="item-row__main">
          <div class="item-row__title">
            <span class="text-value">v{{ v.versionNumber }}</span>
            <span class="tag" :class="v.operationType === 'ROLLBACK' ? 'tag-danger' : 'tag-success'">{{ v.operationType }}</span>
          </div>
          <span class="text-label">{{ v.publishedAt }}</span>
        </div>
        <button class="btn btn-small btn-ghost" @click="rollback(v.versionNumber)">回滚到此</button>
      </article>
      <div v-if="versions.length === 0" class="state-panel"><strong>暂无版本</strong><span>尚未发布过。</span></div>
    </div>
  </Modal>
</template>

<style scoped>
.item-row__actions {
  flex-shrink: 0;
}
.config-editor {
  width: 100%;
  font-family: monospace;
  font-size: 12px;
  line-height: 1.5;
  padding: 8px;
  border: 1px solid var(--border-color, #ccc);
  border-radius: 4px;
  resize: vertical;
}
.config-diff {
  font-family: monospace;
  font-size: 12px;
  white-space: pre-wrap;
  background: rgba(0, 0, 0, 0.04);
  padding: 8px;
  border-radius: 4px;
  margin: 0;
}

.config-form {
  padding: 12px;
  background: #f9f9f9;
  border: 1px solid #ddd;
  border-radius: 4px;
  margin-bottom: 12px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.form-grid > div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.form-grid label {
  font-size: 12px;
  font-weight: bold;
  color: #555;
}

.form-grid input,
.form-grid select,
.form-grid textarea {
  padding: 6px 8px;
  border: 1px solid #ccc;
  border-radius: 3px;
  font-size: 13px;
}

.form-grid textarea {
  resize: vertical;
  font-family: inherit;
}
</style>
