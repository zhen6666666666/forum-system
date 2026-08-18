<template>
	<view class="search-container">
		<!-- 1. 顶部搜索输入栏 -->
		<view class="search-header">
			<view class="input-box">
				<text class="search-icon">🔍</text>
				<input 
					type="text" 
					v-model="keyword" 
					placeholder="搜索吐槽、用户或板块..." 
					confirm-type="search"
					@confirm="handleSearch"
				/>
				<text v-if="keyword" class="clear-icon" @click="clearKeyword">✕</text>
			</view>
			<view class="search-btn" @click="handleSearch">搜索</view>
		</view>

		<!-- 2. 三轨分类 Tab 导航栏 -->
		<view class="tab-header">
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 0 }" 
				@click="switchTab(0)"
			>
				帖子 <text class="count-badge" v-if="results.posts.length">({{ results.posts.length }})</text>
			</view>
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 1 }" 
				@click="switchTab(1)"
			>
				用户 <text class="count-badge" v-if="results.users.length">({{ results.users.length }})</text>
			</view>
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 2 }" 
				@click="switchTab(2)"
			>
				板块 <text class="count-badge" v-if="results.boards.length">({{ results.boards.length }})</text>
			</view>
		</view>

		<!-- 3. 搜索结果列表内容区 -->
		<view class="search-content">
			<!-- ================= Tab 0：帖子搜索结果 ================= -->
			<view v-if="currentTab === 0" class="tab-panel">
				<view class="post-card" v-for="item in results.posts" :key="item.id" @click="goToDetail(item.id)">
				    <view class="post-header">
				        <view class="user-info-box" @click.stop="goToUserSpace(item.userId)">
				            <image class="avatar" :src="item.avatar || '/static/default-avatar.png'" mode="aspectFill"></image>
				            <view class="user-info">
				                <text class="username">{{ item.username || item.showName }}</text>
				                <text class="time">{{ item.formattedTime }}</text>
				            </view>
				        </view>
				        <view class="board-tag" v-if="item.boardName" @click.stop="goToBoard(item.boardId)">
				            <text class="tag-text"># {{ item.boardName }}</text>
				        </view>
				    </view>

					<view class="post-body">
						<!-- 1. 题目 -->
						<text class="post-title">{{ item.title }}</text>
						<!-- 💡 2. 正文限制前 2 行 -->
						<text class="post-content-clamp">{{ item.content }}</text>
						
						<!-- 💡 3. 仅仅显示第一张图片 -->
						<view class="post-media-single" v-if="item.images && item.images.length > 0">
							<image 
								class="cover-image" 
								:src="item.images[0]" 
								mode="aspectFill"
								@click.stop="previewImage(0, item.images)"
							></image>
						</view>
					</view>
				</view>

				<view v-if="results.posts.length === 0 && !loading" class="empty-box">
					<text class="empty-txt">未找到相关的帖子记录~</text>
				</view>
			</view>

			<!-- ================= Tab 1：用户搜索结果 ================= -->
			<view v-if="currentTab === 1" class="tab-panel">
			    <view class="user-item" v-for="user in results.users" :key="user.id">
			        <image class="user-avatar" :src="user.avatar || '/static/default-avatar.png'" mode="aspectFill" @click="goToUserSpace(user.id)"></image>
			        
			        <view class="user-main" @click="goToUserSpace(user.id)">
			            <text class="user-name">{{ user.username }}</text>
						<text class="user-uid" v-if="user.displayUid">UID: {{ user.displayUid }}</text>
			            <text class="user-desc">{{ user.displayBio || '这个吐槽星人很懒，什么都没写~' }}</text>
			        </view>

					<!-- 关注/已关注/回关/互相关注 按钮 -->
					<button 
						v-if="!isSelf(user.id)"
						class="action-btn" 
						:class="{ 'followed': user.isFollowed || user.isMutual }" 
						@click.stop="toggleFollow(user)"
					>
						{{ getFollowText(user) }}
					</button>
					<text v-else class="self-tag">你自己</text>
			    </view>

				<view v-if="results.users.length === 0 && !loading" class="empty-box">
					<text class="empty-txt">未找到相关用户~</text>
				</view>
			</view>

			<!-- ================= Tab 2：板块搜索结果 ================= -->
			<view v-if="currentTab === 2" class="tab-panel">
				<view class="board-item" v-for="board in results.boards" :key="board.id" @click="goToBoard(board.id)">
					<image class="board-icon" :src="board.icon || 'https://cdn-icons-png.flaticon.com/512/3898/3898182.png'" mode="aspectFill"></image>
					<view class="board-main">
						<text class="board-name">{{ board.name }}</text>
						<text class="board-desc">{{ board.description || '暂无板块简介' }}</text>
					</view>
					<view class="board-right">
						<text class="post-count">🔥 {{ board.postCount || 0 }} 篇帖子</text>
					</view>
				</view>

				<view v-if="results.boards.length === 0 && !loading" class="empty-box">
					<text class="empty-txt">未找到相关板块~</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			keyword: '',
			currentTab: 0, // 0: 帖子, 1: 用户, 2: 板块
			loading: false,
			results: {
				posts: [],
				users: [],
				boards: []
			}
		};
	},
	onLoad(options) {
		if (options.keyword) {
			this.keyword = decodeURIComponent(options.keyword);
			this.doSearch();
		}
	},
	methods: {
		switchTab(index) {
			this.currentTab = index;
		},
		clearKeyword() {
			this.keyword = '';
		},
		handleSearch() {
			if (!this.keyword.trim()) {
				return uni.showToast({ title: '请输入搜索内容', icon: 'none' });
			}
			this.doSearch();
		},
		async doSearch() {
			this.loading = true;
			uni.showLoading({ title: '正在搜索...' });
			try {
				const res = await this.$request({
					url: '/search/global',
					method: 'GET',
					data: { keyword: this.keyword.trim() }
				});

				if (res.code === 200 && res.data) {
					// 1. 洗净帖子数据
					const rawPosts = res.data.posts || [];
					this.results.posts = rawPosts.map(item => ({
						...item,
						showName: item.username || ('匿名用户_' + item.userId),
						formattedTime: item.createTime ? item.createTime.replace('T', ' ').substring(0, 16) : '刚刚',
						images: this.parseImages(item.mediaUrls)
					}));

					// 2. 深度清洗用户数据
					const rawUsers = res.data.users || [];
					this.results.users = rawUsers.map(u => {
						return {
							...u,
							id: u.id || u.userId,
							displayUid: u.uid || u.userUid || u.userCode || u.account || u.code || '',
							displayBio: u.bio || u.signature || u.intro || u.remark || u.personalSignature || u.description || u.content || ''
						};
					});

					// 3. 赋予板块列表
					this.results.boards = res.data.boards || [];
				}
			} catch (e) {
				uni.showToast({ title: '搜索失败', icon: 'none' });
			} finally {
				this.loading = false;
				uni.hideLoading();
			}
		},
		parseImages(mediaUrls) {
			if (!mediaUrls) return [];
			try {
				if (mediaUrls.startsWith('[')) return JSON.parse(mediaUrls);
				return mediaUrls.split(',').filter(url => url.trim() !== '');
			} catch (e) {
				return [];
			}
		},
		previewImage(currentIdx, imgArray) {
			uni.previewImage({ current: currentIdx, urls: imgArray });
		},
		goToDetail(postId) {
			uni.navigateTo({ url: `/pages/detail/detail?id=${postId}` });
		},
		goToBoard(boardId) {
			if (boardId) {
				uni.navigateTo({ url: `/pages/board/detail?id=${boardId}` });
			}
		},
		goToUserSpace(userId) {
		    if (!userId) return;
		    uni.navigateTo({
		        url: `/pages/user/space?userId=${userId}`
		    });
		},
		isSelf(userId) {
			const info = uni.getStorageSync('userInfo') || {};
			const currentUserId = info.user?.id || info.id || info.userId;
			return String(userId) === String(currentUserId);
		},
		getFollowText(user) {
			if (user.isMutual || (user.isFollowed && user.isFollowingMe)) {
				return '互相关注';
			} else if (user.isFollowed) {
				return '已关注';
			} else if (user.isFollowingMe) {
				return '回关';
			} else {
				return '+ 关注';
			}
		},
		async toggleFollow(user) {
			try {
				const res = await this.$request({
					url: `/user/follow/toggle?followUserId=${user.id}`,
					method: 'POST'
				});

				if (res.code === 200) {
					user.isFollowed = res.data;
					if (user.isFollowed && user.isFollowingMe) {
						user.isMutual = true;
					} else {
						user.isMutual = false;
					}
					uni.showToast({
						title: user.isFollowed ? '关注成功 🎉' : '已取消关注',
						icon: 'none'
					});
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (err) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		}
	}
};
</script>

<style lang="scss">
page {
	background-color: #f4f6fa;
}

.search-container {
	padding: 20rpx;
}

/* 1. 顶部搜索框 */
.search-header {
	display: flex;
	align-items: center;
	padding: 12rpx 20rpx;
	background-color: #ffffff;
	border-radius: 16rpx;
	gap: 16rpx;
	margin-bottom: 20rpx;
	box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.02);

	.input-box {
		flex: 1;
		height: 72rpx;
		background-color: #f1f3f7;
		border-radius: 36rpx;
		display: flex;
		align-items: center;
		padding: 0 24rpx;

		.search-icon {
			font-size: 28rpx;
			color: #999;
			margin-right: 12rpx;
		}

		input {
			flex: 1;
			font-size: 28rpx;
			color: #333;
		}

		.clear-icon {
			font-size: 28rpx;
			color: #bbb;
			padding: 10rpx;
		}
	}

	.search-btn {
		font-size: 28rpx;
		color: #007aff;
		font-weight: bold;
		padding: 10rpx;
	}
}

/* 2. 3-Tab 导航 */
.tab-header {
	display: flex;
	background: #ffffff;
	border-radius: 16rpx;
	height: 88rpx;
	margin-bottom: 20rpx;
	box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.02);

	.tab-item {
		flex: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 28rpx;
		color: #666;
		font-weight: 500;
		position: relative;

		.count-badge {
			font-size: 22rpx;
			margin-left: 6rpx;
			color: #999;
		}

		&.active {
			color: #007aff;
			font-weight: bold;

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

/* 3. 帖子卡片样式（核心重构） */
.post-card {
	background-color: #ffffff;
	border-radius: 20rpx;
	padding: 30rpx;
	margin-bottom: 20rpx;

	.post-header {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 20rpx;

		.user-info-box {
			display: flex;
			align-items: center;
			flex: 1;
			min-width: 0;

			.avatar { 
				width: 80rpx; 
				height: 80rpx; 
				border-radius: 40rpx; 
				background-color: #eee; 
				flex-shrink: 0;
			}

			/* 改用 block 块级换行，防止 flex 错位 */
			.user-info {
				display: block;
				margin-left: 20rpx;
				flex: 1;
				min-width: 0;

				.username { 
					display: block;
					font-size: 28rpx; 
					font-weight: bold; 
					color: #333; 
					line-height: 1.3;
					white-space: nowrap;
					overflow: hidden;
					text-overflow: ellipsis;
				}

				.time { 
					display: block;
					font-size: 22rpx; 
					color: #999; 
					margin-top: 6rpx; 
					line-height: 1.2;
				}
			}
		}

		.board-tag {
			background-color: #e6f7ff;
			border: 1rpx solid #91caff;
			padding: 6rpx 18rpx;
			border-radius: 24rpx;
			flex-shrink: 0;
			margin-left: 16rpx;

			.tag-text { 
				font-size: 22rpx; 
				color: #1677ff; 
				font-weight: 500; 
			}
		}
	}

	.post-body {
		.post-title { 
			font-size: 32rpx; 
			font-weight: bold; 
			color: #111; 
			margin-bottom: 10rpx; 
			display: block; 
		}
		
		.post-content-clamp { 
			font-size: 28rpx; 
			color: #444; 
			line-height: 1.5; 
			display: -webkit-box;
			-webkit-box-orient: vertical;
			-webkit-line-clamp: 2;
			overflow: hidden;
			text-overflow: ellipsis;
			word-break: break-all;
		}

		.post-media-single {
			margin-top: 20rpx;
			.cover-image { 
				width: 100%; 
				height: 360rpx; 
				border-radius: 12rpx; 
				background-color: #f0f0f0;
			}
		}
	}
}

/* 4. 用户列表卡片 */
.user-item {
	display: flex;
	align-items: center;
	background: #ffffff;
	padding: 24rpx 30rpx;
	border-radius: 20rpx;
	margin-bottom: 16rpx;
	box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.02);

	.user-avatar {
		width: 90rpx;
		height: 90rpx;
		border-radius: 50%;
		background-color: #eee;
		margin-right: 24rpx;
		flex-shrink: 0;
	}

	.user-main {
		flex: 1;
		display: flex;
		flex-direction: column;
		min-width: 0;

		.user-name {
			font-size: 30rpx;
			font-weight: bold;
			color: #222;
		}

		.user-uid {
			font-size: 22rpx;
			color: #999;
			margin-top: 4rpx;
		}

		.user-desc {
			font-size: 24rpx;
			color: #666;
			margin-top: 6rpx;
			white-space: nowrap;
			overflow: hidden;
			text-overflow: ellipsis;
		}
	}

	.action-btn {
		height: 56rpx;
		line-height: 56rpx;
		padding: 0 28rpx;
		font-size: 24rpx;
		font-weight: bold;
		border-radius: 28rpx;
		background-color: #007aff;
		color: #ffffff;
		border: none;
		margin: 0;
		flex-shrink: 0;
		margin-left: 20rpx;

		&::after { border: none; }

		&.followed {
			background-color: #f0f2f5;
			color: #888888;
		}

		&:active { opacity: 0.8; }
	}

	.self-tag {
		font-size: 22rpx;
		color: #bbb;
		background-color: #f5f5f5;
		padding: 6rpx 16rpx;
		border-radius: 12rpx;
		flex-shrink: 0;
		margin-left: 20rpx;
	}
}

/* 5. 板块列表卡片 */
.board-item {
	display: flex;
	align-items: center;
	background: #ffffff;
	padding: 24rpx 30rpx;
	border-radius: 20rpx;
	margin-bottom: 16rpx;

	.board-icon {
		width: 84rpx;
		height: 84rpx;
		border-radius: 20rpx;
		background: #eee;
		margin-right: 24rpx;
	}

	.board-main {
		flex: 1;
		display: flex;
		flex-direction: column;

		.board-name {
			font-size: 30rpx;
			font-weight: bold;
			color: #222;
		}

		.board-desc {
			font-size: 24rpx;
			color: #888;
			margin-top: 6rpx;
		}
	}

	.board-right {
		.post-count {
			font-size: 22rpx;
			color: #007aff;
			background: #e6f7ff;
			padding: 6rpx 16rpx;
			border-radius: 20rpx;
		}
	}
}

.empty-box {
	text-align: center;
	padding: 100rpx 0;
	.empty-txt {
		font-size: 26rpx;
		color: #bbb;
	}
}
</style>