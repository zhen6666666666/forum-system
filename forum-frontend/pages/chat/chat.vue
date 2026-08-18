<template>
	<view class="chat-list-container">
		<!-- 顶部建群与标题栏 -->
		<view class="top-bar">
			<text class="bar-title">消息</text>
			<button class="create-group-btn" @click="openCreateGroupModal">➕ 发起群聊</button>
		</view>

		<!-- 1. 游客模式专属引导提示块 -->
		<view class="guest-box" v-if="isGuest">
			<text class="guest-icon">🔒</text>
			<text class="guest-title">当前处于游客模式</text>
			<text class="guest-sub">登录后即可收发私聊消息、参与群聊及创建互动~</text>
			<button class="login-btn" @click="goToLogin">立即登录 / 注册</button>
		</view>

		<!-- 2. 已登录状态下的视图 -->
		<template v-else>
			<!-- 待处理群邀请提示条幅 -->
			<view class="invitation-banner" v-if="pendingInvitations.length > 0">
				<view class="invite-item" v-for="item in pendingInvitations" :key="item.groupId">
					<text class="invite-text">📢 {{ item.ownerName }} 邀请你加入群聊「{{ item.groupName }}」</text>
					<view class="btn-group">
						<button class="mini-btn agree" @click="respondInvite(item.groupId, true)">同意</button>
						<button class="mini-btn reject" @click="respondInvite(item.groupId, false)">拒绝</button>
					</view>
				</view>
			</view>

			<!-- 会话列表 (包含私聊 + 群聊) -->
			<view class="contact-list" v-if="contacts.length > 0">
				<view 
					class="contact-item" 
					:class="{ 'is-pinned': item.isPinned }"
					v-for="item in contacts" 
					:key="item.groupId ? 'g_' + item.groupId : 'u_' + item.targetUserId" 
					@click="openChat(item)"
				>
					<view class="avatar-wrapper">
						<image class="avatar" :src="item.groupId ? '/static/group-avatar.png' : (item.targetAvatar || '/static/default-avatar.png')" mode="aspectFill"></image>
						
						<block v-if="item.unreadCount && item.unreadCount > 0">
							<view class="dot-badge" v-if="item.isMuted"></view>
							<text class="badge" v-else>
								{{ item.unreadCount > 99 ? '99+' : item.unreadCount }}
							</text>
						</block>
					</view>

					<view class="info-box">
						<view class="top-row">
							<text class="username">{{ item.groupId ? '[群聊] ' + item.groupName : (item.targetUsername || '用户') }}</text>
							<text class="time">{{ formatTime(item.lastTime) }}</text>
						</view>
						<view class="bottom-row">
							<text class="last-msg">{{ formatLastMsg(item) }}</text>
							<text class="mute-icon" v-if="item.isMuted">🔕</text>
						</view>
					</view>
				</view>
			</view>

			<!-- 暂无消息空状态 -->
			<view class="empty-box" v-else-if="!loading">
				<text class="empty-icon">💬</text>
				<text class="empty-text">暂无聊天记录，快去发起对话吧~</text>
			</view>
		</template>

		<!-- 发起群聊选择弹窗（修改：文案提示 & 候选联系人绑定字段） -->
		<view class="modal-mask" v-if="showGroupModal" @click="showGroupModal = false">
			<view class="modal-content" @click.stop>
				<text class="modal-title">发起群聊 (满 3 人同意即可成立)</text>
				<input class="group-name-input" v-model="newGroupName" placeholder="请输入群聊名称..." />
				
				<text class="sub-title">请选择邀请的联系人 (至少选择2人):</text>
				<scroll-view scroll-y class="contact-select-scroll">
					<checkbox-group @change="onUserSelectChange">
						<label class="user-check-item" v-for="user in availableFriends" :key="user.id">
							<checkbox :value="String(user.id)" />
							<text class="user-name">{{ user.username }}</text>
						</label>
					</checkbox-group>
				</scroll-view>

				<button class="submit-btn" @click="submitCreateGroup">发送群邀请</button>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			isGuest: false,
			contacts: [],
			pendingInvitations: [],
			showGroupModal: false,
			newGroupName: '',
			selectedUserIds: [],
			availableFriends: [], // 现在存储通过 candidate-contacts 接口获取的用户列表
			loading: false
		};
	},
	onShow() {
		const token = uni.getStorageSync('token');
		if (!token) {
			this.isGuest = true;
			this.contacts = [];
			this.pendingInvitations = [];
			this.updateTabBarBadge(0, false);
			return;
		}

		this.isGuest = false;
		this.fetchContacts();
		this.fetchPendingInvitations();
	},
	methods: {
		updateTabBarBadge(totalUnread, hasMutedUnread) {
			const tabIndex = 3; 

			if (totalUnread > 0) {
				uni.hideTabBarRedDot({ index: tabIndex }).catch(() => {});
				const badgeText = totalUnread > 99 ? '99+' : String(totalUnread);
				uni.setTabBarBadge({
					index: tabIndex,
					text: badgeText
				}).catch(() => {});
			} else if (hasMutedUnread) {
				uni.removeTabBarBadge({ index: tabIndex }).catch(() => {});
				uni.showTabBarRedDot({ index: tabIndex }).catch(() => {});
			} else {
				uni.removeTabBarBadge({ index: tabIndex }).catch(() => {});
				uni.hideTabBarRedDot({ index: tabIndex }).catch(() => {});
			}
		},

		goToLogin() {
			uni.navigateTo({
				url: '/pages/login/login'
			});
		},

		checkAuth() {
			if (this.isGuest) {
				uni.showModal({
					title: '提示',
					content: '该功能需要登录后使用，是否前往登录？',
					confirmText: '去登录',
					cancelText: '取消',
					success: (res) => {
						if (res.confirm) {
							this.goToLogin();
						}
					}
				});
				return false;
			}
			return true;
		},

		async fetchContacts() {
			this.loading = true;
			try {
				const res = await this.$request({ url: '/chat/contacts', method: 'GET' });
				if (res.code === 200) {
					this.contacts = res.data || [];

					const totalUnread = this.contacts.reduce((sum, item) => {
						return !item.isMuted ? sum + (item.unreadCount || 0) : sum;
					}, 0);
					const hasMutedUnread = this.contacts.some(item => item.isMuted && item.unreadCount > 0);

					this.updateTabBarBadge(totalUnread, hasMutedUnread);
				}
			} catch (e) {
				console.error('获取联系人列表失败', e);
			} finally {
				this.loading = false;
			}
		},

		async fetchPendingInvitations() {
			try {
				const res = await this.$request({ url: '/chat/group/pending-invitations', method: 'GET' });
				if (res.code === 200) {
					this.pendingInvitations = res.data || [];
				}
			} catch (e) {
				console.error('获取待确认邀请失败', e);
			}
		},

		// 新增：向后端拉取完整的候选联系人（好友+有过联系+同群）
		async fetchCandidateContacts() {
			try {
				const res = await this.$request({ url: '/chat/group/candidate-contacts', method: 'GET' });
				if (res.code === 200) {
					this.availableFriends = res.data || [];
				}
			} catch (e) {
				console.error('获取候选联系人失败', e);
			}
		},

		async respondInvite(groupId, agree) {
			if (!this.checkAuth()) return;

			uni.showLoading({ title: '处理中...' });
			try {
				const res = await this.$request({
					url: `/chat/group/respond-invite?groupId=${groupId}&agree=${agree}`,
					method: 'POST'
				});
				uni.hideLoading();
				if (res.code === 200) {
					uni.showToast({ title: res.data || '操作成功', icon: 'none' });
					this.fetchPendingInvitations();
					this.fetchContacts();
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (e) {
				uni.hideLoading();
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},

		openCreateGroupModal() {
			if (!this.checkAuth()) return;

			this.newGroupName = '';
			this.selectedUserIds = [];
			this.showGroupModal = true;
			
			// 打开弹窗时，请求最新的候选联系人列表
			this.fetchCandidateContacts();
		},

		onUserSelectChange(e) {
			this.selectedUserIds = e.detail.value.map(Number);
		},

		async submitCreateGroup() {
			if (!this.checkAuth()) return;

			if (!this.newGroupName.trim()) {
				return uni.showToast({ title: '请输入群名称', icon: 'none' });
			}
			if (this.selectedUserIds.length < 2) {
				return uni.showToast({ title: '请至少选择 2 位联系人', icon: 'none' });
			}

			uni.showLoading({ title: '发送邀请中...' });
			try {
				const res = await this.$request({
					url: '/chat/group/create',
					method: 'POST',
					data: {
						name: this.newGroupName.trim(),
						invitedUserIds: this.selectedUserIds
					}
				});
				uni.hideLoading();

				if (res.code === 200) {
					uni.showToast({ title: '邀请已发送', icon: 'success' });
					this.showGroupModal = false;
					this.fetchPendingInvitations();
				} else {
					uni.showToast({ title: res.msg || '创建失败', icon: 'none' });
				}
			} catch (e) {
				uni.hideLoading();
				uni.showToast({ title: '请求失败', icon: 'none' });
			}
		},

		openChat(item) {
			if (!this.checkAuth()) return;

			if (item.groupId) {
				uni.navigateTo({
					url: `/pages/chat/chat-detail?groupId=${item.groupId}&groupName=${encodeURIComponent(item.groupName || '群聊')}`
				});
			} else {
				uni.navigateTo({
					url: `/pages/chat/chat-detail?targetUserId=${item.targetUserId}&targetUsername=${encodeURIComponent(item.targetUsername || '')}&targetAvatar=${encodeURIComponent(item.targetAvatar || '')}`
				});
			}
		},

		formatTime(timeStr) {
			if (!timeStr) return '';
			return timeStr.replace('T', ' ').substring(11, 16);
		},

		formatLastMsg(item) {
			if (!item.lastMessage) return '暂无消息';
			if (item.lastMsgType === 'image') return '[图片]';
			if (item.lastMsgType === 'file') return '[文档] ' + item.lastMessage;
			return item.lastMessage;
		}
	}
};
</script>

<style lang="scss">
page { background-color: #f7f8fa; }

.chat-list-container { padding-bottom: 30rpx; }

/* 顶栏配置 */
.top-bar {
	display: flex;
	justify-content: space-between;
	align-items: center;
	padding: 24rpx 30rpx;
	background: #ffffff;
	border-bottom: 1rpx solid #eaeaea;

	.bar-title { font-size: 36rpx; font-weight: bold; color: #333; }
	.create-group-btn {
		margin: 0;
		font-size: 24rpx;
		background: #007aff;
		color: #fff;
		border-radius: 30rpx;
		padding: 0 24rpx;
		height: 56rpx;
		line-height: 56rpx;
		&::after { border: none; }
	}
}

/* 待处理邀请提示条 */
.invitation-banner {
	background: #fffbe6;
	border-bottom: 1rpx solid #ffe58f;
	padding: 16rpx 24rpx;

	.invite-item {
		display: flex;
		justify-content: space-between;
		align-items: center;
		margin-bottom: 12rpx;
		&:last-child { margin-bottom: 0; }

		.invite-text { font-size: 24rpx; color: #d48806; flex: 1; }
		.btn-group {
			display: flex;
			margin-left: 12rpx;
			.mini-btn {
				font-size: 22rpx;
				padding: 0 16rpx;
				height: 48rpx;
				line-height: 48rpx;
				margin-left: 8rpx;
				border-radius: 8rpx;
				&::after { border: none; }
				&.agree { background: #52c41a; color: #fff; }
				&.reject { background: #ff4d4f; color: #fff; }
			}
		}
	}
}

/* 联系人列表项 */
.contact-item {
	display: flex;
	align-items: center;
	background: #ffffff;
	padding: 26rpx 30rpx;
	border-bottom: 1rpx solid #f0f0f0;
	transition: background-color 0.2s ease;

	&.is-pinned {
		background-color: #ededed;
	}

	&:active { background-color: #e5e5e5; }

	.avatar-wrapper {
		position: relative;
		margin-right: 24rpx;
		flex-shrink: 0;

		.avatar {
			width: 96rpx;
			height: 96rpx;
			border-radius: 50%;
			background-color: #eee;
			display: block;
		}

		.badge {
			position: absolute;
			top: -6rpx;
			right: -6rpx;
			background-color: #ff4d4f;
			color: #ffffff;
			font-size: 20rpx;
			font-weight: bold;
			height: 32rpx;
			line-height: 32rpx;
			padding: 0 10rpx;
			min-width: 32rpx;
			border-radius: 16rpx;
			text-align: center;
			box-sizing: border-box;
			border: 2rpx solid #ffffff;
		}

		.dot-badge {
			position: absolute;
			top: 2rpx;
			right: 2rpx;
			width: 18rpx;
			height: 18rpx;
			background-color: #ff4d4f;
			border-radius: 50%;
			border: 3rpx solid #ffffff;
		}
	}

	.info-box {
		flex: 1;
		display: flex;
		flex-direction: column;
		overflow: hidden;

		.top-row {
			display: flex;
			justify-content: space-between;
			align-items: center;
			margin-bottom: 10rpx;

			.username { font-size: 30rpx; font-weight: bold; color: #333333; }
			.time { font-size: 22rpx; color: #aaaaaa; }
		}

		.bottom-row {
			display: flex;
			align-items: center;
			justify-content: space-between;

			.last-msg {
				flex: 1;
				font-size: 26rpx;
				color: #888888;
				white-space: nowrap;
				overflow: hidden;
				text-overflow: ellipsis;
				margin-right: 12rpx;
			}

			.mute-icon {
				font-size: 24rpx;
				color: #b2b2b2;
				flex-shrink: 0;
			}
		}
	}
}

.empty-box {
	display: flex;
	flex-direction: column;
	align-items: center;
	padding-top: 200rpx;
	.empty-icon { font-size: 90rpx; margin-bottom: 20rpx; }
	.empty-text { font-size: 26rpx; color: #aaaaaa; }
}

/* 弹窗样式 */
.modal-mask {
	position: fixed;
	top: 0; left: 0; right: 0; bottom: 0;
	background: rgba(0,0,0,0.5);
	display: flex;
	align-items: center;
	justify-content: center;
	z-index: 999;

	.modal-content {
		width: 80%;
		background: #fff;
		border-radius: 20rpx;
		padding: 30rpx;

		.modal-title { font-size: 30rpx; font-weight: bold; display: block; margin-bottom: 20rpx; }
		.group-name-input {
			height: 70rpx;
			background: #f5f5f5;
			border-radius: 10rpx;
			padding: 0 20rpx;
			font-size: 26rpx;
			margin-bottom: 20rpx;
		}
		.sub-title { font-size: 24rpx; color: #666; display: block; margin-bottom: 12rpx; }
		
		/* 优化：增加联系人列表的滚动显示，防止人数过多超出弹窗 */
		.contact-select-scroll {
			max-height: 360rpx;
		}

		.user-check-item {
			display: flex;
			align-items: center;
			padding: 12rpx 0;
			.user-name { font-size: 28rpx; margin-left: 12rpx; }
		}
		.submit-btn {
			margin-top: 30rpx;
			background: #007aff;
			color: #fff;
			font-size: 28rpx;
			border-radius: 35rpx;
		}
	}
}

/* 游客模式卡片样式 */
.guest-box {
	display: flex;
	flex-direction: column;
	align-items: center;
	justify-content: center;
	padding: 120rpx 60rpx 0 60rpx;
	text-align: center;

	.guest-icon {
		font-size: 100rpx;
		margin-bottom: 24rpx;
	}

	.guest-title {
		font-size: 34rpx;
		font-weight: bold;
		color: #333333;
		margin-bottom: 12rpx;
	}

	.guest-sub {
		font-size: 26rpx;
		color: #888888;
		line-height: 1.5;
		margin-bottom: 50rpx;
	}

	.login-btn {
		width: 100%;
		height: 88rpx;
		line-height: 88rpx;
		background: #007aff;
		color: #ffffff;
		font-size: 30rpx;
		font-weight: bold;
		border-radius: 44rpx;
		box-shadow: 0 8rpx 20rpx rgba(0, 122, 255, 0.3);

		&::after {
			border: none;
		}

		&:active {
			opacity: 0.9;
		}
	}
}
</style>