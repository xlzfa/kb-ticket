<script setup>
import { ref, onMounted, onUnmounted, watch } from 'vue';
import { api } from '../api';
import { ui, toast } from '../store';
import { DOC_STATUS, statusInfo, fmtTime } from '../utils';

const docs = ref([]);
const loading = ref(false);
const uploading = ref(false);
const loadError = ref('');
const autoRefresh = ref(true);
const fileInput = ref(null);

let timer = null;

async function load(silent = true) {
  loading.value = true;
  try {
    const data = await api('/document/list', {}, silent);
    docs.value = Array.isArray(data) ? data : [];
    loadError.value = '';
  } catch (error) {
    loadError.value = error.message;
    if (!silent) toast(error.message, 'error');
  } finally {
    loading.value = false;
  }
}

async function upload() {
  const input = fileInput.value;
  const file = input?.files?.[0];
  if (!file) {
    toast('请先选择文件', 'error');
    return;
  }

  const formData = new FormData();
  formData.append('file', file);

  uploading.value = true;
  try {
    const doc = await api('/document/upload', { method: 'POST', body: formData });
    if (doc) {
      toast(`上传成功：文档 #${doc.id}`, 'success');
    } else {
      toast('接口已调用，但后端返回 data=null（upload 仍是占位实现）', 'warn');
    }
    input.value = '';
    await load(true);
  } catch (error) {
    toast(error.message, 'error');
  } finally {
    uploading.value = false;
  }
}

async function refreshOne(doc) {
  try {
    const latest = await api(`/document/${doc.id}/status`);
    const [text] = statusInfo(DOC_STATUS, latest.status);
    toast(`文档 #${latest.id} 当前状态：${text}`, 'success');
    await load(true);
  } catch (error) {
    toast(error.message, 'error');
  }
}

function startPolling() {
  stopPolling();
  timer = setInterval(() => {
    if (autoRefresh.value && ui.activeTab === 'doc') {
      load(true);
    }
  }, 5000);
}

function stopPolling() {
  if (timer) {
    clearInterval(timer);
    timer = null;
  }
}

onMounted(() => {
  load(true);
  startPolling();
});

onUnmounted(stopPolling);

watch(autoRefresh, (enabled) => {
  if (enabled) startPolling();
  else stopPolling();
});

watch(() => ui.docsDirty, () => {
  if (ui.activeTab === 'doc') load(true);
});
</script>

<template>
  <section class="tab-panel">
    <div class="card">
      <h2>上传文档</h2>
      <form class="row" @submit.prevent="upload">
        <input ref="fileInput" type="file" accept=".pdf,.txt,.md,.doc,.docx">
        <button type="submit" class="btn primary" :disabled="uploading">
          {{ uploading ? '上传中…' : '上传' }}
        </button>
      </form>
      <p class="hint">
        后端当前 <code>upload</code> 为占位实现，接口返回的 <code>data</code> 可能为 null；可调用日志中查看原始响应。
      </p>
    </div>

    <div class="card">
      <div class="card-head">
        <h2>文档列表</h2>
        <div class="row tight">
          <label class="check">
            <input v-model="autoRefresh" type="checkbox">
            自动刷新
          </label>
          <button class="btn" type="button" :disabled="loading" @click="load(false)">
            {{ loading ? '刷新中…' : '刷新' }}
          </button>
        </div>
      </div>

      <div class="table-wrap">
        <table>
          <thead>
          <tr>
            <th>ID</th>
            <th>文件名</th>
            <th>状态</th>
            <th>分块数</th>
            <th>创建时间</th>
            <th></th>
          </tr>
          </thead>
          <tbody>
          <tr v-if="loadError">
            <td colspan="6" class="empty">加载失败：{{ loadError }}</td>
          </tr>
          <tr v-else-if="docs.length === 0">
            <td colspan="6" class="empty">
              {{ loading ? '加载中…' : '暂无数据，先上传一个文档' }}
            </td>
          </tr>
          <tr v-for="doc in docs" :key="doc.id">
            <td>{{ doc.id }}</td>
            <td>{{ doc.fileName || '-' }}</td>
            <td>
              <span class="pill" :class="statusInfo(DOC_STATUS, doc.status)[1]">
                {{ statusInfo(DOC_STATUS, doc.status)[0] }}
              </span>
            </td>
            <td>{{ doc.chunkCount ?? '-' }}</td>
            <td>{{ fmtTime(doc.createdAt) }}</td>
            <td>
              <button class="btn small" type="button" @click="refreshOne(doc)">刷新状态</button>
            </td>
          </tr>
          </tbody>
        </table>
      </div>
    </div>
  </section>
</template>
