<script setup>
import { ui } from './store';
import DocPanel from './components/DocPanel.vue';
import QaPanel from './components/QaPanel.vue';
import TicketPanel from './components/TicketPanel.vue';
import LogPanel from './components/LogPanel.vue';

const tabs = [
  { key: 'doc', label: '文档上传' },
  { key: 'qa', label: '知识库问答' },
  { key: 'ticket', label: '工单管理' },
];

const apiBase = import.meta.env.DEV
  ? '开发模式（/document、/qa、/ticket 代理到 :8080）'
  : window.location.origin;

function switchTab(key) {
  ui.activeTab = key;
  if (key === 'doc') ui.docsDirty += 1;
  if (key === 'ticket') ui.ticketsDirty += 1;
}
</script>

<template>
  <header class="topbar">
    <div class="brand">
      <span class="logo">KB</span>
      <div>
        <h1>KB-Ticket 控制台</h1>
        <p class="sub">知识库问答 + 工单流转 · Vue 3</p>
      </div>
    </div>
    <div class="endpoint">接口地址 <code>{{ apiBase }}</code></div>
  </header>

  <nav class="tabs">
    <button
      v-for="tab in tabs"
      :key="tab.key"
      type="button"
      class="tab"
      :class="{ active: ui.activeTab === tab.key }"
      @click="switchTab(tab.key)"
    >
      {{ tab.label }}
    </button>
  </nav>

  <main>
    <DocPanel v-show="ui.activeTab === 'doc'" />
    <QaPanel v-show="ui.activeTab === 'qa'" />
    <TicketPanel v-show="ui.activeTab === 'ticket'" />
  </main>

  <LogPanel />

  <Transition name="toast">
    <div v-if="ui.toast" :key="ui.toast.key" class="toast" :class="ui.toast.type">
      {{ ui.toast.message }}
    </div>
  </Transition>
</template>
