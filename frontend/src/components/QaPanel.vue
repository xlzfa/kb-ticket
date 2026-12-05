<script setup>
import { ref } from 'vue';
import { api } from '../api';
import { ui, toast } from '../store';

const question = ref('');
const askedQuestion = ref('');
const result = ref(null);
const asking = ref(false);
const transferring = ref(false);

async function ask() {
  const text = question.value.trim();
  if (!text) {
    toast('请输入问题', 'error');
    return;
  }

  asking.value = true;
  try {
    result.value = await api('/qa/ask', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ question: text }),
    });
    askedQuestion.value = text;
  } catch (error) {
    toast(error.message, 'error');
  } finally {
    asking.value = false;
  }
}

async function transfer() {
  if (!askedQuestion.value) {
    toast('没有可转人工的问题', 'error');
    return;
  }

  transferring.value = true;
  try {
    const ticket = await api('/ticket/create', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ question: askedQuestion.value }),
    });
    toast(`工单已创建：${ticket?.id ? `#${ticket.id}` : '成功'}`, 'success');
    ui.ticketsDirty += 1;
    ui.activeTab = 'ticket';
  } catch (error) {
    toast(error.message, 'error');
  } finally {
    transferring.value = false;
  }
}
</script>

<template>
  <section class="tab-panel">
    <div class="card">
      <h2>知识库问答</h2>
      <textarea
        v-model="question"
        rows="3"
        placeholder="输入你的问题，例如：这份文档里的报销流程是什么？"
        @keydown.ctrl.enter="ask"
      ></textarea>
      <div class="row end">
        <button class="btn primary" type="button" :disabled="asking" @click="ask">
          {{ asking ? '思考中…' : '提问' }}
        </button>
      </div>
    </div>

    <div v-if="result" class="card">
      <div class="card-head">
        <h2>回答</h2>
        <span class="pill" :class="result.canCreateTicket ? 'warn' : 'ok'">
          {{ result.canCreateTicket ? '建议转人工' : '已回答' }}
        </span>
      </div>

      <p class="answer">{{ result.answer || '(空响应)' }}</p>

      <div v-if="result.sources?.length">
        <h3>引用来源</h3>
        <ul class="sources">
          <li v-for="(source, index) in result.sources" :key="index">
            {{ source.documentName || '未知文档' }} · 片段 #{{ source.chunkIndex ?? '-' }}
          </li>
        </ul>
      </div>

      <div class="row end">
        <button
          v-if="result.canCreateTicket"
          class="btn warn"
          type="button"
          :disabled="transferring"
          @click="transfer"
        >
          {{ transferring ? '创建中…' : '转人工创建工单' }}
        </button>
      </div>
    </div>
  </section>
</template>
