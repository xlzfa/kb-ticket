<script setup>
import { ref, onMounted, watch, nextTick } from 'vue';
import { api } from '../api';
import { ui, toast } from '../store';
import { TICKET_STATUS, statusInfo, fmtTime } from '../utils';

const tickets = ref([]);
const status = ref('');
const loading = ref(false);
const loadError = ref('');

const newQuestion = ref('');
const creating = ref(false);

const modalOpen = ref(false);
const completingId = ref(null);
const answer = ref('');
const completing = ref(false);
const answerInput = ref(null);

async function load(silent = true) {
  loading.value = true;
  try {
    const path = status.value === ''
      ? '/ticket/list'
      : `/ticket/list?status=${encodeURIComponent(status.value)}`;
    const data = await api(path, {}, silent);
    tickets.value = Array.isArray(data) ? data : [];
    loadError.value = '';
  } catch (error) {
    loadError.value = error.message;
    if (!silent) toast(error.message, 'error');
  } finally {
    loading.value = false;
  }
}

async function create() {
  const question = newQuestion.value.trim();
  if (!question) {
    toast('请输入工单问题', 'error');
    return;
  }

  creating.value = true;
  try {
    const ticket = await api('/ticket/create', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ question }),
    });
    toast(`工单已创建：#${ticket.id}`, 'success');
    newQuestion.value = '';
    await load(false);
  } catch (error) {
    toast(error.message, 'error');
  } finally {
    creating.value = false;
  }
}

async function start(ticket) {
  try {
    await api(`/ticket/${ticket.id}/processing`, { method: 'PUT' });
    toast(`工单 #${ticket.id} 已开始处理`, 'success');
    await load(true);
  } catch (error) {
    toast(error.message, 'error');
  }
}

function openComplete(ticket) {
  completingId.value = ticket.id;
  answer.value = ticket.answer || '';
  modalOpen.value = true;
  nextTick(() => answerInput.value?.focus());
}

function closeModal() {
  if (completing.value) return;
  modalOpen.value = false;
  completingId.value = null;
}

async function confirmComplete() {
  const text = answer.value.trim();
  if (!text) {
    toast('请填写人工答案', 'error');
    return;
  }

  completing.value = true;
  try {
    await api(`/ticket/${completingId.value}/complete`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ answer: text }),
    });
    toast(`工单 #${completingId.value} 已完成`, 'success');
    modalOpen.value = false;
    completingId.value = null;
    await load(false);
  } catch (error) {
    toast(error.message, 'error');
  } finally {
    completing.value = false;
  }
}

onMounted(() => load(true));

watch(status, () => load(true));
watch(() => ui.ticketsDirty, () => load(true));
</script>

<template>
  <section class="tab-panel">
    <div class="card">
      <h2>手工创建工单</h2>
      <form class="row" @submit.prevent="create">
        <input v-model="newQuestion" type="text" placeholder="工单问题">
        <button type="submit" class="btn primary" :disabled="creating">
          {{ creating ? '创建中…' : '创建' }}
        </button>
      </form>
    </div>

    <div class="card">
      <div class="card-head">
        <h2>工单列表</h2>
        <div class="row tight">
          <select v-model="status">
            <option value="">全部状态</option>
            <option value="0">待处理</option>
            <option value="1">处理中</option>
            <option value="2">已完成</option>
          </select>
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
            <th>问题</th>
            <th>状态</th>
            <th>人工答案</th>
            <th>更新时间</th>
            <th>操作</th>
          </tr>
          </thead>
          <tbody>
          <tr v-if="loadError">
            <td colspan="6" class="empty">加载失败：{{ loadError }}</td>
          </tr>
          <tr v-else-if="tickets.length === 0">
            <td colspan="6" class="empty">
              {{ loading ? '加载中…' : '暂无工单' }}
            </td>
          </tr>
          <tr v-for="ticket in tickets" :key="ticket.id">
            <td>{{ ticket.id }}</td>
            <td>{{ ticket.question }}</td>
            <td>
              <span class="pill" :class="statusInfo(TICKET_STATUS, ticket.status)[1]">
                {{ statusInfo(TICKET_STATUS, ticket.status)[0] }}
              </span>
            </td>
            <td class="answer-cell" :title="ticket.answer || ''">{{ ticket.answer || '-' }}</td>
            <td>{{ fmtTime(ticket.updatedAt) }}</td>
            <td class="actions">
              <button
                v-if="ticket.status === 0"
                class="btn small"
                type="button"
                @click="start(ticket)"
              >
                开始处理
              </button>
              <button
                v-if="ticket.status !== 2"
                class="btn small primary"
                type="button"
                @click="openComplete(ticket)"
              >
                完成
              </button>
            </td>
          </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div v-if="modalOpen" class="modal" @click.self="closeModal">
      <div class="modal-box">
        <h3>完成工单 <span>#{{ completingId }}</span></h3>
        <textarea
          ref="answerInput"
          v-model="answer"
          rows="4"
          placeholder="填写人工答案"
        ></textarea>
        <div class="row end">
          <button class="btn" type="button" :disabled="completing" @click="closeModal">取消</button>
          <button class="btn primary" type="button" :disabled="completing" @click="confirmComplete">
            {{ completing ? '提交中…' : '确认完成' }}
          </button>
        </div>
      </div>
    </div>
  </section>
</template>
