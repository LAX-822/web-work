/**
 * 云栖技术博客 - 前端交互与 Ajax 通信核心脚本
 * 包含：浮动通知、代码块一键复制、Ajax 点赞、无刷新楼中楼评论、实时查重、Markdown 预览与 SVG 可视化图表
 */

// ==================== 1. 全局浮动通知 ====================
function showToast(message, type = 'success') {
    if (!message) return;
    let container = document.getElementById('toastContainer');
    if (!container) {
        container = document.createElement('div');
        container.id = 'toastContainer';
        container.className = 'toast-container';
        document.body.appendChild(container);
    }
    const item = document.createElement('div');
    item.className = `toast-msg ${type}`;
    item.textContent = message;
    container.appendChild(item);
    setTimeout(() => {
        item.style.opacity = '0';
        item.style.transition = 'opacity 0.3s';
        setTimeout(() => item.remove(), 300);
    }, 2800);
}

// ==================== 2. 代码块一键复制按钮 ====================
function initCodeCopyButtons() {
    document.querySelectorAll('.markdown-body pre').forEach(pre => {
        if (pre.querySelector('.code-copy-btn')) return;
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'code-copy-btn';
        btn.textContent = '复制代码';
        btn.addEventListener('click', async () => {
            const codeEl = pre.querySelector('code');
            const text = codeEl ? codeEl.innerText : pre.innerText;
            try {
                await navigator.clipboard.writeText(text);
                btn.textContent = '已复制 ✓';
                setTimeout(() => (btn.textContent = '复制代码'), 1600);
            } catch (e) {
                showToast('复制失败，请手动选择复制', 'error');
            }
        });
        pre.appendChild(btn);
    });
}

// ==================== 3. 文章详情页 Ajax 无刷新点赞 ====================
async function likeArticle(articleId, btnEl) {
    try {
        const res = await fetch(`/api/articles/${articleId}/like`, { method: 'POST' });
        const json = await res.json();
        if (json.success) {
            const countSpan = document.getElementById('articleLikeCount');
            if (countSpan) countSpan.textContent = json.data;
            if (btnEl) btnEl.classList.add('liked');
            showToast(json.message, 'success');
        } else {
            showToast(json.message || '点赞失败', 'error');
        }
    } catch (err) {
        showToast('网络请求异常，请稍后重试', 'error');
    }
}

// ==================== 4. 文章详情页 Ajax 楼中楼评论互动 ====================
function setReplyTarget(commentId, nickname) {
    const parentInput = document.getElementById('commentParentId');
    const banner = document.getElementById('replyTargetBanner');
    const nameSpan = document.getElementById('replyTargetName');
    const textarea = document.getElementById('commentContent');
    if (!parentInput || !textarea) return;

    parentInput.value = commentId;
    if (nameSpan) nameSpan.textContent = '@' + nickname;
    if (banner) banner.style.display = 'flex';
    textarea.placeholder = `回复 @${nickname}：写下你的见解...`;
    textarea.focus();
}

function clearReplyTarget() {
    const parentInput = document.getElementById('commentParentId');
    const banner = document.getElementById('replyTargetBanner');
    const textarea = document.getElementById('commentContent');
    if (parentInput) parentInput.value = '';
    if (banner) banner.style.display = 'none';
    if (textarea) textarea.placeholder = '理性探讨、友善交流，支持发表技术见解（2~500字）...';
}

function escapeHtmlSafe(str) {
    const div = document.createElement('div');
    div.textContent = str || '';
    return div.innerHTML;
}

function updateCommentCounters(delta) {
    ['headerCommentCount', 'sectionCommentCount'].forEach(id => {
        const el = document.getElementById(id);
        if (el) {
            const next = Math.max(0, (parseInt(el.textContent, 10) || 0) + delta);
            el.textContent = next;
        }
    });
}

function buildCommentNodeHtml(dto) {
    const avatarHtml = dto.authorAvatar
        ? `<img src="${escapeHtmlSafe(dto.authorAvatar)}" class="avatar-circle" alt="avatar"/>`
        : `<span class="avatar-circle">${escapeHtmlSafe(dto.authorInitial || 'U')}</span>`;
    const roleBadge = dto.authorRole === 'ADMIN'
        ? `<span class="badge badge-primary" style="margin-left:4px;">博主</span>` : '';

    if (!dto.rootParentId) {
        return `
            <div class="comment-item" id="comment-node-${dto.id}" style="animation: slideIn 0.25s ease;">
                <div class="comment-header">
                    <div class="comment-user">
                        ${avatarHtml}
                        <div>
                            <span style="font-weight:700;font-size:0.93rem;">${escapeHtmlSafe(dto.authorNickname)}</span>
                            ${roleBadge}
                            <div style="font-size:0.78rem;color:#94a3b8;">${escapeHtmlSafe(dto.createdAtText)}</div>
                        </div>
                    </div>
                </div>
                <div class="comment-content">${escapeHtmlSafe(dto.content)}</div>
                <div class="comment-actions">
                    <button type="button" class="comment-action-btn"
                            data-cid="${dto.id}" data-nick="${escapeHtmlSafe(dto.authorNickname)}"
                            onclick="setReplyTarget(this.dataset.cid, this.dataset.nick)">↩ 回复</button>
                    <button type="button" class="comment-action-btn" style="color:#ef4444;"
                            onclick="deleteCommentAjax(${dto.id})">🗑 删除</button>
                </div>
                <div class="comment-replies" id="replies-box-${dto.id}" style="display:none;"></div>
            </div>`;
    }

    const replyTag = dto.replyToNickname
        ? `<span style="color:#64748b;"> 回复 <strong style="color:#4f46e5;">@${escapeHtmlSafe(dto.replyToNickname)}</strong></span>`
        : '';
    return `
        <div id="comment-node-${dto.id}" style="border-bottom:1px dashed #e2e8f0;padding-bottom:10px;animation: slideIn 0.25s ease;">
            <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:4px;">
                <div style="font-size:0.86rem;">
                    <strong>${escapeHtmlSafe(dto.authorNickname)}</strong>
                    ${roleBadge}
                    ${replyTag}
                    <span style="color:#94a3b8;font-size:0.76rem;margin-left:8px;">${escapeHtmlSafe(dto.createdAtText)}</span>
                </div>
                <div style="display:flex;gap:10px;">
                    <button type="button" class="comment-action-btn"
                            data-cid="${dto.id}" data-nick="${escapeHtmlSafe(dto.authorNickname)}"
                            onclick="setReplyTarget(this.dataset.cid, this.dataset.nick)">回复</button>
                    <button type="button" class="comment-action-btn" style="color:#ef4444;"
                            onclick="deleteCommentAjax(${dto.id})">删除</button>
                </div>
            </div>
            <div style="font-size:0.9rem;color:#334155;white-space:pre-wrap;">${escapeHtmlSafe(dto.content)}</div>
        </div>`;
}

async function submitCommentAjax(event) {
    event.preventDefault();
    const articleIdEl = document.getElementById('commentArticleId');
    const parentIdEl = document.getElementById('commentParentId');
    const contentEl = document.getElementById('commentContent');
    const submitBtn = document.getElementById('commentSubmitBtn');

    const content = contentEl.value.trim();
    if (content.length < 2) {
        showToast('评论内容至少需要 2 个字符', 'error');
        contentEl.focus();
        return;
    }
    if (content.length > 500) {
        showToast('评论内容不能超过 500 个字符', 'error');
        return;
    }

    const payload = {
        articleId: Number(articleIdEl.value),
        parentId: parentIdEl.value ? Number(parentIdEl.value) : null,
        content: content
    };

    submitBtn.disabled = true;
    submitBtn.textContent = '发送中...';

    try {
        const res = await fetch('/api/comments', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const json = await res.json();
        if (!json.success) {
            showToast(json.message || '发表评论失败', 'error');
            return;
        }

        const dto = json.data;
        const emptyEl = document.getElementById('emptyCommentState');
        if (emptyEl) emptyEl.style.display = 'none';

        if (dto.rootParentId) {
            const replyBox = document.getElementById(`replies-box-${dto.rootParentId}`);
            if (replyBox) {
                replyBox.style.display = 'flex';
                replyBox.insertAdjacentHTML('beforeend', buildCommentNodeHtml(dto));
            }
        } else {
            const treeList = document.getElementById('commentTreeList');
            if (treeList) {
                treeList.insertAdjacentHTML('beforeend', buildCommentNodeHtml(dto));
            }
        }

        updateCommentCounters(1);
        contentEl.value = '';
        clearReplyTarget();
        showToast('评论发表成功！', 'success');

        const newNode = document.getElementById(`comment-node-${dto.id}`);
        if (newNode) newNode.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    } catch (err) {
        showToast('网络错误，请稍后重试', 'error');
    } finally {
        submitBtn.disabled = false;
        submitBtn.textContent = '发表评论';
    }
}

async function deleteCommentAjax(commentId) {
    if (!confirm('确定要删除这条评论吗？')) return;
    try {
        const res = await fetch(`/api/comments/${commentId}`, { method: 'DELETE' });
        const json = await res.json();
        if (json.success) {
            const node = document.getElementById(`comment-node-${commentId}`);
            let removedCount = 1;
            if (node) {
                const subReplies = node.querySelectorAll('[id^="comment-node-"]');
                removedCount += subReplies.length;
                const parentReplyBox = node.parentElement;
                node.remove();
                if (parentReplyBox && parentReplyBox.classList.contains('comment-replies')
                    && parentReplyBox.children.length === 0) {
                    parentReplyBox.style.display = 'none';
                }
            }
            updateCommentCounters(-removedCount);
            const treeList = document.getElementById('commentTreeList');
            const emptyEl = document.getElementById('emptyCommentState');
            if (treeList && emptyEl && treeList.children.length === 0) {
                emptyEl.style.display = 'block';
            }
            showToast('评论已删除', 'success');
        } else {
            showToast(json.message || '删除失败', 'error');
        }
    } catch (err) {
        showToast('删除请求失败', 'error');
    }
}

// ==================== 5. 注册页 Ajax 实时用户名查重与密码校验 ====================
function initRegisterValidation() {
    const usernameInput = document.getElementById('regUsername');
    const tipEl = document.getElementById('usernameCheckTip');
    const pwdInput = document.getElementById('regPassword');
    const confirmInput = document.getElementById('regConfirmPassword');
    const pwdTip = document.getElementById('pwdMatchTip');

    if (usernameInput && tipEl) {
        let timer = null;
        usernameInput.addEventListener('input', () => {
            clearTimeout(timer);
            const val = usernameInput.value.trim();
            if (!val) {
                tipEl.textContent = '';
                return;
            }
            timer = setTimeout(async () => {
                try {
                    const res = await fetch(`/api/auth/check-username?username=${encodeURIComponent(val)}`);
                    const json = await res.json();
                    if (json.success && json.data && json.data.available) {
                        tipEl.className = 'field-ok';
                        tipEl.textContent = '✓ ' + json.message;
                    } else {
                        tipEl.className = 'field-error';
                        tipEl.textContent = '✗ ' + (json.message || '用户名不可用');
                    }
                } catch (e) {
                    tipEl.textContent = '';
                }
            }, 320);
        });
    }

    if (pwdInput && confirmInput && pwdTip) {
        const checkMatch = () => {
            if (!confirmInput.value) {
                pwdTip.textContent = '';
                return;
            }
            if (pwdInput.value === confirmInput.value) {
                pwdTip.className = 'field-ok';
                pwdTip.textContent = '✓ 两次密码输入一致';
            } else {
                pwdTip.className = 'field-error';
                pwdTip.textContent = '✗ 两次输入的密码不一致';
            }
        };
        pwdInput.addEventListener('input', checkMatch);
        confirmInput.addEventListener('input', checkMatch);
    }
}

// ==================== 6. 登录页演示账号一键填充 ====================
function fillDemoAccount(username, password) {
    const u = document.getElementById('loginUsername');
    const p = document.getElementById('loginPassword');
    if (u && p) {
        u.value = username;
        p.value = password;
        showToast(`已填充演示账号：${username}`, 'success');
    }
}

// ==================== 7. Markdown 编辑器辅助与图片上传 ====================
function insertMarkdown(prefix, suffix = '', sample = '内容') {
    const textarea = document.getElementById('markdownEditor');
    if (!textarea) return;
    const start = textarea.selectionStart;
    const end = textarea.selectionEnd;
    const selected = textarea.value.substring(start, end) || sample;
    const replacement = prefix + selected + suffix;
    textarea.setRangeText(replacement, start, end, 'end');
    textarea.focus();
}

async function toggleMarkdownPreview() {
    const textarea = document.getElementById('markdownEditor');
    const previewBox = document.getElementById('markdownPreviewBox');
    const btn = document.getElementById('togglePreviewBtn');
    if (!textarea || !previewBox) return;

    if (previewBox.style.display === 'none' || !previewBox.style.display) {
        try {
            const res = await fetch('/api/markdown/preview', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ content: textarea.value })
            });
            const json = await res.json();
            previewBox.innerHTML = json.data || '<p style="color:#94a3b8;">暂无内容可预览</p>';
            previewBox.style.display = 'block';
            textarea.style.display = 'none';
            if (btn) btn.textContent = '返回编辑源码';
            initCodeCopyButtons();
        } catch (e) {
            showToast('预览渲染失败', 'error');
        }
    } else {
        previewBox.style.display = 'none';
        textarea.style.display = 'block';
        if (btn) btn.textContent = '实时预览效果';
    }
}

async function uploadImageAjax(fileInput, targetInputId, previewImgId) {
    if (!fileInput.files || fileInput.files.length === 0) return;
    const formData = new FormData();
    formData.append('file', fileInput.files[0]);
    try {
        const res = await fetch('/api/upload', {
            method: 'POST',
            body: formData
        });
        const json = await res.json();
        if (json.success) {
            const target = document.getElementById(targetInputId);
            if (target) target.value = json.data;
            if (previewImgId) {
                const img = document.getElementById(previewImgId);
                if (img) {
                    img.src = json.data;
                    img.style.display = 'block';
                }
            }
            showToast('图片上传成功！', 'success');
        } else {
            showToast(json.message || '图片上传失败', 'error');
        }
    } catch (e) {
        showToast('上传出错，请检查文件大小（最大5MB）', 'error');
    }
}

// ==================== 8. 后台管理仪表盘原生 SVG 可视化图表 ====================
async function renderAdminDashboardCharts() {
    const donutContainer = document.getElementById('categoryDonutChart');
    const barContainer = document.getElementById('topArticleBarChart');
    if (!donutContainer && !barContainer) return;

    try {
        const res = await fetch('/api/admin/stats');
        const json = await res.json();
        if (!json.success || !json.data) return;

        const palette = ['#4f46e5', '#0ea5e9', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6', '#06b6d4'];

        // 1) 渲染分类文章分布环形图
        if (donutContainer) {
            const cats = json.data.categoryStats || [];
            const total = cats.reduce((sum, item) => sum + Number(item.count || 0), 0);
            if (total === 0) {
                donutContainer.innerHTML = '<p style="color:#94a3b8;text-align:center;padding:30px 0;">暂无分类文章数据</p>';
            } else {
                const radius = 58;
                const circumference = 2 * Math.PI * radius;
                let offset = 0;
                let circlesSvg = '';
                let legendHtml = '';

                cats.forEach((item, idx) => {
                    const count = Number(item.count || 0);
                    const ratio = count / total;
                    const dash = ratio * circumference;
                    const color = palette[idx % palette.length];
                    if (count > 0) {
                        circlesSvg += `<circle cx="80" cy="80" r="${radius}" fill="transparent"
                            stroke="${color}" stroke-width="22"
                            stroke-dasharray="${dash} ${circumference - dash}"
                            stroke-dashoffset="${-offset}" transform="rotate(-90 80 80)"/>`;
                        offset += dash;
                    }
                    const pct = Math.round(ratio * 100);
                    legendHtml += `
                        <div style="display:flex;align-items:center;justify-content:space-between;font-size:0.84rem;margin-bottom:6px;">
                            <span style="display:inline-flex;align-items:center;gap:7px;color:#334155;">
                                <i style="width:10px;height:10px;border-radius:3px;background:${color};display:inline-block;"></i>
                                ${escapeHtmlSafe(item.name)}
                            </span>
                            <strong style="color:#0f172a;">${count} 篇 (${pct}%)</strong>
                        </div>`;
                });

                donutContainer.innerHTML = `
                    <div style="display:flex;flex-direction:column;align-items:center;gap:14px;">
                        <svg width="160" height="160" viewBox="0 0 160 160">
                            <circle cx="80" cy="80" r="${radius}" fill="transparent" stroke="#f1f5f9" stroke-width="22"/>
                            ${circlesSvg}
                            <text x="80" y="76" text-anchor="middle" font-size="22" font-weight="800" fill="#0f172a">${total}</text>
                            <text x="80" y="96" text-anchor="middle" font-size="11" fill="#64748b">文章总计</text>
                        </svg>
                        <div style="width:100%;">${legendHtml}</div>
                    </div>`;
            }
        }

        // 2) 渲染热门文章阅读与点赞水平条形图
        if (barContainer) {
            const tops = json.data.topArticles || [];
            if (tops.length === 0) {
                barContainer.innerHTML = '<p style="color:#94a3b8;text-align:center;padding:30px 0;">暂无热门文章排行数据</p>';
            } else {
                const maxViews = Math.max(...tops.map(t => Number(t.views || 1)), 1);
                barContainer.innerHTML = tops.map((item, idx) => {
                    const widthPct = Math.max(8, Math.round((Number(item.views) / maxViews) * 100));
                    const color = palette[idx % palette.length];
                    return `
                        <div style="margin-bottom:14px;">
                            <div style="display:flex;justify-content:space-between;font-size:0.86rem;margin-bottom:5px;gap:12px;">
                                <a href="/article/${item.id}" style="font-weight:600;color:#1e293b;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                                    #${idx + 1} ${escapeHtmlSafe(item.title)}
                                </a>
                                <span style="color:#64748b;white-space:nowrap;">👁 ${item.views} · ♥ ${item.likes}</span>
                            </div>
                            <div style="height:10px;background:#f1f5f9;border-radius:999px;overflow:hidden;">
                                <div style="height:100%;width:${widthPct}%;background:${color};border-radius:999px;transition:width 0.5s ease;"></div>
                            </div>
                        </div>`;
                }).join('');
            }
        }
    } catch (e) {
        console.error('Failed to load dashboard charts', e);
    }
}

// 页面初始化挂载
document.addEventListener('DOMContentLoaded', () => {
    initCodeCopyButtons();
    initRegisterValidation();
    renderAdminDashboardCharts();

    const flashSuccess = document.body.getAttribute('data-toast-success');
    const flashError = document.body.getAttribute('data-toast-error');
    if (flashSuccess) showToast(flashSuccess, 'success');
    if (flashError) showToast(flashError, 'error');
});
