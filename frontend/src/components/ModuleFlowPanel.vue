<script setup lang="ts">
type FlowAction = {
  key: string
  label: string
  title: string
  description: string
  action: string
  active?: boolean
  disabled?: boolean
}

type FlowState = {
  label: string
  title: string
  description: string
}

const props = withDefaults(defineProps<{
  eyebrow: string
  title: string
  description: string
  chips?: string[]
  states?: FlowState[]
  flows: FlowAction[]
  primaryAction: string
  busy?: boolean
  disabled?: boolean
  flowDisabled?: boolean
}>(), {
  chips: () => [],
  states: () => [],
  busy: false,
  disabled: false,
  flowDisabled: false
})

const emit = defineEmits<{
  primary: []
  flow: [flow: any]
}>()
</script>

<template>
  <section class="mfp">
    <!-- 标题区：精简为一行 eyebrow + title + 操作按钮 -->
    <div class="mfp-head">
      <div class="mfp-meta">
        <span class="mfp-eyebrow">{{ eyebrow }}</span>
        <h2 class="mfp-title">{{ title }}</h2>
      </div>
      <div class="mfp-actions">
        <button
          class="btn btn-primary btn-small"
          type="button"
          :disabled="disabled || busy"
          @click="emit('primary')"
        >{{ busy ? '处理中…' : primaryAction }}</button>
        <slot name="actions" />
      </div>
    </div>

    <!-- 描述：只在有内容时显示，且截断为1行 -->
    <p v-if="description" class="mfp-desc">{{ description }}</p>

    <!-- chips：最多显示3个 -->
    <div v-if="chips.length" class="mfp-chips">
      <span
        v-for="(chip, i) in chips.slice(0, 3)"
        :key="i"
        class="tag"
        :class="i === 0 ? 'tag-primary' : ''"
      >{{ chip }}</span>
    </div>

    <!-- 状态格：只在有时显示，最多3格 -->
    <div v-if="states.length || $slots.state" class="mfp-states">
      <slot name="state" />
      <div v-for="state in states.slice(0, 3)" :key="state.label" class="mfp-state-cell">
        <span class="mfp-state-label">{{ state.label }}</span>
        <strong class="mfp-state-val">{{ state.title }}</strong>
        <small class="mfp-state-desc">{{ state.description }}</small>
      </div>
    </div>

    <!-- flow 步骤：紧凑横排，去掉冗余 description -->
    <div v-if="flows.length" class="mfp-flows">
      <button
        v-for="flow in flows"
        :key="flow.key"
        class="mfp-flow-btn"
        :class="{ active: flow.active, disabled: flow.disabled }"
        type="button"
        :disabled="flowDisabled || flow.disabled"
        @click="emit('flow', flow)"
      >
        <span class="mfp-flow-label">{{ flow.label }}</span>
        <span class="mfp-flow-action">{{ flow.action }}</span>
      </button>
    </div>

    <slot name="after" />
  </section>
</template>

<style scoped>
.mfp {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px 16px;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-left: 3px solid var(--color-primary);
  border-radius: 8px;
  margin-bottom: 4px;
}

.mfp-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.mfp-meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.mfp-eyebrow {
  font-size: 11px;
  font-weight: 600;
  color: var(--color-primary);
  letter-spacing: 0.5px;
}

.mfp-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--color-text);
  margin: 0;
  line-height: 1.3;
}

.mfp-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.mfp-desc {
  font-size: 13px;
  font-weight: 500;
  color: var(--ink-muted);
  line-height: 1.65;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  margin: 0;
}

.mfp-chips {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.mfp-states {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(120px, 1fr));
  gap: 6px;
}

.mfp-state-cell {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 8px 10px;
  background: var(--color-bg-accent);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  min-width: 0;
}

.mfp-state-label {
  font-size: 10px;
  color: var(--color-muted);
  letter-spacing: 0.3px;
}

.mfp-state-val {
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.mfp-state-desc {
  font-size: 12px;
  color: var(--ink-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* flow 步骤横排 */
.mfp-flows {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.mfp-flow-btn {
  display: inline-flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  padding: 7px 12px;
  background: var(--color-bg-accent);
  border: 1px solid var(--color-border);
  border-radius: 6px;
  cursor: pointer;
  transition: all var(--motion-fast);
  text-align: left;
  min-width: 80px;
}

.mfp-flow-btn:hover:not(:disabled) {
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
}

.mfp-flow-btn.active {
  border-color: var(--color-primary);
  background: var(--color-primary-soft);
}

.mfp-flow-btn.disabled,
.mfp-flow-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.mfp-flow-label {
  font-size: 10px;
  color: var(--color-primary);
  font-weight: 600;
}

.mfp-flow-action {
  font-size: 12px;
  color: var(--color-text);
  font-weight: 500;
}
</style>
