<template>
	<view class="chat-room">
		<!-- 自定义导航栏 -->
		<view class="custom-nav-bar">
			<view class="nav-left" @click="goBack">
				<text class="back-arrow">‹</text>
			</view>
			<text class="nav-title">{{ targetUsername }}</text>
			<view class="nav-right" @click="showMenu = true">
				<text class="more-btn">•••</text>
			</view>
		</view>

		<!-- 搜索框 -->
		<view class="search-bar-box" v-if="isSearching">
			<input class="search-input" v-model="searchKeyword" placeholder="搜索聊天记录..." />
			<text class="cancel-search-btn" @click="cancelSearch">取消</text>
		</view>

		<!-- 1. 消息记录滚动区 -->
		<scroll-view 
			class="msg-scroll" 
			scroll-y 
			:scroll-into-view="scrollToViewId" 
			scroll-with-animation
			@scrolltoupper="loadMoreHistory"
			@click="closeAllDrawers"
		>
			<!-- 顶部加载状态提示 -->
			<view class="loading-more" v-if="loadingMore">
				<text class="loading-text">加载历史消息中...</text>
			</view>

			<view class="msg-list">
				<block v-for="(msg, index) in filteredMsgList" :key="index">
					<!-- 居中显示时间戳 -->
					<view class="time-tag" v-if="shouldShowTime(msg, index)">
						<text class="time-text">{{ formatMsgTime(msg.createTime) }}</text>
					</view>

					<!-- 系统提示消息 -->
					<view class="system-msg-row" v-if="msg.msgType === 'system'">
						<text class="system-msg-text">{{ msg.content }}</text>
					</view>

					<!-- 普通消息 -->
					<view 
						v-else
						:id="'msg-' + index"
						class="msg-row"
						:class="{ 'is-me': msg.fromUserId === currentUserId }"
					>
						<image 
							class="msg-avatar" 
							:src="msg.fromUserId === currentUserId ? currentUserAvatar : (msg.fromAvatar || targetUserAvatar)" 
							mode="aspectFill"
							@click="goToUserSpace(msg.fromUserId)"
						></image>
						
						<!-- 气泡内容 -->
						<view class="msg-content">
							<text class="sender-name" v-if="isGroup && msg.fromUserId !== currentUserId">
								{{ msg.fromUsername || '匿名成员' }}
							</text>

							<!-- 文字消息 -->
							<view class="bubble bubble-text" v-if="!msg.msgType || msg.msgType === 'text'">
								<text class="text-val">{{ msg.content }}</text>
							</view>

							<!-- 图片消息 -->
							<view class="bubble bubble-img" v-else-if="msg.msgType === 'image'">
								<image class="chat-img" :src="msg.content" mode="widthFix" @click="previewImage(msg.content)"></image>
							</view>

							<!-- PDF 文件消息卡片 -->
							<view class="bubble bubble-file" v-else-if="msg.msgType === 'file'">
								<view class="file-header">
									<text class="file-icon">📄</text>
									<view class="file-info">
										<text class="file-name">{{ msg.fileName || 'PDF文档.pdf' }}</text>
									</view>
								</view>
								<view class="file-actions">
									<button class="file-btn preview-btn" @click.stop="previewFile(msg.content)">预览文件</button>
									<button class="file-btn download-btn" @click.stop="downloadFile(msg.content, msg.fileName)">下载文件</button>
								</view>
							</view>
						</view>
					</view>
				</block>
			</view>
		</scroll-view>

		<!-- 2. 底部固定输入与发送区 -->
		<view class="input-bar-container">
			<view class="input-bar">
				<input 
					class="input-field" 
					type="text" 
					v-model="inputText" 
					placeholder="发消息..." 
					confirm-type="send" 
					@confirm="sendTextMessage"
					@focus="onInputFocus" 
				/>
				
				<view class="action-btn-group">
					<!-- Emoji 按钮 -->
					<view class="icon-btn" @click="toggleEmojiPanel">
						<text class="icon-text">😊</text>
					</view>
					<!-- 加号按钮 -->
					<view class="icon-btn" @click="toggleMoreActions">
						<text class="icon-text plus-icon">+</text>
					</view>
				</view>

				<button class="send-btn" @click="sendTextMessage">发送</button>
			</view>

			<!-- 扩展：Emoji 表情选择面板 -->
			<view class="emoji-panel" v-if="showEmojiPanel">
				<scroll-view scroll-y class="emoji-scroll">
					<view class="emoji-grid">
						<text 
							class="emoji-item" 
							v-for="(emoji, index) in emojiList" 
							:key="index"
							@click="addEmoji(emoji)"
						>{{ emoji }}</text>
					</view>
				</scroll-view>
			</view>

			<!-- 扩展：加号点击后的添加面板（图片 & PDF文件） -->
			<view class="more-action-panel" v-if="showMoreActions">
				<view class="action-item" @click="chooseImage">
					<view class="action-icon-box">
						<text class="action-icon">🖼️</text>
					</view>
					<text class="action-label">照片/图片</text>
				</view>
				<view class="action-item" @click="chooseFile">
					<view class="action-icon-box">
						<text class="action-icon">📄</text>
					</view>
					<text class="action-label">PDF文件</text>
				</view>
			</view>
		</view>

		<!-- 右上角菜单 Modal -->
		<view class="menu-mask" v-if="showMenu" @click="showMenu = false">
			<view class="menu-popup" @click.stop>
				<view class="menu-header">
					<text class="menu-title">聊天设置</text>
					<text class="close-x" @click="showMenu = false">✕</text>
				</view>

				<!-- 新成员按钮 -->
				<scroll-view scroll-x class="member-scroll-box" v-if="isGroup">
					<view class="member-list">
						<view class="member-item add-btn-item" @click="openInviteModal">
							<view class="add-avatar-box">
								<text class="plus-symbol">+</text>
							</view>
							<text class="member-name">邀请</text>
						</view>

						<!-- 现有群成员 -->
						<view class="member-item" v-for="member in groupMemberList" :key="member.id" @click="goToUserSpace(member.id)">
							<image class="member-avatar" :src="member.avatar || '/static/default-avatar.png'" mode="aspectFill"></image>
							<text class="member-name">{{ member.username }}</text>
						</view>
					</view>
				</scroll-view>

				<!-- 置顶聊天 -->
				<view class="menu-item" @click="togglePinChat">
					<view class="item-left">
						<text class="item-icon">📌</text>
						<text class="item-label">{{ isPinned ? '取消置顶' : '置顶聊天' }}</text>
					</view>
				</view>

				<!-- 消息免打扰 -->
				<view class="menu-item">
					<view class="item-left">
						<text class="item-icon">🔕</text>
						<text class="item-label">消息免打扰</text>
					</view>
					<switch :checked="isMuted" @change="toggleMuteChat" color="#2b70f8" style="transform: scale(0.8);" />
				</view>

				<!-- 查找聊天记录 -->
				<view class="menu-item" @click="startSearchHistory">
					<view class="item-left">
						<text class="item-icon">🔍</text>
						<text class="item-label">查找聊天记录</text>
					</view>
				</view>

				<!-- 清空聊天记录 -->
				<view class="menu-item danger" @click="confirmClearHistory">
					<view class="item-left">
						<text class="item-icon">🗑️</text>
						<text class="item-label">清空聊天记录</text>
					</view>
				</view>
			</view>
		</view>

		<!-- 邀请好友入群弹窗 -->
		<view class="invite-mask" v-if="showInviteModal" @click="showInviteModal = false">
			<view class="invite-popup" @click.stop>
				<view class="invite-header">
					<text class="invite-title">邀请好友加入群聊</text>
					<text class="close-x" @click="showInviteModal = false">✕</text>
				</view>
				
				<scroll-view scroll-y class="friend-select-list">
					<view 
						class="friend-select-item" 
						v-for="friend in friendList" 
						:key="friend.id"
						@click="toggleFriendSelect(friend.id)"
					>
						<checkbox :checked="selectedFriendIds.includes(friend.id)" color="#2b70f8" style="pointer-events: none;" />
						<image class="friend-avatar" :src="friend.avatar || '/static/default-avatar.png'" mode="aspectFill"></image>
						<text class="friend-name">{{ friend.username }}</text>
					</view>
					<view class="empty-tip" v-if="friendList.length === 0">
						<text>暂无可用好友（可能均已在群内）</text>
					</view>
				</scroll-view>

				<view class="invite-footer">
					<button class="cancel-btn" @click="showInviteModal = false">取消</button>
					<button class="confirm-btn" @click="submitInvitation" :disabled="selectedFriendIds.length === 0">
						发送邀请 ({{ selectedFriendIds.length }})
					</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			isGroup: false,
			groupId: null,
			targetUserId: null,
			targetUsername: '',
			targetUserAvatar: '/static/default-avatar.png',
			currentUserId: null,
			currentUserAvatar: '/static/default-avatar.png',
			inputText: '',
			msgList: [],
			socketTask: null,
			scrollToViewId: '',
			showMenu: false,
			isPinned: false,
			isMuted: false,
			isSearching: false,
			searchKeyword: '',
			groupMemberList: [],
			// 心跳与重连机制变量
			pingInterval: null,
			reconnectTimer: null,
			isClosedNormal: false,
			// 分页加载机制变量
			pageNum: 1,
			pageSize: 20,
			hasMoreHistory: true,
			loadingMore: false,
			// 拉人入群所需变量
			showInviteModal: false,
			friendList: [],
			selectedFriendIds: [],
			// 💡 新增：控制 Emoji 和扩展加号面板
			showMoreActions: false,
			showEmojiPanel: false,
			emojiList: [
				'😀', '😁', '😂', '😃', '😄', '😅', '😆', '😉', '😊', '😋', 
				'😎', '😍', '😘', '🥰', '😗', '😙', '😚', '🙂', '🤗', '🤩', 
				'🤔', '🤨', '😐', '😑', '😶', '🙄', '😏', '😣', '😥', '😮', 
				'🤐', '😯', '😪', '😫', '😴', '😌', '😛', '😜', '😝', '🤤', 
				'😒', '😓', '😔', '😕', '🙃', '🤑', '😲', '☹️', '🙁', '😖', 
				'😞', '😟', '😤', '😢', '😭', '😦', '😧', '😨', '😩', '🤯', 
				'😬', '😰', '😱', '🥵', '🥶', '😳', '🤪', '😵', '😡', '😠', 
				'👍', '👎', '👏', '🙌', '🙏', '💪', '❤️', '✨', '🎉', '🔥'
			]
		};
	},
	computed: {
		filteredMsgList() {
			if (!this.searchKeyword.trim()) {
				return this.msgList;
			}
			const kw = this.searchKeyword.trim().toLowerCase();
			return this.msgList.filter(msg => {
				if (msg.msgType === 'system') return false; 
				if (msg.msgType === 'text' || !msg.msgType) {
					return msg.content && msg.content.toLowerCase().includes(kw);
				}
				if (msg.msgType === 'file') {
					return msg.fileName && msg.fileName.toLowerCase().includes(kw);
				}
				return false;
			});
		}
	},
	onLoad(options) {
		const info = uni.getStorageSync('userInfo') || uni.getStorageSync('user') || {};
		const user = info.user || info;
		
		if (!user || !user.id) {
			uni.showToast({ title: '登录状态已失效，请重新登录', icon: 'none' });
			return;
		}
		this.currentUserId = Number(user.id);
		this.currentUserAvatar = user.avatar || '/static/default-avatar.png';

		if (options.groupId && options.groupId !== 'undefined' && options.groupId !== 'null') {
			this.isGroup = true;
			this.groupId = Number(options.groupId);
			this.targetUsername = decodeURIComponent(options.groupName || '群聊');
			this.fetchGroupMembers();
		} else if (options.targetUserId && options.targetUserId !== 'undefined' && options.targetUserId !== 'null') {
			this.isGroup = false;
			this.targetUserId = Number(options.targetUserId);
			this.targetUsername = decodeURIComponent(options.targetUsername || '聊天对象');
			this.targetUserAvatar = decodeURIComponent(options.targetAvatar || '/static/default-avatar.png');
		} else {
			uni.showToast({ title: '聊天参数异常', icon: 'none' });
			return;
		}

		uni.setNavigationBarTitle({ title: this.targetUsername });

		this.fetchPinStatus();
		this.fetchMuteStatus();
		this.loadHistory();
		this.connectWebSocket();
	},
	onUnload() {
		this.isClosedNormal = true;
		this.stopHeartbeat();
		if (this.reconnectTimer) clearTimeout(this.reconnectTimer);
		if (this.socketTask) {
			this.socketTask.close();
		}
	},
	methods: {
		goBack() { uni.navigateBack(); },
		
		// 💡 新增面板控制逻辑
		toggleMoreActions() {
			this.showMoreActions = !this.showMoreActions;
			this.showEmojiPanel = false;
			if (this.showMoreActions) {
				this.scrollToBottom();
			}
		},
		toggleEmojiPanel() {
			this.showEmojiPanel = !this.showEmojiPanel;
			this.showMoreActions = false;
			if (this.showEmojiPanel) {
				this.scrollToBottom();
			}
		},
		addEmoji(emoji) {
			this.inputText += emoji;
		},
		onInputFocus() {
			this.closeAllDrawers();
		},
		closeAllDrawers() {
			this.showMoreActions = false;
			this.showEmojiPanel = false;
		},

		getCacheKey() {
			if (this.isGroup) {
				return `local_chat_group_${this.currentUserId}_${this.groupId}`;
			}
			return `local_chat_user_${this.currentUserId}_${this.targetUserId}`;
		},

		saveLocalRecord(msg) {
			const key = this.getCacheKey();
			let list = uni.getStorageSync(key) || [];
			const exists = list.some(item => item.content === msg.content && item.createTime === msg.createTime && item.fromUserId === msg.fromUserId);
			if (!exists) {
				list.push(msg);
				uni.setStorageSync(key, list);
			}
		},

		loadLocalRecords() {
			const key = this.getCacheKey();
			return uni.getStorageSync(key) || [];
		},

		handleBlockedError() {
			const errorMsgText = '消息发送失败：对方已将你拉黑或者你已将对方拉黑';
			uni.showToast({ title: errorMsgText, icon: 'none', duration: 2500 });

			const sysMsg = {
				msgType: 'system',
				content: errorMsgText,
				createTime: new Date().toISOString()
			};

			this.msgList.push(sysMsg);
			this.saveLocalRecord(sysMsg);
			this.scrollToBottom();
		},

		async fetchPinStatus() {
			try {
				let url = this.isGroup ? `/chat/pin-status?groupId=${this.groupId}` : `/chat/pin-status?targetUserId=${this.targetUserId}`;
				const res = await this.$request({ url, method: 'GET' });
				if (res.code === 200) { this.isPinned = !!res.data; }
			} catch (e) { console.error('获取置顶状态失败', e); }
		},

		async togglePinChat() {
			this.showMenu = false;
			const nextStatus = this.isPinned ? 0 : 1;
			let url = `/chat/pin?isPinned=${nextStatus}&`;
			url += this.isGroup ? `groupId=${this.groupId}` : `targetUserId=${this.targetUserId}`;
			try {
				const res = await this.$request({ url, method: 'POST' });
				if (res.code === 200) {
					this.isPinned = !this.isPinned;
					uni.showToast({ title: this.isPinned ? '已置顶' : '已取消置顶', icon: 'none' });
				} else { uni.showToast({ title: res.msg || '操作失败', icon: 'none' }); }
			} catch (e) { uni.showToast({ title: '网络异常', icon: 'none' }); }
		},

		async fetchMuteStatus() {
			try {
				let url = this.isGroup ? `/chat/mute-status?groupId=${this.groupId}` : `/chat/mute-status?targetUserId=${this.targetUserId}`;
				const res = await this.$request({ url, method: 'GET' });
				if (res.code === 200) { this.isMuted = !!res.data; }
			} catch (e) { console.error('获取免打扰状态失败', e); }
		},

		async toggleMuteChat(e) {
			const nextStatus = e && e.detail ? (e.detail.value ? 1 : 0) : (this.isMuted ? 0 : 1);
			let url = `/chat/mute?isMuted=${nextStatus}&`;
			url += this.isGroup ? `groupId=${this.groupId}` : `targetUserId=${this.targetUserId}`;
			try {
				const res = await this.$request({ url, method: 'POST' });
				if (res.code === 200) {
					this.isMuted = !!nextStatus;
					uni.showToast({ title: this.isMuted ? '已开启免打扰' : '已关闭免打扰', icon: 'none' });
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (err) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},

		startSearchHistory() { this.showMenu = false; this.isSearching = true; },
		cancelSearch() { this.isSearching = false; this.searchKeyword = ''; },

		confirmClearHistory() {
			this.showMenu = false;
			uni.showModal({
				title: '提示', content: '确定要清空当前的聊天记录吗？', confirmColor: '#ff4d4f',
				success: async (res) => {
					if (res.confirm) {
						try {
							uni.showLoading({ title: '清理中...' });
							let url = this.isGroup ? `/chat/clear?groupId=${this.groupId}` : `/chat/clear?targetUserId=${this.targetUserId}`;
							const result = await this.$request({ url: url, method: 'POST' });
							uni.hideLoading();
							if (result.code === 200) {
								this.msgList = [];
								uni.removeStorageSync(this.getCacheKey());
								uni.showToast({ title: '聊天记录已清空', icon: 'success' });
							} else { uni.showToast({ title: result.msg || '清空失败', icon: 'none' }); }
						} catch (e) { uni.hideLoading(); uni.showToast({ title: '网络异常', icon: 'none' }); }
					}
				}
			});
		},

		shouldShowTime(msg, index) {
			if (index === 0) return true;
			const prevMsg = this.filteredMsgList[index - 1];
			if (!msg.createTime || !prevMsg || !prevMsg.createTime) return false;
			const parseTime = (str) => typeof str === 'string' ? new Date(str.replace(/-/g, '/').replace('T', ' ')).getTime() : new Date(str).getTime();
			const t1 = parseTime(msg.createTime);
			const t2 = parseTime(prevMsg.createTime);
			if (isNaN(t1) || isNaN(t2)) return false;
			return (t1 - t2) > 3 * 60 * 1000;
		},

		formatMsgTime(timeStr) {
			if (!timeStr) return '';
			let date = typeof timeStr === 'string' ? new Date(timeStr.replace(/-/g, '/').replace('T', ' ')) : new Date(timeStr);
			if (isNaN(date.getTime())) { return String(timeStr).replace('T', ' ').substring(11, 16); }
			const hours = String(date.getHours()).padStart(2, '0');
			const minutes = String(date.getMinutes()).padStart(2, '0');
			return `${hours}:${minutes}`;
		},

		async loadHistory() {
			try {
				let url = this.isGroup 
					? `/chat/history?groupId=${this.groupId}&page=${this.pageNum}&size=${this.pageSize}` 
					: `/chat/history?targetUserId=${this.targetUserId}&page=${this.pageNum}&size=${this.pageSize}`;
				
				const res = await this.$request({ url, method: 'GET' });
				let serverMsgs = [];
				if (res.code === 200) {
					serverMsgs = res.data || [];
					if (serverMsgs.length < this.pageSize) {
						this.hasMoreHistory = false;
					}
				}
				
				const localRecords = this.loadLocalRecords();
				const map = new Map();
				[...serverMsgs, ...localRecords].forEach(msg => {
					const uniqueKey = `${msg.createTime}_${msg.content}_${msg.fromUserId || ''}`;
					map.set(uniqueKey, msg);
				});
				this.msgList = Array.from(map.values());
				this.scrollToBottom();
			} catch (e) { 
				console.error('获取历史记录失败', e); 
				this.msgList = this.loadLocalRecords();
				this.scrollToBottom();
			}
		},

		async loadMoreHistory() {
			if (!this.hasMoreHistory || this.loadingMore) return;
			this.loadingMore = true;
			this.pageNum++;
			try {
				let url = this.isGroup 
					? `/chat/history?groupId=${this.groupId}&page=${this.pageNum}&size=${this.pageSize}` 
					: `/chat/history?targetUserId=${this.targetUserId}&page=${this.pageNum}&size=${this.pageSize}`;
				
				const res = await this.$request({ url, method: 'GET' });
				if (res.code === 200 && res.data && res.data.length > 0) {
					const olderMsgs = res.data;
					if (olderMsgs.length < this.pageSize) {
						this.hasMoreHistory = false;
					}
					this.msgList = [...olderMsgs, ...this.msgList];
				} else {
					this.hasMoreHistory = false;
				}
			} catch (e) {
				console.error('加载历史数据异常', e);
			} finally {
				this.loadingMore = false;
			}
		},

		/* --- WebSocket 连接与心跳检测重连逻辑 --- */
		connectWebSocket() {
			if (!this.currentUserId) return;

			const wsUrl = `ws://localhost:8080/websocket/chat/${this.currentUserId}`;
			this.socketTask = uni.connectSocket({ url: wsUrl, complete: () => {} });

			this.socketTask.onOpen(() => {
				console.log('WebSocket 连接成功');
				this.startHeartbeat();
			});

			this.socketTask.onMessage((res) => {
				try {
					if (res.data === 'pong') return;

					const msgObj = JSON.parse(res.data);

					if (msgObj.code === 403 || msgObj.status === 'BLOCKED') {
						this.handleBlockedError();
						return;
					}
					
					if (msgObj.msgType === 'system') {
						this.msgList.push(msgObj);
						this.saveLocalRecord(msgObj);
						this.scrollToBottom();
						return;
					}

					if (this.isGroup) {
						if (msgObj.type === 2 && msgObj.groupId === this.groupId) {
							this.msgList.push(msgObj);
							this.saveLocalRecord(msgObj);
							this.scrollToBottom();
						}
					} else {
						if (msgObj.fromUserId === this.targetUserId || msgObj.fromUserId === this.currentUserId) {
							this.msgList.push(msgObj);
							this.saveLocalRecord(msgObj);
							this.scrollToBottom();
						}
					}
				} catch (e) {
					console.error('解析 WebSocket 数据格式异常', e);
				}
			});

			this.socketTask.onClose(() => {
				this.stopHeartbeat();
				if (!this.isClosedNormal) {
					console.log('WebSocket 异常断开，准备重连...');
					this.reconnectWebSocket();
				}
			});

			this.socketTask.onError((err) => {
				console.error('WebSocket 发生错误:', err);
				this.stopHeartbeat();
				if (!this.isClosedNormal) {
					this.reconnectWebSocket();
				}
			});
		},

		startHeartbeat() {
			this.stopHeartbeat();
			this.pingInterval = setInterval(() => {
				if (this.socketTask) {
					this.socketTask.send({
						data: JSON.stringify({ type: 'ping' }),
						fail: () => this.reconnectWebSocket()
					});
				}
			}, 30000);
		},

		stopHeartbeat() {
			if (this.pingInterval) {
				clearInterval(this.pingInterval);
				this.pingInterval = null;
			}
		},

		reconnectWebSocket() {
			if (this.reconnectTimer) clearTimeout(this.reconnectTimer);
			this.reconnectTimer = setTimeout(() => {
				console.log('正在尝试重连 WebSocket...');
				this.connectWebSocket();
			}, 3000);
		},

		sendTextMessage() {
			if (!this.inputText.trim()) return;
			this.sendPayload(this.inputText.trim(), 'text', '');
			this.inputText = '';
			this.closeAllDrawers();
		},

		chooseImage() {
			this.closeAllDrawers();
			uni.chooseImage({
				count: 1,
				sizeType: ['compressed'],
				success: (res) => {
					const tempPath = res.tempFilePaths[0];
					uni.showLoading({ title: '上传图片中...' });
					uni.uploadFile({
						url: 'http://localhost:8080/upload/image',
						filePath: tempPath,
						name: 'file',
						header: { 'token': uni.getStorageSync('token') || '' },
						success: (uploadRes) => {
							uni.hideLoading();
							try {
								const data = JSON.parse(uploadRes.data);
								if (data.code === 200) {
									this.sendPayload(data.data, 'image', '');
								} else if (data.code === 403) {
									this.handleBlockedError();
								} else {
									uni.showToast({ title: data.msg || '图片上传失败', icon: 'none' });
								}
							} catch (e) {
								uni.showToast({ title: '响应数据解析异常', icon: 'none' });
							}
						},
						fail: () => {
							uni.hideLoading();
							uni.showToast({ title: '网络上传异常', icon: 'none' });
						}
					});
				}
			});
		},

		chooseFile() {
			this.closeAllDrawers();
			// #ifdef H5
			const input = document.createElement('input');
			input.type = 'file';
			input.accept = '.pdf,application/pdf';
			input.onchange = (e) => {
				const file = e.target.files[0];
				if (!file) return;
				if (!file.name.toLowerCase().endsWith('.pdf')) { uni.showToast({ title: '仅支持上传 PDF 格式文件', icon: 'none' }); return; }

				uni.showLoading({ title: '上传 PDF 中...' });
				uni.uploadFile({
					url: 'http://localhost:8080/upload/file', filePath: URL.createObjectURL(file), file: file, name: 'file',
					formData: { fileName: file.name }, header: { 'token': uni.getStorageSync('token') || '' },
					success: (uploadRes) => {
						uni.hideLoading();
						try {
							const res = JSON.parse(uploadRes.data);
							if (res.code === 200) {
								const fileUrl = typeof res.data === 'object' ? res.data.url : res.data;
								this.sendPayload(fileUrl, 'file', file.name);
							} else if (res.code === 403) {
								this.handleBlockedError();
							} else { uni.showToast({ title: res.msg || 'PDF 上传失败', icon: 'none' }); }
						} catch (err) { uni.showToast({ title: '响应数据解析异常', icon: 'none' }); }
					},
					fail: () => { uni.hideLoading(); uni.showToast({ title: '网络上传异常', icon: 'none' }); }
				});
			};
			input.click();
			// #endif

			// #ifndef H5
			const chooseFn = uni.chooseMessageFile || uni.chooseFile;
			if (typeof chooseFn === 'function') {
				chooseFn({
					count: 1, type: 'file', extension: ['pdf'],
					success: (res) => {
						const tempFile = (res.tempFiles && res.tempFiles[0]) || (res.files && res.files[0]);
						if (!tempFile) return;
						const fileName = tempFile.name || '';
						if (fileName && !fileName.toLowerCase().endsWith('.pdf')) { uni.showToast({ title: '仅支持上传 PDF 格式文件', icon: 'none' }); return; }

						uni.showLoading({ title: '上传 PDF 中...' });
						uni.uploadFile({
							url: 'http://localhost:8080/upload/file', filePath: tempFile.path, name: 'file',
							formData: { fileName: fileName || '文档.pdf' }, header: { 'token': uni.getStorageSync('token') || '' },
							success: (uploadRes) => {
								uni.hideLoading();
								try {
									const result = JSON.parse(uploadRes.data);
									if (result.code === 200) {
										const fileUrl = typeof result.data === 'object' ? result.data.url : result.data;
										this.sendPayload(fileUrl, 'file', fileName || '文档.pdf');
									} else if (result.code === 403) {
										this.handleBlockedError();
									} else { uni.showToast({ title: result.msg || '上传失败', icon: 'none' }); }
								} catch (err) { uni.showToast({ title: '响应数据解析异常', icon: 'none' }); }
							},
							fail: () => { uni.hideLoading(); uni.showToast({ title: '网络下载异常', icon: 'none' }); }
						});
					}
				});
			}
			// #endif
		},

		sendPayload(content, msgType, fileName) {
			const now = new Date();
			const year = now.getFullYear(); const month = String(now.getMonth() + 1).padStart(2, '0'); const day = String(now.getDate()).padStart(2, '0');
			const hours = String(now.getHours()).padStart(2, '0'); const minutes = String(now.getMinutes()).padStart(2, '0'); const seconds = String(now.getSeconds()).padStart(2, '0');
			const localTimeString = `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`;

			const payload = {
				fromUserId: this.currentUserId, toUserId: this.isGroup ? null : this.targetUserId,
				groupId: this.isGroup ? this.groupId : null, type: this.isGroup ? 2 : 1,
				msgType: msgType, content: content, fileName: fileName, createTime: localTimeString
			};

			if (this.socketTask) {
				this.socketTask.send({ data: JSON.stringify(payload) });
			}

			this.msgList.push(payload);
			this.saveLocalRecord(payload);
			this.scrollToBottom();
		},

		previewImage(currentUrl) {
			const allImages = this.msgList.filter(msg => msg.msgType === 'image').map(msg => msg.content);
			uni.previewImage({ current: currentUrl, urls: allImages.length > 0 ? allImages : [currentUrl] });
		},

		previewFile(url) {
			if (!url) { uni.showToast({ title: '文件地址无效', icon: 'none' }); return; }
			// #ifdef H5
			window.open(url, '_blank');
			// #endif
			// #ifndef H5
			uni.showLoading({ title: '加载 PDF 中...' });
			uni.downloadFile({
				url: url,
				success: (res) => {
					uni.hideLoading();
					if (res.statusCode === 200) {
						uni.openDocument({ filePath: res.tempFilePath, fileType: 'pdf', success: () => console.log('打开成功'), fail: () => uni.showToast({ title: '打开文件失败', icon: 'none' }) });
					} else { uni.showToast({ title: '获取文件失败', icon: 'none' }); }
				},
				fail: () => { uni.hideLoading(); uni.showToast({ title: '网络加载异常', icon: 'none' }); }
			});
			// #endif
		},

		async downloadFile(url, fileName) {
			if (!url) { uni.showToast({ title: '文件地址无效', icon: 'none' }); return; }
			let name = fileName || 'PDF文档.pdf';
			if (!name.toLowerCase().endsWith('.pdf')) { name += '.pdf'; }
			// #ifdef H5
			uni.showLoading({ title: '准备下载中...' });
			try {
				const response = await fetch(url);
				if (!response.ok) throw new Error(`HTTP 错误！状态码: ${response.status}`);
				const blob = await response.blob();
				uni.hideLoading();
				if ('showSaveFilePicker' in window) {
					try {
						const handle = await window.showSaveFilePicker({ suggestedName: name, types: [{ description: 'PDF Document', accept: { 'application/pdf': ['.pdf'] } }] });
						const writable = await handle.createWritable();
						await writable.write(blob);
						await writable.close();
						uni.showToast({ title: '保存成功', icon: 'success' });
						return;
					} catch (err) {
						if (err.name === 'AbortError') return;
					}
				}
				const blobUrl = window.URL.createObjectURL(blob);
				const a = document.createElement('a'); a.style.display = 'none'; a.href = blobUrl; a.download = name;
				document.body.appendChild(a); a.click();
				setTimeout(() => { window.URL.revokeObjectURL(blobUrl); document.body.removeChild(a); }, 1000);
				uni.showToast({ title: '正在下载', icon: 'success' });
			} catch (err) { uni.hideLoading(); uni.showToast({ title: '下载失败，请检查跨域配置或网络', icon: 'none' }); }
			// #endif

			// #ifndef H5
			uni.showLoading({ title: '正在下载 PDF...' });
			uni.downloadFile({
				url: url,
				success: (res) => {
					uni.hideLoading();
					if (res.statusCode === 200) { uni.saveFile({ tempFilePath: res.tempFilePath, success: () => uni.showToast({ title: '已保存到本地', icon: 'success' }), fail: () => uni.showToast({ title: '保存本地失败', icon: 'none' }) });
					} else { uni.showToast({ title: '文件下载失败', icon: 'none' }); }
				},
				fail: () => { uni.hideLoading(); uni.showToast({ title: '网络下载异常', icon: 'none' }); }
			});
			// #endif
		},

		scrollToBottom() {
			this.scrollToViewId = '';
			this.$nextTick(() => { if (this.filteredMsgList.length > 0) { this.scrollToViewId = 'msg-' + (this.filteredMsgList.length - 1); } });
		},

		async fetchGroupMembers() {
			try {
				const res = await this.$request({ url: `/chat/group/members?groupId=${this.groupId}`, method: 'GET' });
				if (res.code === 200) { this.groupMemberList = res.data || []; }
			} catch (e) { console.error('获取群成员失败', e); }
		},

		goToUserSpace(userId) { if (!userId) return; this.showMenu = false; uni.navigateTo({ url: `/pages/user/space?userId=${userId}` }); },

		async openInviteModal() {
			this.showMenu = false;
			this.selectedFriendIds = [];
			try {
				uni.showLoading({ title: '加载好友列表中...' });
				const res = await this.$request({ url: '/friend/list', method: 'GET' });
				uni.hideLoading();
				if (res.code === 200) {
					const allFriends = res.data || [];
					const currentMemberIds = this.groupMemberList.map(m => Number(m.id));
					this.friendList = allFriends.filter(f => !currentMemberIds.includes(Number(f.id)));
					this.showInviteModal = true;
				} else {
					uni.showToast({ title: res.msg || '获取好友列表失败', icon: 'none' });
				}
			} catch (e) {
				uni.hideLoading();
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},

		toggleFriendSelect(friendId) {
			const idx = this.selectedFriendIds.indexOf(friendId);
			if (idx > -1) {
				this.selectedFriendIds.splice(idx, 1);
			} else {
				this.selectedFriendIds.push(friendId);
			}
		},

		async submitInvitation() {
			if (this.selectedFriendIds.length === 0) return;
			try {
				uni.showLoading({ title: '发送邀请中...' });
				const res = await this.$request({
					url: '/chat/group/invite',
					method: 'POST',
					data: {
						groupId: this.groupId,
						invitedUserIds: this.selectedFriendIds
					}
				});
				uni.hideLoading();
				if (res.code === 200) {
					uni.showToast({ title: '邀请已发送', icon: 'success' });
					this.showInviteModal = false;
					this.selectedFriendIds = [];
				} else {
					uni.showToast({ title: res.msg || '发送邀请失败', icon: 'none' });
				}
			} catch (e) {
				uni.hideLoading();
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		}
	}
};
</script>

<style lang="scss">
page { background-color: #f3f3f3; height: 100%; overflow: hidden; }
.chat-room { display: flex; flex-direction: column; height: 100vh; box-sizing: border-box; overflow: hidden; background-color: #ededed; }
.custom-nav-bar { height: 88rpx; background: #2b70f8; display: flex; align-items: center; justify-content: space-between; padding: 0 30rpx; flex-shrink: 0; }
.custom-nav-bar .nav-left .back-arrow { font-size: 56rpx; color: #ffffff; line-height: 1; }
.custom-nav-bar .nav-title { font-size: 32rpx; font-weight: bold; color: #ffffff; }
.custom-nav-bar .nav-right .more-btn { font-size: 32rpx; color: #ffffff; letter-spacing: 2rpx; font-weight: bold; padding: 10rpx; }
.search-bar-box { display: flex; align-items: center; padding: 16rpx 24rpx; background: #ffffff; border-bottom: 1rpx solid #e0e0e0; flex-shrink: 0; }
.search-bar-box .search-input { flex: 1; height: 64rpx; background: #f0f0f0; border-radius: 32rpx; padding: 0 24rpx; font-size: 26rpx; }
.search-bar-box .cancel-search-btn { font-size: 28rpx; color: #2b70f8; margin-left: 20rpx; }
.msg-scroll { flex: 1; height: 0; width: 100%; box-sizing: border-box; }

.loading-more {
	text-align: center;
	padding: 16rpx 0;
	.loading-text { font-size: 22rpx; color: #999; }
}

.msg-list { padding: 20rpx 24rpx; padding-bottom: 30rpx; }
.time-tag { text-align: center; margin: 20rpx 0; }
.time-tag .time-text { font-size: 22rpx; color: #b2b2b2; background: rgba(0, 0, 0, 0.05); padding: 4rpx 16rpx; border-radius: 16rpx; }

/* 系统提示消息样式 */
.system-msg-row {
	display: flex;
	justify-content: center;
	margin: 30rpx 0;
	
	.system-msg-text {
		font-size: 24rpx;
		color: #ffffff;
		background-color: #cacaca;
		padding: 8rpx 24rpx;
		border-radius: 12rpx;
		text-align: center;
		max-width: 80%;
	}
}

.msg-row {
	display: flex; margin-bottom: 28rpx;
	.msg-avatar { width: 80rpx; height: 80rpx; border-radius: 10rpx; background-color: #ddd; flex-shrink: 0; }
	.msg-content {
		max-width: 72%; margin-left: 20rpx; display: flex; flex-direction: column;
		.sender-name { font-size: 22rpx; color: #888888; margin-bottom: 6rpx; margin-left: 4rpx; }
		.bubble {
			border-radius: 12rpx; padding: 20rpx 24rpx; font-size: 28rpx; line-height: 1.4; word-break: break-all;
			&.bubble-text { background-color: #ffffff; color: #000000; }
			&.bubble-img { padding: 0; background: transparent; overflow: hidden; .chat-img { width: 320rpx; border-radius: 12rpx; } }
			&.bubble-file {
				background-color: #ffffff; display: flex; flex-direction: column; padding: 20rpx 24rpx; width: 440rpx; box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.04);
				.file-header { display: flex; align-items: center; margin-bottom: 18rpx; .file-icon { font-size: 52rpx; margin-right: 16rpx; flex-shrink: 0; } .file-info { display: flex; flex-direction: column; overflow: hidden; .file-name { font-weight: bold; font-size: 26rpx; color: #333333; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; } } }
				.file-actions {
					display: flex; justify-content: space-between; gap: 16rpx; border-top: 1rpx solid #eeeeee; padding-top: 16rpx;
					.file-btn { flex: 1; height: 52rpx; line-height: 52rpx; font-size: 24rpx; border-radius: 8rpx; padding: 0; margin: 0; border: none; text-align: center; &::after { border: none; } &.preview-btn { background-color: #eaf2ff; color: #2b70f8; } &.download-btn { background-color: #2b70f8; color: #ffffff; } &:active { opacity: 0.8; } }
				}
			}
		}
	}
	&.is-me {
		flex-direction: row-reverse;
		.msg-content {
			margin-left: 0; margin-right: 20rpx; align-items: flex-end;
			.sender-name { margin-right: 4rpx; margin-left: 0; }
			.bubble { &.bubble-text { background-color: #2b70f8; color: #ffffff; } &.bubble-file { background-color: #ffffff; } }
		}
	}
}

/* 2. 底部固定输入与发送区优化（类似图2样式） */
.input-bar-container {
	flex-shrink: 0;
	background: #f7f7f8;
	border-top: 1rpx solid #e5e5e5;
	padding-bottom: env(safe-area-inset-bottom);
}

.input-bar {
	display: flex; 
	align-items: center; 
	padding: 16rpx 20rpx;
	
	.input-field { 
		flex: 1; 
		height: 76rpx; 
		background: #ffffff; 
		border-radius: 38rpx; 
		padding: 0 30rpx; 
		font-size: 28rpx; 
		border: 1rpx solid #e0e0e0;
	}
	
	.action-btn-group { 
		display: flex; 
		align-items: center; 
		margin-left: 10rpx;
		
		.icon-btn { 
			width: 68rpx;
			height: 68rpx;
			display: flex;
			align-items: center;
			justify-content: center;
			margin-left: 6rpx;
			cursor: pointer;

			.icon-text {
				font-size: 46rpx;
				color: #333;
				
				&.plus-icon {
					font-size: 54rpx;
					font-weight: 300;
					line-height: 1;
				}
			}

			&:active {
				opacity: 0.6;
			}
		} 
	}
	
	/* 发送按钮：设置为蓝色 */
	.send-btn { 
		margin-left: 12rpx; 
		height: 68rpx; 
		line-height: 68rpx; 
		background: #2b70f8; 
		color: #ffffff; 
		font-size: 26rpx; 
		font-weight: bold; 
		border-radius: 34rpx; 
		padding: 0 32rpx; 
		border: none; 
		flex-shrink: 0;

		&::after { border: none; } 
		&:active { opacity: 0.85; } 
	}
}

/* 扩展：Emoji 面板 */
.emoji-panel {
	height: 360rpx;
	background: #f7f7f8;
	border-top: 1rpx solid #eee;
	padding: 20rpx;

	.emoji-scroll {
		height: 100%;
	}

	.emoji-grid {
		display: flex;
		flex-wrap: wrap;
		
		.emoji-item {
			width: 12.5%;
			height: 80rpx;
			font-size: 46rpx;
			display: flex;
			align-items: center;
			justify-content: center;
			
			&:active {
				background-color: #e0e0e0;
				border-radius: 12rpx;
			}
		}
	}
}

/* 扩展：加号点击后的添加功能面板（图片 & PDF文件） */
.more-action-panel {
	height: 240rpx;
	background: #f7f7f8;
	border-top: 1rpx solid #eee;
	display: flex;
	align-items: center;
	padding: 0 40rpx;
	gap: 50rpx;

	.action-item {
		display: flex;
		flex-direction: column;
		align-items: center;
		cursor: pointer;

		.action-icon-box {
			width: 110rpx;
			height: 110rpx;
			background: #ffffff;
			border-radius: 28rpx;
			display: flex;
			align-items: center;
			justify-content: center;
			box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.05);

			.action-icon {
				font-size: 52rpx;
			}
		}

		.action-label {
			margin-top: 12rpx;
			font-size: 24rpx;
			color: #666666;
		}

		&:active {
			opacity: 0.7;
		}
	}
}

.menu-mask {
	position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0, 0, 0, 0.4); display: flex; align-items: center; justify-content: center; z-index: 999;
	.menu-popup {
		width: 75%; background: #ffffff; border-radius: 20rpx; padding: 30rpx;
		.menu-header { display: flex; justify-content: space-between; align-items: center; padding-bottom: 20rpx; border-bottom: 1rpx solid #eee; .menu-title { font-size: 30rpx; font-weight: bold; color: #333; } .close-x { font-size: 30rpx; color: #aaa; padding: 10rpx; } }
		
		.menu-item { 
			display: flex; 
			align-items: center; 
			justify-content: space-between; 
			padding: 24rpx 10rpx; 
			border-bottom: 1rpx solid #f7f7f7; 
			
			.item-left {
				display: flex;
				align-items: center;
				.item-icon { font-size: 34rpx; margin-right: 20rpx; } 
				.item-label { font-size: 28rpx; color: #333; } 
			}
			
			&.danger { .item-label { color: #ff4d4f; } } 
			&:active { background-color: #fafafa; } 
		}
	}
}

.member-scroll-box {
	width: 100%; padding: 20rpx 0; border-bottom: 1rpx solid #eee; white-space: nowrap;
	.member-list {
		display: inline-flex; gap: 24rpx; padding: 0 10rpx;
		.member-item {
			display: flex; flex-direction: column; align-items: center; width: 90rpx;
			.member-avatar { width: 80rpx; height: 80rpx; border-radius: 12rpx; background-color: #f0f0f0; margin-bottom: 8rpx; }
			.member-name { font-size: 22rpx; color: #666; width: 100%; text-align: center; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
			&:active { opacity: 0.7; }

			&.add-btn-item {
				.add-avatar-box {
					width: 80rpx; height: 80rpx; border-radius: 12rpx; border: 2rpx dashed #b0b0b0;
					display: flex; align-items: center; justify-content: center; background-color: #fafafa; margin-bottom: 8rpx;
					.plus-symbol { font-size: 44rpx; color: #888; font-weight: 300; line-height: 1; }
				}
			}
		}
	}
}

/* 邀请弹窗相关样式 */
.invite-mask {
	position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.5);
	display: flex; align-items: center; justify-content: center; z-index: 1000;
	
	.invite-popup {
		width: 80%; max-height: 70vh; background: #ffffff; border-radius: 20rpx; padding: 30rpx;
		display: flex; flex-direction: column;

		.invite-header {
			display: flex; justify-content: space-between; align-items: center;
			padding-bottom: 20rpx; border-bottom: 1rpx solid #eee;
			.invite-title { font-size: 30rpx; font-weight: bold; color: #333; }
			.close-x { font-size: 30rpx; color: #aaa; padding: 10rpx; }
		}

		.friend-select-list {
			max-height: 50vh; 
			margin: 20rpx 0;
		
			.friend-select-item {
				display: flex; 
				align-items: center; 
				padding: 18rpx 0; 
				border-bottom: 1rpx solid #f7f7f7;
				cursor: pointer;
		
				checkbox {
					pointer-events: none;
				}
		
				.friend-avatar { width: 70rpx; height: 70rpx; border-radius: 10rpx; margin: 0 20rpx; }
				.friend-name { font-size: 28rpx; color: #333; }
				
				&:active {
					background-color: #f9f9f9;
				}
			}
			
			.empty-tip {
				text-align: center; color: #999; font-size: 26rpx; padding: 40rpx 0;
			}
		}

		.invite-footer {
			display: flex; gap: 20rpx; margin-top: 10rpx;
			button {
				flex: 1; height: 72rpx; line-height: 72rpx; font-size: 28rpx; border-radius: 12rpx; border: none;
				&::after { border: none; }
			}
			.cancel-btn { background: #f0f0f0; color: #666; }
			.confirm-btn {
				background: #2b70f8; color: #ffffff;
				&[disabled] { background: #bcdcff; color: #ffffff; opacity: 0.7; }
			}
		}
	}
}
</style>