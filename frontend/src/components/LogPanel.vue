<script setup>
import { ui, clearLogs } from '../store';
</script>

<template>
  <details class="log-panel" open>
    <summary>
      <span>接口调用日志</span>
      <button class="btn small" type="button" @click.prevent.stop="clearLogs">清空</button>
    </summary>
    <pre id="log">{{ ui.logs.length ? ui.logs.join('\n\n') : '暂无调用记录' }}</pre>
  </details>
</template>
