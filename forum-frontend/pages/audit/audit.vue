<template>
	<view class="container">
		<!-- 顶部双轨道 Tab 栏 -->
		<view class="tab-header">
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 0 }" 
				@click="switchTab(0)"
			>未审核</view>
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 1 }" 
				@click="switchTab(1)"
			>已审核</view>
		</view>

		<!-- 帖子列表展示 -->
		<view class="post-list" v-if="list.length > 0">
			<view class="post-card" v-for="item in list" :key="item.id">
				<!-- 作者信息与发布时间 -->
				<view class="card-header">
					<view class="user-box">
						<image class="avatar" :src="item.avatar || '/static/default-avatar.png'" mode="aspectFill"></image>
						<view class="user-meta">
							<text class="username">{{ item.username || '匿名用户' }}</text>
							<text class="time">{{ formatTime(item.createTime) }}</text>
						</view>
					</view>
					
					<!-- 状态标签 (仅在“已审核”轨下显示) -->
					<view class="status-badge-box" v-if="currentTab === 1">
						<text class="badge pass" v-if="item.status === 1">✅ 已通过</text>
						<text class="badge reject" v-if="item.status === 2">❌ 已驳回</text>
					</view>
				</view>

				<!-- 帖子内容 preview -->
				<view class="card-body" @click="goToDetail(item.id)">
					<!-- 1. 标题 -->
					<text class="post-title">{{ item.title }}</text>
					
					<!-- 2. 正文（限制最多显示 2 行） -->
					<text class="post-content">{{ item.content }}</text>
					
					<!-- 3. 第一张图片 preview -->
					<view class="post-media-single" v-if="getFirstImage(item)">
						<image 
							class="single-img" 
							:src="getFirstImage(item)" 
							mode="aspectFill"
						></image>
					</view>
					
					<!-- 驳回原因展示 (状态为驳回时显示) -->
					<view class="reject-reason-box" v-if="item.status === 2 && item.rejectReason">
						<text class="reason-label">驳回原因：</text>
						<text class="reason-text">{{ item.rejectReason }}</text>
					</view>
				</view>

				<!-- 底部审核操作按钮 (仅在“未审核”轨下显示) -->
				<view class="card-footer" v-if="currentTab === 0">
					<button class="btn btn-reject" @click="openRejectModal(item)">驳回</button>
					<button class="btn btn-pass" @click="handlePass(item)">通过</button>
				</view>
			</view>
		</view>

		<!-- 空状态兜底 -->
		<view class="empty-box" v-else>
			<text class="empty-text">{{ currentTab === 0 ? '暂无待审核的吐槽记录~' : '暂无已审核记录~' }}</text>
		</view>

		<!-- 驳回理由输入弹窗 Modal -->
		<view class="modal-mask" v-if="showRejectModal" @click="closeRejectModal">
			<view class="modal-content" @click.stop>
				<view class="modal-header">
					<text class="modal-title">填写驳回理由</text>
					<text class="close-btn" @click="closeRejectModal">✕</text>
				</view>
				<view class="modal-body">
					<textarea 
						class="reason-textarea" 
						v-model="rejectReason" 
						placeholder="请输入驳回理由，如：内容含有违规敏感信息..." 
						maxlength="100"
					/>
				</view>
				<view class="modal-footer">
					<button class="btn-cancel" @click="closeRejectModal">取消</button>
					<button class="btn-confirm" :loading="submitting" @click="submitReject">确认驳回</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			currentTab: 0, // 0: 未审核, 1: 已审核
			list: [],
			showRejectModal: false,
			currentPostId: null,
			rejectReason: '',
			submitting: false
		};
	},
	onShow() {
		this.fetchAuditList();
	},
	methods: {
		switchTab(index) {
			this.currentTab = index;
			this.fetchAuditList();
		},

		// 获取第一张图片的辅助方法
		getFirstImage(item) {
			if (!item) return '';
			// 情况1：images 是数组/ JSON 字符串或逗号分割字符串
			if (Array.isArray(item.images) && item.images.length > 0) {
				return item.images[0];
			}
			if (typeof item.images === 'string' && item.images.trim()) {
				// 如果是 JSON 数组字符串或逗号分割的 URL
				if (item.images.startsWith('[')) {
					try {
						const arr = JSON.parse(item.images);
						return arr[0] || '';
					} catch(e) {}
				}
				return item.images.split(',')[0];
			}
			// 情况2：后端传的字段叫 image 或 imgUrl
			if (item.image) return item.image;
			if (item.cover) return item.cover;

			return '';
		},

		// 拉取审核列表
		async fetchAuditList() {
			try {
				uni.showLoading({ title: '加载中...' });
				const res = await this.$request({
					url: `/post/audit/list?type=${this.currentTab}`,
					method: 'GET'
				});
				uni.hideLoading();

				if (res.code === 200) {
					this.list = res.data || [];
				} else {
					uni.showToast({ title: res.msg || '获取失败', icon: 'none' });
				}
			} catch (e) {
				uni.hideLoading();
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},

		// 点击“通过”
		handlePass(post) {
			uni.showModal({
				title: '审核确认',
				content: `确定通过帖子【${post.title}】的发布申请吗？`,
				confirmColor: '#52c41a',
				success: async (res) => {
					if (res.confirm) {
						this.submitAudit(post.id, 1, '');
					}
				}
			});
		},

		// 打开“驳回”弹窗
		openRejectModal(post) {
			this.currentPostId = post.id;
			this.rejectReason = '';
			this.showRejectModal = true;
		},

		closeRejectModal() {
			this.showRejectModal = false;
			this.currentPostId = null;
		},

		// 提交“驳回”
		async submitReject() {
			if (!this.rejectReason.trim()) {
				return uni.showToast({ title: '请填写驳回理由', icon: 'none' });
			}
			this.submitting = true;
			await this.submitAudit(this.currentPostId, 2, this.rejectReason.trim());
			this.submitting = false;
			this.closeRejectModal();
		},

		// 发送审核请求
		async submitAudit(postId, status, rejectReason) {
			try {
				const res = await this.$request({
					url: '/post/audit',
					method: 'POST',
					data: {
						postId: postId,
						status: status,
						rejectReason: rejectReason
					}
				});

				if (res.code === 200) {
					uni.showToast({ title: status === 1 ? '审核通过' : '已成功驳回', icon: 'success' });
					this.fetchAuditList(); // 刷新当前列表
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常，操作失败', icon: 'none' });
			}
		},

		goToDetail(postId) {
			uni.navigateTo({
				url: `/pages/detail/detail?id=${postId}`
			});
		},

		formatTime(timeStr) {
			return timeStr ? timeStr.replace('T', ' ').substring(0, 16) : '';
		}
	}
};
</script>

<style lang="scss">
page { background-color: #f7f8fa; }
.container { padding: 20rpx; }

/* 顶部 Tab 栏 */
.tab-header {
	display: flex;
	background: #ffffff;
	border-radius: 16rpx;
	height: 88rpx;
	margin-bottom: 24rpx;
	box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.02);

	.tab-item {
		flex: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 28rpx;
		color: #666;
		position: relative;

		&.active {
			color: #007aff;
			font-weight: bold;
			font-size: 30rpx;

			&::after {
				content: '';
				position: absolute;
				bottom: 0;
				width: 50rpx;
				height: 6rpx;
				background-color: #007aff;
				border-radius: 3rpx;
			}
		}
	}
}

/* 帖子卡片 */
.post-card {
	background: #ffffff;
	border-radius: 20rpx;
	padding: 28rpx;
	margin-bottom: 20rpx;
	box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.02);

	.card-header {
		display: flex;
		justify-content: space-between;
		align-items: center;
		margin-bottom: 16rpx;

		.user-box {
			display: flex;
			align-items: center;

			.avatar { width: 70rpx; height: 70rpx; border-radius: 50%; background-color: #eee; }
			.user-meta {
				margin-left: 16rpx;
				display: flex;
				flex-direction: column;
				.username { font-size: 26rpx; font-weight: bold; color: #333; }
				.time { font-size: 20rpx; color: #aaa; margin-top: 4rpx; }
			}
		}

		.badge {
			font-size: 22rpx;
			padding: 4rpx 14rpx;
			border-radius: 20rpx;
			font-weight: bold;

			&.pass { background-color: #f6ffed; color: #52c41a; border: 1rpx solid #b7eb8f; }
			&.reject { background-color: #fff2f0; color: #ff4d4f; border: 1rpx solid #ffccc7; }
		}
	}

	.card-body {
		.post-title { 
			font-size: 30rpx; 
			font-weight: bold; 
			color: #111; 
			display: block; 
			margin-bottom: 8rpx; 
		}
		
		/* 关键优化：正文最多只显示两行 */
		.post-content { 
			font-size: 26rpx; 
			color: #555; 
			line-height: 1.5; 
			display: -webkit-box;
			-webkit-box-orient: vertical;
			-webkit-line-clamp: 2; /* 限制为 2 行 */
			overflow: hidden;
			text-overflow: ellipsis;
			word-break: break-all;
		}

		/* 第一张图片预览框 */
		.post-media-single {
			margin-top: 16rpx;
			.single-img {
				width: 220rpx;
				height: 220rpx;
				border-radius: 12rpx;
				background-color: #f2f2f2;
			}
		}

		.reject-reason-box {
			margin-top: 16rpx;
			background-color: #fff2f0;
			border-radius: 12rpx;
			padding: 12rpx 20rpx;
			font-size: 22rpx;
			.reason-label { color: #ff4d4f; font-weight: bold; }
			.reason-text { color: #666; }
		}
	}

	.card-footer {
		display: flex;
		gap: 20rpx;
		margin-top: 24rpx;
		padding-top: 20rpx;
		border-top: 1rpx solid #f5f6f7;

		.btn {
			flex: 1;
			height: 64rpx;
			line-height: 64rpx;
			border-radius: 32rpx;
			font-size: 26rpx;
			font-weight: bold;
			border: none;
			&::after { border: none; }

			&.btn-reject { background-color: #fff1f0; color: #ff4d4f; border: 1rpx solid #ffccc7; }
			&.btn-pass { background-color: #007aff; color: #ffffff; }
		}
	}
}

/* 驳回 Modal 弹窗 */
.modal-mask {
	position: fixed;
	top: 0; left: 0; right: 0; bottom: 0;
	background: rgba(0, 0, 0, 0.5);
	display: flex;
	align-items: center;
	justify-content: center;
	z-index: 999;

	.modal-content {
		width: 80%;
		background: #ffffff;
		border-radius: 24rpx;
		padding: 32rpx;

		.modal-header {
			display: flex;
			justify-content: space-between;
			align-items: center;
			margin-bottom: 20rpx;
			.modal-title { font-size: 30rpx; font-weight: bold; color: #222; }
			.close-btn { font-size: 30rpx; color: #aaa; padding: 10rpx; }
		}

		.reason-textarea {
			width: 100%;
			height: 160rpx;
			background-color: #f5f6f8;
			border-radius: 12rpx;
			padding: 16rpx;
			font-size: 26rpx;
			box-sizing: border-box;
		}

		.modal-footer {
			display: flex;
			gap: 20rpx;
			margin-top: 28rpx;

			button {
				flex: 1;
				height: 70rpx;
				line-height: 70rpx;
				border-radius: 35rpx;
				font-size: 26rpx;
				border: none;
				&::after { border: none; }
			}

			.btn-cancel { background-color: #f0f2f5; color: #666; }
			.btn-confirm { background-color: #ff4d4f; color: #ffffff; font-weight: bold; }
		}
	}
}

.empty-box { text-align: center; padding: 120rpx 0; .empty-text { font-size: 26rpx; color: #ccc; } }
</style>