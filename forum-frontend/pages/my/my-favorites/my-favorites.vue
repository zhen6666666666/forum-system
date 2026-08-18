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
				<!-- 头部区域：标题 -->
				<view class="post-header">
					<text class="post-title">{{ post.title }}</text>
				</view>
				
				<text class="post-summary">{{ post.content }}</text>
				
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
			</view>
		</view>

		<!-- 2. 空状态兜底区 -->
		<view v-else-if="!loading" class="empty-state">
			<text class="empty-icon">⭐</text>
			<text class="empty-text">你还没有收藏过任何帖子</text>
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
		this.fetchMyFavorites();
	},
	methods: {
		// 修正方法名为 fetchMyFavorites
		async fetchMyFavorites() {
			this.loading = true;
			try {
				const res = await this.$request({
					url: '/post/my-favorites', 
					method: 'GET'
				});
				if (res.code === 200) {
					this.postList = (res.data || []).map(post => {
						return {
							...post,
							images: this.parseImages(post.mediaUrls),
							formattedTime: post.createTime ? post.createTime.replace('T', ' ').substring(0, 16) : ''
						}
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
		}
	}
}
</script>

<style lang="scss">
page { background-color: #f7f8fa; }
.my-posts-container { padding: 20rpx; }

.post-card {
	background: #ffffff; border-radius: 20rpx; padding: 30rpx; margin-bottom: 24rpx;
	box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.01); display: flex; flex-direction: column;
	&:active { background-color: #fafafa; }
}

.post-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 12rpx; gap: 20rpx; }
.post-title { flex: 1; font-size: 32rpx; font-weight: bold; color: #333333; line-height: 1.4; }

.post-summary { 
	font-size: 28rpx; 
	color: #666666; 
	line-height: 1.5; 
	margin-bottom: 16rpx; 
	display: -webkit-box;
	-webkit-box-orient: vertical;
	-webkit-line-clamp: 2;
	overflow: hidden;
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

.post-footer { display: flex; justify-content: space-between; align-items: center; border-top: 1rpx solid #f5f6f7; padding-top: 20rpx; margin-top: 6rpx; }
.post-stats { display: flex; gap: 30rpx; }
.stat-item {
	display: flex; align-items: center;
	.stat-icon { font-size: 26rpx; margin-right: 6rpx; }
	.stat-count { font-size: 24rpx; color: #777777; }
}

.empty-state { padding: 120rpx 0; display: flex; flex-direction: column; align-items: center; justify-content: center; .empty-icon { font-size: 100rpx; margin-bottom: 20rpx; } .empty-text { font-size: 28rpx; color: #aaaaaa; } }
.loading-box { text-align: center; padding: 30rpx 0; .loading-text { font-size: 24rpx; color: #bbbbbb; } }
</style>