<template>
  <div class="ai-assistant">
    <!-- 悬浮球 -->
    <div class="ai-fab" :class="{ 'ai-fab--open': visible }" @click="toggle">
      <i class="el-icon-chat-dot-round"></i>
      <span v-if="!visible" class="ai-fab__label">AI 助手</span>
    </div>

    <!-- 对话抽屉 -->
    <transition name="ai-slide">
      <div v-show="visible" class="ai-drawer">
        <div class="ai-drawer__header">
          <span class="ai-drawer__title">
            <i class="el-icon-cpu"></i>
            GIS 智能助手
            <el-tag size="mini" type="success" v-if="statusReady">在线</el-tag>
            <el-tag size="mini" type="info" v-else>未配置</el-tag>
          </span>
          <div>
            <el-button type="text" size="mini" icon="el-icon-delete" @click="clearChat"></el-button>
            <el-button type="text" size="mini" icon="el-icon-close" @click="visible = false"></el-button>
          </div>
        </div>

        <div class="ai-drawer__body" ref="msgList">
          <div v-if="messages.length === 0" class="ai-welcome">
            <p>你好，我是小图 🤖 地理信息平台智能助手</p>
            <p class="ai-welcome__hint">你可以这样问我：</p>
            <div class="ai-welcome__examples">
              <div class="ai-welcome__item" v-for="q in examples" :key="q" @click="quickAsk(q)">{{ q }}</div>
            </div>
          </div>

          <div v-for="(msg, idx) in messages" :key="idx" :class="['ai-msg', 'ai-msg--' + msg.role]">
            <div class="ai-msg__bubble">
              <div v-if="msg.role === 'assistant' && msg.steps && msg.steps.length" class="ai-msg__steps">
                <div v-for="(s, i) in msg.steps" :key="i" class="ai-step">
                  <i class="el-icon-loading" v-if="i === msg.steps.length - 1 && loading"></i>
                  <i class="el-icon-check" v-else></i>
                  <span>{{ s }}</span>
                </div>
              </div>
              <div class="ai-msg__text" v-html="renderText(msg.content)"></div>
            </div>
          </div>

          <div v-if="loading && lastMsgEmpty()" class="ai-typing">
            <span></span><span></span><span></span>
          </div>
        </div>

        <div class="ai-drawer__footer">
          <el-input
            v-model="input"
            type="textarea"
            :rows="2"
            resize="none"
            placeholder="输入问题，例如：帮我列出平台所有图层"
            @keydown.enter.native="onEnter"
            :disabled="loading" />
          <el-button type="primary" size="small" icon="el-icon-s-promotion" :loading="loading" @click="send">
            发送
          </el-button>
        </div>
      </div>
    </transition>
  </div>
</template>

<script>
import Vue from 'vue'
import { getToken } from '@/utils/auth'

export default {
  name: 'AiAssistant',
  data() {
    return {
      visible: false,
      statusReady: false,
      input: '',
      loading: false,
      messages: [],
      eventSource: null,
      examples: [
        '平台现在有哪些图层？',
        '查询工作空间列表',
        '对图层做缓冲区分析',
        '获取某个图层的预览地址'
      ]
    }
  },
  mounted() {
    this.checkStatus()
    // 注册全局触发器：任何页面可通过 this.$aiAssistant.open('预置问题') 唤起
    Vue.prototype.$aiAssistant = {
      open: (question) => this.openWithQuestion(question)
    }
  },
  beforeDestroy() {
    if (this.eventSource) {
      this.eventSource.close()
    }
  },
  methods: {
    toggle() {
      this.visible = !this.visible
    },
    // 场景化入口：外部页面唤起抽屉并预置提问（传入即自动发送）
    openWithQuestion(question) {
      this.visible = true
      if (question && question.trim()) {
        // 若正在加载，先等当前流结束（简单排队：放入输入框由用户确认）
        if (this.loading) {
          this.input = question
          return
        }
        this.quickAsk(question)
      }
    },
    checkStatus() {
      this.$axios({
        url: '/ai/status',
        method: 'get'
      }).then(res => {
        this.statusReady = res.data && res.data.keyConfigured
      }).catch(() => {
        this.statusReady = false
      })
    },
    lastMsgEmpty() {
      const last = this.messages[this.messages.length - 1]
      return !last || last.role !== 'assistant' || !last.content
    },
    quickAsk(q) {
      this.input = q
      this.send()
    },
    onEnter(e) {
      if (e.shiftKey) return
      e.preventDefault()
      this.send()
    },
    clearChat() {
      this.messages = []
      if (this.eventSource) {
        this.eventSource.close()
        this.eventSource = null
      }
      this.loading = false
    },
    send() {
      const text = this.input.trim()
      if (!text || this.loading) return

      this.messages.push({ role: 'user', content: text })
      const aiMsg = { role: 'assistant', content: '', steps: [] }
      this.messages.push(aiMsg)
      this.input = ''
      this.loading = true
      this.scrollToBottom()

      if (this.eventSource) {
        this.eventSource.close()
      }

      // EventSource 不支持自定义 header，改用 fetch + ReadableStream 读 SSE
      const ctrl = new AbortController()
      this.eventSource = { close: () => ctrl.abort() }
      const baseUrl = process.env.VUE_APP_BASE_API
      const url = baseUrl + '/ai/chat/stream?message=' + encodeURIComponent(text)

      fetch(url, {
        method: 'GET',
        headers: { 'Authorization': 'Bearer ' + getToken() },
        signal: ctrl.signal
      }).then(resp => {
        if (!resp.ok) {
          throw new Error('HTTP ' + resp.status)
        }
        const reader = resp.body.getReader()
        const decoder = new TextDecoder('utf-8')
        let buf = ''

        const pump = () => {
          return reader.read().then(({ done, value }) => {
            if (done) {
              this.loading = false
              return
            }
            buf += decoder.decode(value, { stream: true })
            // 解析 SSE 事件块
            const blocks = buf.split('\n\n')
            buf = blocks.pop()
            blocks.forEach(block => {
              let event = 'message'
              const dataLines = []
              block.split('\n').forEach(line => {
                if (line.startsWith('event:')) {
                  event = line.substring(6).trim()
                } else if (line.startsWith('data:')) {
                  dataLines.push(line.substring(5).trim())
                }
              })
              const data = dataLines.join('\n')
              this.handleSseEvent(event, data, aiMsg)
            })
            this.scrollToBottom()
            return pump()
          })
        }
        return pump()
      }).catch(err => {
        if (err.name === 'AbortError') return
        aiMsg.content = '请求失败：' + err.message
        this.loading = false
        this.scrollToBottom()
      })
    },
    handleSseEvent(event, data, aiMsg) {
      if (event === 'start') {
        // 会话开始
      } else if (event === 'step') {
        try {
          const parsed = JSON.parse(data)
          if (parsed.type === 'round') {
            aiMsg.steps.push(parsed.detail)
          } else if (parsed.type === 'tool_start') {
            aiMsg.steps.push(parsed.detail)
          } else if (parsed.type === 'tool_result') {
            if (aiMsg.steps.length) {
              aiMsg.steps[aiMsg.steps.length - 1] = aiMsg.steps[aiMsg.steps.length - 1].replace(/$/, ' ✓')
            }
          }
        } catch (e) { /* 忽略解析失败 */ }
      } else if (event === 'answer') {
        aiMsg.content += this.unescapeJson(data)
      } else if (event === 'error') {
        aiMsg.content += '\n\n⚠️ ' + this.unescapeJson(data)
      } else if (event === 'done') {
        this.loading = false
        // 完成后刷新状态（Key 可能刚配置）
        this.checkStatus()
      }
      this.scrollToBottom()
    },
    unescapeJson(s) {
      if (!s) return ''
      return s.replace(/\\n/g, '\n').replace(/\\r/g, '\r').replace(/\\t/g, '\t').replace(/\\"/g, '"').replace(/\\\\/g, '\\')
    },
    renderText(text) {
      if (!text) return ''
      // 轻量渲染：换行 + 粗体 + 行内代码，防 XSS 先转义
      const esc = text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      return esc
        .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
        .replace(/`([^`]+?)`/g, '<code>$1</code>')
        .replace(/\n/g, '<br/>')
    },
    scrollToBottom() {
      this.$nextTick(() => {
        const el = this.$refs.msgList
        if (el) {
          el.scrollTop = el.scrollHeight
        }
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.ai-assistant {
  .ai-fab {
    position: fixed;
    right: 24px;
    bottom: 32px;
    z-index: 2000;
    width: 52px;
    height: 52px;
    border-radius: 0;
    clip-path: polygon(0 0, 100% 0, 100% calc(100% - 7px), calc(100% - 7px) 100%, 0 100%);
    background: var(--ef-ink, #161616);
    color: var(--ef-panel, #fff);
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    box-shadow: none;
    transition: background-color 0.18s var(--ef-ease, ease), color 0.18s var(--ef-ease, ease);
    font-size: 24px;

    &:hover {
      background: var(--ef-signal, #fffa00);
      color: var(--ef-on-signal, #161616);
    }

    &__label {
      position: absolute;
      right: 58px;
      white-space: nowrap;
      font-size: 13px;
      background: var(--ef-ink, #161616);
      color: var(--ef-panel, #fff);
      padding: 3px 10px;
      border-radius: 0;
      opacity: 0;
      transition: opacity 0.2s;
    }

    &:hover__label {
      opacity: 1;
    }
  }

  .ai-drawer {
    position: fixed;
    right: 0;
    top: 0;
    bottom: 0;
    z-index: 2001;
    width: 420px;
    max-width: 90vw;
    background: var(--ef-panel, #fff);
    border-left: 1px solid var(--ef-ink, #161616);
    box-shadow: none;
    display: flex;
    flex-direction: column;

    &__header {
      display: flex;
      align-items: center;
      justify-content: space-between;
      padding: 14px 16px;
      border-bottom: 1px solid var(--ef-ink, #161616);
      background: var(--ef-paper, #f4f4f2);
    }

    &__title {
      font-size: 15px;
      font-weight: 600;
      color: var(--ef-ink, #161616);

      i {
        color: var(--ef-ink-2, #5c5c5c);
        margin-right: 6px;
      }

      .el-tag {
        margin-left: 8px;
      }
    }

    &__body {
      flex: 1;
      overflow-y: auto;
      padding: 16px;
      background: var(--ef-paper, #f4f4f2);
    }

    &__footer {
      padding: 12px;
      border-top: 1px solid var(--ef-rule, #d9d9d6);
      display: flex;
      gap: 8px;
      align-items: flex-end;
      background: var(--ef-panel, #fff);
    }
  }

  .ai-welcome {
    text-align: center;
    padding: 32px 12px;
    color: var(--ef-ink, #161616);
    font-size: 14px;

    &__hint {
      margin-top: 16px;
      color: var(--ef-ink-2, #5c5c5c);
      font-size: 13px;
    }

    &__examples {
      margin-top: 10px;
      display: flex;
      flex-direction: column;
      gap: 8px;
    }

    &__item {
      background: var(--ef-panel, #fff);
      color: var(--ef-ink, #161616);
      border: 1px solid var(--ef-rule, #d9d9d6);
      border-radius: 0;
      padding: 8px 12px;
      cursor: pointer;
      font-size: 13px;
      transition: all 0.2s;
      text-align: left;

      &:hover {
        border-color: var(--ef-ink, #161616);
        background: var(--ef-chip, #e4e4e0);
      }
    }
  }

  .ai-msg {
    display: flex;
    margin-bottom: 14px;

    &--user {
      justify-content: flex-end;

      .ai-msg__bubble {
        background: var(--ef-ink, #161616);
        color: var(--ef-panel, #fff);
        border-radius: 0;
      }
    }

    &--assistant {
      justify-content: flex-start;

      .ai-msg__bubble {
        background: var(--ef-panel, #fff);
        border: 1px solid var(--ef-rule, #d9d9d6);
        border-radius: 0;
      }
    }

    &__bubble {
      max-width: 88%;
      padding: 10px 12px;
      font-size: 13px;
      line-height: 1.6;
      word-break: break-word;
    }

    &__steps {
      margin-bottom: 8px;
      padding: 8px;
      background: var(--ef-paper, #f4f4f2);
      border-radius: 0;
    }

    &__text code {
      background: #f4f4f5;
      padding: 1px 5px;
      border-radius: 0;
      font-size: 12px;
      color: var(--ef-ink, #161616);
    }
  }

  .ai-step {
    font-size: 12px;
    color: var(--ef-ink-2, #5c5c5c);
    padding: 2px 0;

    i {
      margin-right: 5px;
      color: var(--ef-ink, #161616);
    }

    .el-icon-loading {
      color: var(--ef-signal, #fffa00);
    }
  }

  .ai-typing {
    display: flex;
    gap: 4px;
    padding: 8px 12px;

    span {
      width: 6px;
      height: 6px;
      border-radius: 0;
      background: var(--ef-ink, #161616);
      animation: aiBlink 1.2s infinite;

      &:nth-child(2) { animation-delay: 0.2s; }
      &:nth-child(3) { animation-delay: 0.4s; }
    }
  }

  @keyframes aiBlink {
    0%, 80%, 100% { opacity: 0.3; }
    40% { opacity: 1; }
  }

  .ai-slide-enter-active,
  .ai-slide-leave-active {
    transition: transform 0.28s ease;
  }

  .ai-slide-enter,
  .ai-slide-leave-to {
    transform: translateX(100%);
  }
}
</style>
