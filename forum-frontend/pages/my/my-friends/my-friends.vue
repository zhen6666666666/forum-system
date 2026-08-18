<template>
	<view class="friends-container">
		<!-- 顶部分栏 Tab -->
		<view class="tab-header">
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 0 }" 
				@click="switchTab(0)"
			>
				好友列表
			</view>
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 1 }" 
				@click="switchTab(1)"
			>
				好友申请
				<view class="badge" v-if="applyList.length > 0">{{ applyList.length }}</view>
			</view>
		</view>

		<!-- 内容区域 -->
		<view class="tab-content">
			<!-- 1. 好友列表 Tab -->
			<view v-if="currentTab === 0" class="list-wrapper">
				<view v-if="friendList.length === 0" class="empty-box">
					<text class="empty-icon">👥</text>
					<text class="empty-text">暂无好友，快去社区认识新朋友吧~</text>
				</view>

				<view class="user-item" v-for="item in friendList" :key="item.id || item.uid">
					<!-- 点击头像进入对方主页 -->
					<image 
						class="avatar" 
						:src="item.avatar || '/static/default-avatar.png'" 
						mode="aspectFill"
						@click="goToSpace(item.id || item.uid)"
					></image>
					
					<!-- 点击昵称/基本信息进入对方主页 -->
					<view class="info-box" @click="goToSpace(item.id || item.uid)">
						<text class="nickname">{{ item.username || item.nickname || '用户' }}</text>
						<!-- 💡 关键修复：直接读取后端的 uid 字段，防止被数字主键覆盖 -->
						<text class="sub-info">UID: {{ item.uid || item.id }}</text>
					</view>
					
					<!-- 好友操作：发消息、删除 -->
					<view class="action-box">
						<button class="btn btn-chat" @click="handleChat(item)">发消息</button>
						<button class="btn btn-delete" @click="handleDeleteFriend(item)">删除</button>
					</view>
				</view>
			</view>

			<!-- 2. 好友申请 Tab -->
			<view v-if="currentTab === 1" class="list-wrapper">
				<view v-if="applyList.length === 0" class="empty-box">
					<text class="empty-icon">📩</text>
					<text class="empty-text">暂无待处理的好友申请</text>
				</view>

				<view class="user-item apply-item" v-for="item in applyList" :key="item.id">
					<!-- 点击申请人头像进入对方主页 -->
					<image 
						class="avatar" 
						:src="item.fromAvatar || item.avatar || '/static/default-avatar.png'" 
						mode="aspectFill"
						@click="goToSpace(item.fromUserId || item.userId || item.id)"
					></image>
					<!-- 点击申请人信息进入对方主页 -->
					<view class="info-box" @click="goToSpace(item.fromUserId || item.userId || item.id)">
						<text class="nickname">{{ item.fromUsername || item.username || '未知用户' }}</text>
						<text class="reason-text">附言：{{ item.reason || '无' }}</text>
					</view>
					<view class="action-box">
						<button class="btn btn-accept" @click="handleAccept(item.id)">同意</button>
						<button class="btn btn-reject" @click="handleReject(item.id)">拒绝</button>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			currentTab: 0, // 0: 好友列表, 1: 好友申请
			friendList: [],
			applyList: []
		};
	},
	onShow() {
		this.loadData();
	},
	methods: {
		switchTab(index) {
			this.currentTab = index;
			this.loadData();
		},
		async loadData() {
			if (this.currentTab === 0) {
				await this.fetchFriendList();
			} else {
				await this.fetchApplyList();
			}
		},
		// 获取好友列表
		async fetchFriendList() {
			try {
				const res = await this.$request({
					url: '/friend/list',
					method: 'GET'
				});
				if (res.code === 200) {
					console.log('后端返回的好友列表数据：', res.data);
					this.friendList = res.data || [];
				} else {
					uni.showToast({ title: res.msg || '获取好友失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络请求错误', icon: 'none' });
			}
		},
		// 获取待处理的好友申请
		async fetchApplyList() {
			try {
				const res = await this.$request({
					url: '/friend/apply/list',
					method: 'GET'
				});
				if (res.code === 200) {
					this.applyList = res.data || [];
				} else {
					uni.showToast({ title: res.msg || '获取申请失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络请求错误', icon: 'none' });
			}
		},
		// 同意好友申请
		async handleAccept(applyId) {
			try {
				const res = await this.$request({
					url: `/friend/accept?applyId=${applyId}`,
					method: 'POST'
				});
				if (res.code === 200) {
					uni.showToast({ title: '已通过好友申请', icon: 'success' });
					this.fetchApplyList();
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '请求失败', icon: 'none' });
			}
		},
		// 拒绝好友申请
		async handleReject(applyId) {
			try {
				const res = await this.$request({
					url: `/friend/reject?applyId=${applyId}`,
					method: 'POST'
				});
				if (res.code === 200) {
					uni.showToast({ title: '已拒绝该申请', icon: 'none' });
					this.fetchApplyList();
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '请求失败', icon: 'none' });
			}
		},
		// 删除好友
		handleDeleteFriend(friend) {
			// 优先传给后端的主键 ID (id 或 friendId)
			const friendId = friend.id || friend.friendId || friend.userId;
			uni.showModal({
				title: '提示',
				content: `确定要删除好友【${friend.username || '该用户'}】吗？`,
				success: async (res) => {
					if (res.confirm) {
						try {
							const apiRes = await this.$request({
								url: `/friend/${friendId}`,
								method: 'DELETE'
							});
							if (apiRes.code === 200) {
								uni.showToast({ title: '已被成功删除', icon: 'none' });
								this.fetchFriendList();
							} else {
								uni.showToast({ title: apiRes.msg || '删除失败', icon: 'none' });
							}
						} catch (e) {
							uni.showToast({ title: '请求失败', icon: 'none' });
						}
					}
				}
			});
		},
		// 跳转发起私聊
		async handleChat(friend) {
			// 接口请求需要的 ID
			const targetId = friend.id || friend.userId || friend.friendId;
			const targetUsername = friend.username || friend.nickname || '';
			const targetAvatar = friend.avatar || '';

			if (!targetId) {
				uni.showToast({ title: '无法获取用户信息', icon: 'none' });
				return;
			}

			try {
				// 1. 调用触发会话接口
				await this.$request({
					url: `/chat/touch-session?targetUserId=${targetId}`,
					method: 'POST'
				});

				// 2. 跳转独立私聊页面，并携带用户基本信息
				uni.navigateTo({
					url: `/pages/chat/chat-detail?targetUserId=${targetId}&targetUsername=${encodeURIComponent(targetUsername)}&targetAvatar=${encodeURIComponent(targetAvatar)}`
				});
			} catch (e) {
				uni.showToast({ title: '发起对话失败', icon: 'none' });
			}
		},
		// 跳转对方个人主页
		goToSpace(userId) {
			if (userId) {
				uni.navigateTo({
					url: `/pages/user/space?userId=${userId}`
				});
			} else {
				uni.showToast({ title: '无法获取用户 ID', icon: 'none' });
			}
		}
	}
};
</script>

<style lang="scss" scoped>
page {
	background-color: #f4f6fa;
}

.friends-container {
	display: flex;
	flex-direction: column;
	min-height: 100vh;
}

/* 顶部 Tab 栏 */
.tab-header {
	display: flex;
	background-color: #ffffff;
	border-bottom: 1rpx solid #eef0f3;
	position: sticky;
	top: 0;
	z-index: 10;

	.tab-item {
		flex: 1;
		text-align: center;
		padding: 28rpx 0;
		font-size: 30rpx;
		color: #606266;
		font-weight: 500;
		position: relative;
		transition: all 0.2s ease;

		&.active {
			color: #2979ff;
			font-weight: bold;

			&::after {
				content: '';
				position: absolute;
				bottom: 0;
				left: 50%;
				transform: translateX(-50%);
				width: 48rpx;
				height: 6rpx;
				background-color: #2979ff;
				border-radius: 3rpx;
			}
		}

		.badge {
			display: inline-block;
			background-color: #ff4d4f;
			color: #fff;
			font-size: 20rpx;
			padding: 2rpx 10rpx;
			border-radius: 20rpx;
			margin-left: 8rpx;
			vertical-align: top;
		}
	}
}

/* 列表展示区 */
.list-wrapper {
	padding: 20rpx 30rpx;
}

.user-item {
	background-color: #ffffff;
	border-radius: 20rpx;
	padding: 24rpx;
	display: flex;
	align-items: center;
	margin-bottom: 20rpx;
	box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.02);

	.avatar {
		width: 100rpx;
		height: 100rpx;
		border-radius: 50%;
		background-color: #eee;
		flex-shrink: 0;
		
		&:active {
			opacity: 0.8;
		}
	}

	.info-box {
		flex: 1;
		margin-left: 20rpx;
		display: flex;
		flex-direction: column;
		justify-content: center;
		min-width: 0;

		&:active {
			opacity: 0.8;
		}

		.nickname {
			font-size: 30rpx;
			font-weight: bold;
			color: #303133;
			margin-bottom: 6rpx;
			overflow: hidden;
			text-overflow: ellipsis;
			white-space: nowrap;
		}

		.sub-info {
			font-size: 24rpx;
			color: #909399;
		}

		.reason-text {
			font-size: 24rpx;
			color: #606266;
			background-color: #f7f8fa;
			padding: 6rpx 12rpx;
			border-radius: 8rpx;
			margin-top: 4rpx;
			display: inline-block;
		}
	}

	.action-box {
		display: flex;
		align-items: center;
		gap: 12rpx;
		margin-left: 16rpx;

		.btn {
			font-size: 24rpx;
			padding: 10rpx 24rpx;
			border-radius: 30rpx;
			line-height: 1.4;
			margin: 0;

			&::after {
				border: none;
			}

			&.btn-chat {
				background-color: #e8f3ff;
				color: #2979ff;
			}

			&.btn-delete {
				background-color: #fff1f0;
				color: #ff4d4f;
			}

			&.btn-accept {
				background-color: #2979ff;
				color: #ffffff;
			}

			&.btn-reject {
				background-color: #f4f4f5;
				color: #909399;
			}
		}
	}
}

/* 空状态 */
.empty-box {
	display: flex;
	flex-direction: column;
	align-items: center;
	justify-content: center;
	padding: 120rpx 0;

	.empty-icon {
		font-size: 80rpx;
		margin-bottom: 20rpx;
	}

	.empty-text {
		font-size: 28rpx;
		color: #909399;
	}
}
</style>