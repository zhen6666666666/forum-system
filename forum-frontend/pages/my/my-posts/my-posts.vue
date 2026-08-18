<template>
	<view class="my-posts-container">
		<!-- 1. 帖子列表区 -->
		<view v-if="postList.length > 0" class="post-list">
			<view 
				class="post-card" 
				v-for="post in postList" 
				:key="post.id" 
				@click="goToDetail(post.id)"
			>
				<!-- 头部区域：标题 + 可选的状态标签 -->
				<view class="post-header">
					<text class="post-title">{{ post.title }}</text>
					<view class="status-tag" :class="getStatusClass(post.status)" v-if="post.status !== undefined">
						{{ getStatusText(post.status) }}
					</view>
				</view>

				<!-- 摘要/正文内容 -->
				<text class="post-summary">{{ post.content }}</text>

				<!-- 媒体图片 -->
				<view class="post-media-single" v-if="post.images && post.images.length > 0">
					<image 
						class="cover-image" 
						:src="post.images[0]" 
						mode="aspectFill"
						@click.stop="previewImage(0, post.images)"
					></image>
				</view>
				
				<!-- 底部元数据 -->
				<view class="post-footer">
					<text class="post-time">{{ post.formattedTime }}</text>
					<view class="post-stats">
						<view class="stat-item">
							<text class="stat-icon">❤️</text>
							<text class="stat-count">{{ post.likeCount || 0 }}</text>
						</view>
						<view class="stat-item">
							<text class="stat-icon">⭐</text>
							<text class="stat-count">{{ post.favoriteCount || 0 }}</text>
						</view>
					</view>
				</view>
				
				<!-- 驳回原因展示区 -->
				<view class="reject-reason-box" v-if="post.status === 2">
					<view class="reason-content" v-if="post.rejectReason">
						<text class="reject-label">驳回原因：</text>
						<text class="reject-text">{{ post.rejectReason }}</text>
					</view>
					<button class="re-edit-btn" @click.stop="goToEdit(post)">✏️ 重新编辑</button>
				</view>
			</view>
		</view>

		<!-- 2. 空状态兜底区 -->
		<view v-else-if="!loading" class="empty-state">
			<text class="empty-icon">📭</text>
			<text class="empty-text">暂无相关帖子内容~</text>
		</view>
		
		<!-- 3. 加载中状态 -->
		<view v-if="loading" class="loading-box">
			<text class="loading-text">正在努力加载中...</text>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			postList: [],
			loading: false
		};
	},
	onShow() {
		this.fetchData();
	},
	methods: {
		async fetchData() {
			this.loading = true;
			try {
				const res = await this.$request({
					url: '/post/my-posts', 
					method: 'GET'
				});
				if (res.code === 200) {
					this.postList = (res.data || []).map(post => {
						return {
							...post,
							images: this.parseImages(post.mediaUrls),
							formattedTime: post.createTime ? post.createTime.replace('T', ' ').substring(0, 16) : ''
						};
					});
				} else {
					uni.showToast({ title: res.message || '数据拉取失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常，请重试', icon: 'none' });
			} finally {
				this.loading = false;
			}
		},
		
		goToDetail(postId) {
			uni.navigateTo({
				url: `/pages/detail/detail?id=${postId}` 
			});
		},

		getStatusText(status) {
			const statusMap = { 0: '审核中', 1: '审核通过', 2: '已驳回' };
			return statusMap[status] !== undefined ? statusMap[status] : '';
		},

		getStatusClass(status) {
			const classMap = { 0: 'status-pending', 1: 'status-approved', 2: 'status-rejected' };
			return classMap[status] || '';
		},
		
		parseImages(mediaUrls) {
			if (!mediaUrls) return [];
			try {
				if (mediaUrls.startsWith('[')) return JSON.parse(mediaUrls);
				return mediaUrls.split(',').filter(url => url.trim() !== '');
			} catch (e) { return []; }
		},

		previewImage(currentIdx, imgArray) {
			uni.previewImage({
				current: currentIdx,
				urls: imgArray
			});
		},

		// 💡 修复1：使用 uni.reLaunch 跳转至 TabBar 类型的发布页面
		goToEdit(post) {
			if (!post || !post.id) return;
			uni.reLaunch({
				url: `/pages/publish/publish?id=${post.id}`
			});
		}
	}
}
</script>

<style lang="scss">
page { background-color: #f7f8fa; }
.my-posts-container { padding: 20rpx; }

.post-card {
	background: #ffffff; 
	border-radius: 20rpx; 
	padding: 30rpx; 
	margin-bottom: 24rpx;
	box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.03); 
	display: flex; 
	flex-direction: column;
	&:active { background-color: #fafafa; }
}

.post-header { 
	display: flex; 
	justify-content: space-between; 
	align-items: flex-start; 
	margin-bottom: 12rpx; 
	gap: 20rpx; 
}

.post-title { 
	flex: 1; 
	font-size: 32rpx; 
	font-weight: bold; 
	color: #333333; 
	line-height: 1.4; 
}

.status-tag { 
	font-size: 22rpx; 
	padding: 6rpx 16rpx; 
	border-radius: 8rpx; 
	font-weight: 500; 
	white-space: nowrap; 
}

.status-pending { background-color: #fff7e6; color: #ff9900; border: 1rpx solid #ffd591; }
.status-approved { background-color: #e6f7ff; color: #1890ff; border: 1rpx solid #91d5ff; }
.status-rejected { background-color: #fff1f0; color: #f5222d; border: 1rpx solid #ffa39e; }

/* 💡 修复2：补充 overflow: hidden 防止长文本穿透卡片溢出 */
.post-summary { 
	font-size: 28rpx; 
	color: #666666; 
	line-height: 1.5; 
	margin-bottom: 16rpx; 
	display: -webkit-box;
	-webkit-box-orient: vertical;
	-webkit-line-clamp: 2; 
	overflow: hidden; /* 关键点：防止多行溢出 */
	text-overflow: ellipsis;
	word-break: break-all;
}

.post-media-single {
	margin-bottom: 20rpx;
	.cover-image { 
		width: 100%; 
		height: 340rpx; 
		border-radius: 12rpx; 
		background-color: #f0f0f0; 
	}
}

.post-footer { 
	display: flex; 
	justify-content: space-between; 
	align-items: center; 
	border-top: 1rpx solid #f5f6f7; 
	padding-top: 20rpx; 
	margin-top: 6rpx; 
}

.post-time { font-size: 24rpx; color: #999999; }
.post-stats { display: flex; gap: 30rpx; }
.stat-item {
	display: flex; 
	align-items: center;
	.stat-icon { font-size: 26rpx; margin-right: 6rpx; }
	.stat-count { font-size: 24rpx; color: #777777; }
}

/* 💡 修复3：清理重复定义的 reject-reason-box 样式 block */
.reject-reason-box {
	margin-top: 16rpx;
	background-color: #fff2f0;
	border: 1rpx solid #ffccc7;
	border-radius: 12rpx;
	padding: 16rpx 20rpx;
	display: flex;
	flex-direction: column;
	gap: 12rpx;

	.reason-content {
		display: flex;
		align-items: flex-start;
	}

	.reject-label { color: #ff4d4f; font-weight: bold; font-size: 24rpx; white-space: nowrap; }
	.reject-text { color: #666666; font-size: 24rpx; word-break: break-all; }

	.re-edit-btn {
		align-self: flex-end;
		height: 52rpx;
		line-height: 52rpx;
		background: #2b70f8;
		color: #ffffff;
		font-size: 22rpx;
		border-radius: 26rpx;
		padding: 0 24rpx;
		margin: 0;
		border: none;
		&::after { border: none; }
	}
}

.empty-state { 
	padding: 120rpx 0; 
	display: flex; 
	flex-direction: column; 
	align-items: center; 
	justify-content: center; 
	.empty-icon { font-size: 100rpx; margin-bottom: 20rpx; } 
	.empty-text { font-size: 28rpx; color: #aaaaaa; } 
}

.loading-box { 
	text-align: center; 
	padding: 30rpx 0; 
	.loading-text { font-size: 24rpx; color: #bbbbbb; } 
}
</style>