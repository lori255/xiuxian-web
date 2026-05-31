<script setup lang="ts">
type ModuleFlowAction = {
  key: string
  label: string
  title: string
  description: string
  action: string
  active?: boolean
  disabled?: boolean
}

type ModuleFlowState = {
  label: string
  title: string
  description: string
}

const props = withDefaults(defineProps<{
  eyebrow: string
  title: string
  description: string
  chips?: string[]
  states?: ModuleFlowState[]
  flows: ModuleFlowAction[]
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
  <section class="module-flow-panel">
    <div class="module-flow-panel__hero">
      <div class="module-flow-panel__main">
        <span class="text-label">{{ eyebrow }}</span>
        <h2>{{ title }}</h2>
        <p>{{ description }}</p>

        <div v-if="chips.length" class="module-flow-panel__chips">
          <span v-for="(chip, index) in chips" :key="`${chip}-${index}`" class="tag" :class="index === 0 ? 'tag-primary' : ''">
            {{ chip }}
          </span>
        </div>

        <div class="module-flow-panel__actions">
          <button class="btn btn-primary" type="button" :disabled="disabled || busy" @click="emit('primary')">
            {{ busy ? '处理中' : primaryAction }}
          </button>
          <slot name="actions" />
        </div>
      </div>

      <div v-if="states.length || $slots.state" class="module-flow-panel__state">
        <slot name="state" />
        <div v-for="state in states" :key="state.label">
          <span class="text-label">{{ state.label }}</span>
          <strong>{{ state.title }}</strong>
          <small>{{ state.description }}</small>
        </div>
      </div>
    </div>

    <div v-if="flows.length" class="module-flow-panel__grid">
      <button
        v-for="flow in props.flows"
        :key="flow.key"
        class="module-flow-panel__step"
        :class="{ active: flow.active }"
        type="button"
        :disabled="flowDisabled || busy || flow.disabled"
        @click="emit('flow', flow)">
        <span>{{ flow.label }}</span>
        <strong>{{ flow.title }}</strong>
        <small>{{ flow.description }}</small>
        <em>{{ busy ? '处理中' : flow.action }}</em>
      </button>
    </div>

    <slot name="after" />
  </section>
</template>
