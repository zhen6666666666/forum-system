<template>
	<view class="container">
		<!-- 1. 板块头部信息卡片 -->
		<view class="board-header-card" v-if="board">
			<image class="header-icon" :src="board.icon || '/static/default-board.png'" mode="aspectFill"></image>
			<view class="header-meta">
				<text class="board-title">{{ board.name }}</text>
				<text class="board-desc">{{ board.description || '暂无板块描述' }}</text>
				<text class="board-count">累计发帖：{{ board.postCount || 0 }} 篇</text>
			</view>
		</view>

		<!-- 2. 板块所属帖子列表区 -->
		<view class="post-section">
			<view class="section-title">板块动态</view>
			
			<view class="post-list" v-if="postList.length > 0">
				<view 
					class="post-card" 
					v-for="item in postList" 
					:key="item.id" 
					@click="goToPostDetail(item.id)"
				>
					<!-- 发帖人信息 -->
					<view class="user-row">
						<image class="avatar" :src="item.avatar || '/static/default-avatar.png'"></image>
						<view class="user-meta">
							<text class="username">{{ item.username || '匿名用户' }}</text>
							<text class="time">{{ formatTime(item.createTime) }}</text>
						</view>
					</view>

					<!-- 帖子核心内容 -->
					<text class="post-title">{{ item.title }}</text>
					<text class="post-content">{{ item.content }}</text>

					<!-- 底部互动栏 -->
					<view class="post-footer">
						<text class="action-item">❤️ {{ item.likeCount || 0 }} 点赞</text>
						<text class="action-item">⭐ {{ item.favoriteCount || 0 }} 收藏</text>
					</view>
				</view>
			</view>

			<!-- 帖列表为空兜底 -->
			<view class="empty-post" v-else>
				<text class="empty-txt">这个板块还没有帖子，快去发布第一条吐槽吧~</text>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			boardId: null,
			board: null,
			postList: []
		};
	},
	onLoad(options) {
		this.boardId = options.id;
		if (this.boardId) {
			this.loadBoardDetail();
			this.loadBoardPosts();
		}
	},
	methods: {
		// 加载板块元数据（名称、图标、帖子数等）
		async loadBoardDetail() {
			try {
				const res = await this.$request({
					url: `/board/detail?id=${this.boardId}`,
					method: 'GET'
				});
				if (res.code === 200) {
					this.board = res.data;
				}
			} catch (e) {
				uni.showToast({ title: '加载板块数据失败', icon: 'none' });
			}
		},
		// 加载该板块下审核通过的帖子列表
		async loadBoardPosts() {
			try {
				const res = await this.$request({
					url: `/post/byBoard?boardId=${this.boardId}`,
					method: 'GET'
				});
				if (res.code === 200) {
					this.postList = res.data;
				}
			} catch (e) {
				uni.showToast({ title: '加载帖子列表失败', icon: 'none' });
			}
		},
		// 跳转到帖子详情页
		goToPostDetail(postId) {
			uni.navigateTo({
				url: `/pages/detail/detail?id=${postId}`
			});
		},
		formatTime(timeStr) {
			if (!timeStr) return '';
			return timeStr.replace('T', ' ').substring(0, 16);
		}
	}
};
</script>

<style lang="scss">
page {
	background-color: #f7f8fa;
}

.container {
	padding: 30rpx;
}

/* 1. 板块头部信息卡片 */
.board-header-card {
	background: #ffffff;
	padding: 30rpx;
	border-radius: 24rpx;
	display: flex;
	align-items: center;
	margin-bottom: 30rpx;
	box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.02);

	.header-icon {
		width: 120rpx;
		height: 120rpx;
		border-radius: 50%;
		background-color: #eee;
		flex-shrink: 0;
	}

	.header-meta {
		margin-left: 24rpx;
		display: flex;
		flex-direction: column;

		.board-title {
			font-size: 34rpx;
			font-weight: bold;
			color: #111;
		}

		.board-desc {
			font-size: 24rpx;
			color: #666;
			margin-top: 8rpx;
			line-height: 1.4;
		}

		.board-count {
			font-size: 22rpx;
			color: #007aff;
			margin-top: 10rpx;
			font-weight: 500;
		}
	}
}

/* 2. 帖子列表 */
.post-section {
	.section-title {
		font-size: 30rpx;
		font-weight: bold;
		color: #333;
		margin-bottom: 20rpx;
		border-left: 6rpx solid #007aff;
		padding-left: 14rpx;
	}
}

.post-card {
	background: #ffffff;
	padding: 24rpx;
	border-radius: 20rpx;
	margin-bottom: 20rpx;
	box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.01);

	.user-row {
		display: flex;
		align-items: center;
		margin-bottom: 16rpx;

		.avatar {
			width: 64rpx;
			height: 64rpx;
			border-radius: 50%;
			background-color: #eee;
		}

		.user-meta {
			margin-left: 16rpx;
			display: flex;
			flex-direction: column;

			.username {
				font-size: 26rpx;
				font-weight: bold;
				color: #333;
			}

			.time {
				font-size: 20rpx;
				color: #999;
				margin-top: 2rpx;
			}
		}
	}

	.post-title {
		font-size: 30rpx;
		font-weight: bold;
		color: #222;
		display: block;
		margin-bottom: 10rpx;
	}

	.post-content {
		font-size: 26rpx;
		color: #555;
		line-height: 1.5;
		display: -webkit-box;
		-webkit-line-clamp: 3;
		-webkit-box-orient: vertical;
		overflow: hidden;
	}

	.post-footer {
		display: flex;
		gap: 30rpx;
		margin-top: 20rpx;
		padding-top: 16rpx;
		border-top: 1rpx solid #f8f8f8;

		.action-item {
			font-size: 22rpx;
			color: #888;
		}
	}
}

.empty-post {
	text-align: center;
	padding: 80rpx 0;
	.empty-txt {
		font-size: 26rpx;
		color: #bbb;
	}
}
</style>