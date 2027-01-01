(() => {
  const STORAGE_KEY = "tuwen-chats-v1";
  const STREAM_URL = "/chat/stream";
  const SYNC_URL = "/chat/sync";

  const els = {
    sidebar: document.getElementById("sidebar"),
    backdrop: document.getElementById("sidebarBackdrop"),
    btnMenu: document.getElementById("btnMenu"),
    btnNewChat: document.getElementById("btnNewChat"),
    historyList: document.getElementById("historyList"),
    mainTitle: document.getElementById("mainTitle"),
    welcome: document.getElementById("welcome"),
    messages: document.getElementById("messages"),
    chatScroll: document.getElementById("chatScroll"),
    form: document.getElementById("chatForm"),
    input: document.getElementById("questionInput"),
    btnSend: document.getElementById("btnSend"),
    suggestions: document.getElementById("suggestions"),
  };

  let conversations = loadConversations();
  let currentId = conversations[0]?.id || null;
  let sending = false;
  let activeAbort = null;

  function loadConversations() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : [];
    } catch {
      return [];
    }
  }

  function saveConversations() {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(conversations));
  }

  function uid() {
    return `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
  }

  function titleFrom(text) {
    const t = text.replace(/\s+/g, " ").trim();
    return t.length > 22 ? `${t.slice(0, 22)}…` : t || "新对话";
  }

  function currentConversation() {
    return conversations.find((c) => c.id === currentId) || null;
  }

  function ensureConversation(firstQuestion) {
    let conv = currentConversation();
    if (!conv) {
      conv = {
        id: uid(),
        title: titleFrom(firstQuestion),
        messages: [],
        updatedAt: Date.now(),
      };
      conversations.unshift(conv);
      currentId = conv.id;
    }
    return conv;
  }

  function renderHistory() {
    els.historyList.innerHTML = "";
    if (!conversations.length) {
      els.historyList.innerHTML = `<div class="history-empty">暂无历史，开始提问吧</div>`;
      return;
    }
    conversations.forEach((c) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `history-item${c.id === currentId ? " active" : ""}`;
      btn.textContent = c.title;
      btn.addEventListener("click", () => {
        if (sending) return;
        currentId = c.id;
        closeSidebar();
        renderAll();
      });
      els.historyList.appendChild(btn);
    });
  }

  const AGENT_MARK = /【(步骤(?:\s*\d+)?|思考|行动|观察|状态|错误|最终行程|提示)】/;
  const FINAL_MARK = "【最终行程】";

  function parseAgentStream(raw) {
    const text = raw || "";
    const idx = text.indexOf(FINAL_MARK);
    return {
      isAgent: AGENT_MARK.test(text),
      hasFinal: idx >= 0,
      answer: idx >= 0 ? text.slice(idx + FINAL_MARK.length).trim() : "",
    };
  }

  function dedupeMarkdownImages(text) {
    const seen = new Set();
    return String(text || "").replace(/!\[([^\]]*)]\(([^)]+)\)/g, (full, _alt, url) => {
      const key = String(url || "").trim();
      if (!key || seen.has(key)) return "";
      seen.add(key);
      return full;
    });
  }

  function visibleAssistantContent(message) {
    const raw = message.raw || message.content || "";
    const parsed = parseAgentStream(raw);
    if (!parsed.isAgent) return dedupeMarkdownImages(raw);
    if (parsed.hasFinal) return dedupeMarkdownImages(parsed.answer);
    return "";
  }

  function renderMarkdown(text) {
    if (typeof marked === "undefined" || typeof DOMPurify === "undefined") {
      return escapeHtml(text).replace(/\n/g, "<br>");
    }
    marked.setOptions({ breaks: true, gfm: true });
    return DOMPurify.sanitize(marked.parse(text || ""));
  }

  function escapeHtml(s) {
    return String(s)
      .replaceAll("&", "&amp;")
      .replaceAll("<", "&lt;")
      .replaceAll(">", "&gt;")
      .replaceAll('"', "&quot;");
  }

  function renderMessages() {
    const conv = currentConversation();
    const hasMessages = Boolean(conv?.messages?.length);

    els.welcome.hidden = hasMessages;
    els.messages.hidden = !hasMessages;
    els.mainTitle.textContent = conv?.title || "新对话";

    if (!hasMessages) {
      els.messages.innerHTML = "";
      return;
    }

    els.messages.innerHTML = conv.messages
      .map((m) => {
        if (m.role === "user") {
          return `
            <article class="msg msg-user">
              <div class="avatar">我</div>
              <div class="bubble">${escapeHtml(m.content)}</div>
            </article>`;
        }
        const visible = visibleAssistantContent(m);
        if (m.pending && !visible) {
          return `
            <article class="msg msg-assistant" data-pending="1">
              <div class="avatar">途</div>
              <div class="bubble">
                <div class="typing" aria-label="正在思考">
                  <span></span><span></span><span></span>
                </div>
              </div>
            </article>`;
        }
        return `
          <article class="msg msg-assistant${m.pending ? " is-streaming" : ""}">
            <div class="avatar">途</div>
            <div class="bubble">
              <div class="md">${renderMarkdown(visible)}</div>
              ${m.pending ? '<span class="stream-caret" aria-hidden="true"></span>' : ""}
            </div>
          </article>`;
      })
      .join("");

    scrollToBottom();
  }

  function updateLastAssistantView(message) {
    const article = els.messages.querySelector(".msg-assistant:last-of-type");
    if (!article) {
      renderMessages();
      return;
    }
    const bubble = article.querySelector(".bubble");
    if (!bubble) {
      renderMessages();
      return;
    }

    const visible = visibleAssistantContent(message);
    if (message.pending && !visible) {
      article.dataset.pending = "1";
      article.classList.remove("is-streaming");
      bubble.innerHTML = `
        <div class="typing" aria-label="正在思考">
          <span></span><span></span><span></span>
        </div>`;
    } else {
      delete article.dataset.pending;
      article.classList.toggle("is-streaming", Boolean(message.pending));
      bubble.innerHTML = `
        <div class="md">${renderMarkdown(visible)}</div>
        ${message.pending ? '<span class="stream-caret" aria-hidden="true"></span>' : ""}`;
    }
    scrollToBottom();
  }

  function scrollToBottom() {
    requestAnimationFrame(() => {
      els.chatScroll.scrollTop = els.chatScroll.scrollHeight;
    });
  }

  function renderAll() {
    renderHistory();
    renderMessages();
    syncSendState();
  }

  function syncSendState() {
    const hasText = els.input.value.trim().length > 0;
    els.btnSend.disabled = sending || !hasText;
  }

  function autoResize() {
    els.input.style.height = "auto";
    els.input.style.height = `${Math.min(els.input.scrollHeight, 160)}px`;
  }

  function openSidebar() {
    els.sidebar.classList.add("open");
    els.backdrop.hidden = false;
  }

  function closeSidebar() {
    els.sidebar.classList.remove("open");
    els.backdrop.hidden = true;
  }

  function startNewChat() {
    if (sending && activeAbort) {
      activeAbort.abort();
    }
    currentId = null;
    closeSidebar();
    renderAll();
    els.input.focus();
  }

  /**
   * 解析 Spring WebFlux TEXT_EVENT_STREAM（Flux&lt;String&gt;）片段。
   * 事件以空行分隔；多行 data: 按规范用 \\n 拼接。
   */
  function consumeSseBuffer(buffer) {
    const parts = buffer.split(/\r?\n\r?\n/);
    const rest = parts.pop() ?? "";
    const chunks = [];

    for (const part of parts) {
      if (!part.trim()) continue;
      const dataLines = [];
      for (const line of part.split(/\r?\n/)) {
        if (line.startsWith(":") || line.startsWith("event:") || line.startsWith("id:") || line.startsWith("retry:")) {
          continue;
        }
        if (line.startsWith("data:")) {
          let value = line.slice(5);
          if (value.startsWith(" ")) value = value.slice(1);
          dataLines.push(value);
        }
      }
      if (dataLines.length) {
        chunks.push(dataLines.join("\n"));
      }
    }

    return { chunks, rest };
  }

  async function readSseReply(res, onChunk) {
    if (!res.body) {
      const text = await res.text();
      if (text) onChunk(text);
      return;
    }

    const reader = res.body.getReader();
    const decoder = new TextDecoder("utf-8");
    let buffer = "";

    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const { chunks, rest } = consumeSseBuffer(buffer);
      buffer = rest;
      for (const chunk of chunks) {
        onChunk(chunk);
      }
    }

    buffer += decoder.decode();
    if (buffer.trim()) {
      const { chunks } = consumeSseBuffer(`${buffer}\n\n`);
      for (const chunk of chunks) {
        onChunk(chunk);
      }
      // 非标准尾包：整段纯文本
      if (!chunks.length && buffer.trim() && !buffer.includes("data:")) {
        onChunk(buffer.trim());
      }
    }
  }

  async function requestStream(question, sessionId, signal, onChunk) {
    const body = new URLSearchParams();
    body.set("question", question);
    body.set("sessionId", sessionId);

    const res = await fetch(STREAM_URL, {
      method: "POST",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
        Accept: "text/event-stream",
      },
      body,
      signal,
    });

    if (!res.ok) {
      const errText = await res.text().catch(() => "");
      throw new Error(`流式请求失败（${res.status}）${errText ? `：${errText}` : ""}`);
    }

    await readSseReply(res, onChunk);
  }

  async function requestSync(question, sessionId, signal) {
    const body = new URLSearchParams();
    body.set("question", question);
    body.set("sessionId", sessionId);

    const res = await fetch(SYNC_URL, {
      method: "POST",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
      },
      body,
      signal,
    });

    const text = await res.text();
    if (!res.ok) {
      throw new Error(`同步请求失败（${res.status}）${text ? `：${text}` : ""}`);
    }
    return text;
  }

  async function sendQuestion(question) {
    const text = question.trim();
    if (!text || sending) return;

    const conv = ensureConversation(text);
    if (!conv.messages.length) {
      conv.title = titleFrom(text);
    }

    conv.messages.push({ role: "user", content: text });
    const assistantMsg = { role: "assistant", content: "", pending: true };
    conv.messages.push(assistantMsg);
    conv.updatedAt = Date.now();

    conversations = [conv, ...conversations.filter((c) => c.id !== conv.id)];
    saveConversations();

    els.input.value = "";
    autoResize();
    sending = true;
    syncSendState();
    renderAll();

    const abort = new AbortController();
    activeAbort = abort;
    let gotAny = false;

    try {
      await requestStream(text, conv.id, abort.signal, (chunk) => {
        if (!chunk) return;
        gotAny = true;
        assistantMsg.raw = `${assistantMsg.raw || ""}${chunk}`;
        assistantMsg.content = visibleAssistantContent(assistantMsg);
        assistantMsg.pending = true;
        updateLastAssistantView(assistantMsg);
      });

      assistantMsg.pending = false;
      assistantMsg.content = visibleAssistantContent(assistantMsg);
      if (!assistantMsg.content) {
        assistantMsg.content = "（空回复）";
      }
    } catch (err) {
      if (err?.name === "AbortError") {
        assistantMsg.pending = false;
        if (!assistantMsg.content) {
          assistantMsg.content = "（已取消）";
        }
      } else if (gotAny) {
        // 已有部分流式内容，保留并附注
        assistantMsg.pending = false;
        if (!assistantMsg.content) {
          assistantMsg.content = `请求中断：${err?.message || "未知错误"}`;
        }
      } else {
        // 流式完全失败时降级 /chat/sync（避免重复调用 Agent：仅未收到任何分片时）
        try {
          const fallback = await requestSync(text, conv.id, abort.signal);
          assistantMsg.raw = fallback || "";
          assistantMsg.content = visibleAssistantContent(assistantMsg) || fallback || "（空回复）";
        } catch (syncErr) {
          assistantMsg.content =
            `请求失败：${syncErr?.message || err?.message || "请确认后端已启动"}`;
        }
        assistantMsg.pending = false;
      }
    } finally {
      assistantMsg.pending = false;
      conv.updatedAt = Date.now();
      saveConversations();
      sending = false;
      activeAbort = null;
      syncSendState();
      updateLastAssistantView(assistantMsg);
      renderHistory();
      els.input.focus();
    }
  }

  els.form.addEventListener("submit", (e) => {
    e.preventDefault();
    sendQuestion(els.input.value);
  });

  els.input.addEventListener("input", () => {
    autoResize();
    syncSendState();
  });

  els.input.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      e.preventDefault();
      sendQuestion(els.input.value);
    }
  });

  els.btnNewChat.addEventListener("click", startNewChat);
  els.btnMenu.addEventListener("click", openSidebar);
  els.backdrop.addEventListener("click", closeSidebar);

  els.suggestions.addEventListener("click", (e) => {
    const chip = e.target.closest(".chip");
    if (!chip) return;
    sendQuestion(chip.dataset.q || chip.textContent);
  });

  renderAll();
  els.input.focus();
})();
