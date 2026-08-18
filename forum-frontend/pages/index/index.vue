<template>
	<view class="index-container">
		<!-- 顶部搜索栏 -->
		<view class="search-bar-wrap">
			<view class="search-input-box">
				<text class="search-icon">🔍</text>
				<input 
					type="text" 
					v-model="searchKeyword" 
					placeholder="搜索吐槽、用户或板块..." 
					confirm-type="search"
					@confirm="handleSearch"
				/>
				<!-- 有文字时显示清空按钮 -->
				<text v-if="searchKeyword" class="clear-icon" @click="clearSearch">✕</text>
			</view>
			<view class="search-btn" @click="handleSearch">搜索</view>
		</view>

		<!-- ================= 情况 A：正常广场视图 ================= -->
		<block v-if="!isSearching">
			<!-- 顶部双轨制 Tab 切换栏 -->
			<view class="tab-header">
				<view 
					class="tab-item" 
					:class="{ active: currentTab === 0 }" 
					@click="switchTab(0)"
				>最新吐槽</view>
				<view 
					class="tab-item" 
					:class="{ active: currentTab === 1 }" 
					@click="switchTab(1)"
				>热门榜单</view>
			</view>

			<!-- 轨道 0：最新吐槽列表 -->
			<scroll-view v-if="currentTab === 0" scroll-y class="post-list-container">
				<view class="post-grid">
					<view class="post-card" v-for="item in postList" :key="item.id" @click="goToDetail(item.id)">
						<view class="post-header">
							<view class="user-info-box" @click.stop="goToUserSpace(item.userId)">
								<image class="avatar" :src="item.avatar || '/static/default-avatar.png'"></image>
								<view class="user-info">
									<text class="username">{{ item.username || item.showName }}</text>
									<text class="time">{{ item.formattedTime || '刚刚' }}</text>
								</view>
							</view>

							<!-- 右侧板块名称标签 -->
							<view class="board-tag" v-if="item.boardName" @click.stop="goToBoard(item.boardId)">
								<text class="tag-text"># {{ item.boardName }}</text>
							</view>
						</view>
						
						<view class="post-body">
							<!-- 1. 标题 -->
							<text class="post-title">{{ item.title }}</text>
							<!-- 2. 正文限制前两行 -->
							<text class="post-content">{{ item.content }}</text>
							
							<!-- 3. 仅仅显示第一张图片 -->
							<view class="post-media-single" v-if="item.images && item.images.length > 0">
								<image 
									class="post-image-cover" 
									:src="item.images[0]" 
									mode="aspectFill"
									@click.stop="previewImage(0, item.images)"
								></image>
							</view>
						</view>
					</view>
				</view>
				
				<view v-if="postList.length === 0" class="empty-tip">暂无最新吐槽记录~</view>
			</scroll-view>

			<!-- 轨道 1：Redis 热门排行榜 -->
			<scroll-view v-if="currentTab === 1" scroll-y class="hot-list-container">
				<view class="hot-grid">
					<view class="hot-item" v-for="(item, index) in hotList" :key="item.id" @click="goToDetail(item.id)">
						<view class="rank-badge" :class="'rank-' + (index + 1)">
							{{ index + 1 }}
						</view>
						<view class="hot-content-box">
							<text class="hot-title">{{ item.title }}</text>
							<text class="hot-preview">{{ item.content }}</text>
						</view>
						<view class="hot-score-box">
							<text class="fire-icon">🔥</text>
							<text class="score-num">{{ item.score || 0 }}</text>
						</view>
					</view>
				</view>
				
				<view v-if="hotList.length === 0" class="empty-tip">当前榜单空空如也，快去发帖顶起来！</view>
			</scroll-view>
		</block>

		<!-- ================= 情况 B：搜索结果视图 (触发搜索时) ================= -->
		<scroll-view v-else scroll-y class="post-list-container">
			<view class="search-result-tip">
				<text>“{{ searchKeyword }}” 的搜索结果</text>
				<text class="back-link" @click="clearSearch">返回广场</text>
			</view>

			<!-- 搜索卡片列表 -->
			<view class="post-grid">
				<view class="post-card" v-for="item in searchResults.posts" :key="item.id" @click="goToDetail(item.id)">
					<view class="post-header">
						<view class="user-info-box" @click.stop="goToUserSpace(item.userId)">
							<image class="avatar" :src="item.avatar || '/static/default-avatar.png'"></image>
							<view class="user-info">
								<text class="username">{{ item.username || item.showName }}</text>
								<text class="time">{{ item.formattedTime || '刚刚' }}</text>
							</view>
						</view>

						<view class="board-tag" v-if="item.boardName" @click.stop="goToBoard(item.boardId)">
							<text class="tag-text"># {{ item.boardName }}</text>
						</view>
					</view>

					<view class="post-body">
						<!-- 1. 标题 -->
						<text class="post-title">{{ item.title }}</text>
						<!-- 2. 正文限制前两行 -->
						<text class="post-content">{{ item.content }}</text>
						
						<!-- 3. 仅仅显示第一张图片 -->
						<view class="post-media-single" v-if="item.images && item.images.length > 0">
							<image 
								class="post-image-cover" 
								:src="item.images[0]" 
								mode="aspectFill"
								@click.stop="previewImage(0, item.images)"
							></image>
						</view>
					</view>
				</view>
			</view>
			
			<view v-if="searchResults.posts.length === 0" class="empty-tip">没有找到相关的吐槽记录~</view>
		</scroll-view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			currentTab: 0, 
			postList: [],  
			hotList: [],
			searchKeyword: '',      
			isSearching: false,     
			searchResults: {
				posts: [],
				users: [],
				boards: []
			}
		};
	},
	onShow() {
		if (!this.isSearching) {
			this.refreshCurrentData();
		}
	},
	methods: {
		refreshCurrentData() {
			if (this.currentTab === 0) {
				this.fetchPostList();
			} else {
				this.fetchHotRankings();
			}
		},
		switchTab(index) {
			this.currentTab = index;
			this.refreshCurrentData();
		},
		goToUserSpace(userId) {
			if (!userId) return;
			uni.navigateTo({
				url: `/pages/user/space?userId=${userId}`
			});
		},
		goToBoard(boardId) {
			if (boardId) {
				uni.navigateTo({
					url: `/pages/board/detail?id=${boardId}`
				});
			}
		},
		handleSearch() {
			if (!this.searchKeyword.trim()) {
				return uni.showToast({ title: '请输入搜索关键词', icon: 'none' });
			}
			
			uni.navigateTo({
				url: `/pages/search/search?keyword=${encodeURIComponent(this.searchKeyword.trim())}`
			});
		},
		clearSearch() {
			this.searchKeyword = '';
			this.isSearching = false;
			this.searchResults.posts = [];
			this.refreshCurrentData();
		},
		async fetchPostList() {
			try {
				const res = await this.$request({
					url: '/post/list',
					method: 'GET'
				});
				if (res.code === 200) {
					this.postList = (res.data || []).map(item => {
						return {
							...item,
							showName: item.username || ('匿名用户_' + item.userId),
							formattedTime: item.createTime ? item.createTime.replace('T', ' ').substring(0, 16) : '刚刚',
							images: this.parseImages(item.mediaUrls)
						}
					});
				}
			} catch (err) {
				console.error('拉取最新帖子失败:', err);
			}
		},
		async fetchHotRankings() {
			try {
				uni.showLoading({ title: '正在刷新热搜榜...' });
				const res = await this.$request({
					url: '/post/hot', 
					method: 'GET'
				});
				uni.hideLoading();
				if (res.code === 200) {
					this.hotList = res.data;
				}
			} catch (err) {
				uni.hideLoading();
				console.error('拉取 Redis 排行榜失败:', err);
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
			uni.previewImage({
				current: currentIdx,
				urls: imgArray
			});
		},
		goToDetail(postId) {
			uni.navigateTo({
				url: `/pages/detail/detail?id=${postId}`
			});
		}
	}
}
</script>

<style lang="scss">
page {
	background-color: #f4f6fa;
}

.index-container {
	background-color: #f4f6fa;
	min-height: 100vh;
	padding: 20rpx;
	box-sizing: border-box;
	width: 100%;
}

.search-bar-wrap {
	display: flex;
	align-items: center;
	padding: 16rpx 20rpx;
	background-color: #ffffff;
	gap: 16rpx;
	margin-bottom: 16rpx;
	border-radius: 16rpx;
	box-shadow: 0 2px 6px rgba(0, 0, 0, 0.02);
	
	.search-input-box {
		flex: 1;
		height: 76rpx;
		background-color: #f1f3f7;
		border-radius: 38rpx;
		display: flex;
		align-items: center;
		padding: 0 24rpx;
		position: relative;
		
		.search-icon {
			font-size: 28rpx;
			color: #999999;
			margin-right: 12rpx;
		}
		
		input {
			flex: 1;
			font-size: 28rpx;
			color: #333333;
		}
		
		.clear-icon {
			font-size: 32rpx;
			color: #bbb;
			padding: 10rpx;
			z-index: 10;
		}
	}
	
	.search-btn {
		font-size: 28rpx;
		color: #007aff;
		font-weight: bold;
		padding: 10rpx 14rpx;
		white-space: nowrap;
		cursor: pointer;
	}
}

.tab-header {
	position: sticky;
	top: 0;
	height: 90rpx;
	background-color: #ffffff;
	display: flex;
	z-index: 100;
	box-shadow: 0 2px 10px rgba(0,0,0,0.05);
	margin-bottom: 20rpx;
	border-radius: 12rpx;
	
	.tab-item {
		flex: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		color: #666;
		font-weight: 500;
		position: relative;
		transition: all 0.2s;
		cursor: pointer;
		
		&.active {
			color: #007aff;
			font-weight: bold;
			font-size: 32rpx;
			
			&::after {
				content: '';
				position: absolute;
				bottom: 0;
				width: 60rpx;
				height: 6rpx;
				background-color: #007aff;
				border-radius: 3rpx;
			}
		}
	}
}

.post-grid {
	display: flex;
	flex-direction: column;
	gap: 20rpx;
}

.post-card {
	background-color: #ffffff;
	border-radius: 20rpx;
	padding: 30rpx;
	box-shadow: 0 2px 8px rgba(0,0,0,0.02);
	cursor: pointer;
	transition: transform 0.2s, box-shadow 0.2s;

	/* 1. 头部区域：左侧头像信息 + 右侧板块标签 */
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
	} /* .post-header 闭合 */
	
	/* 2. 内容区域 */
	.post-body { 
		.post-title { 
			font-size: 32rpx; 
			font-weight: bold; 
			color: #111; 
			display: block; 
			margin-bottom: 10rpx; 
		} 
		
		.post-content { 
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
			
			.post-image-cover { 
				width: 100%; 
				height: 360rpx; 
				border-radius: 12rpx; 
				background-color: #f0f0f0; 
			}
		}
	} /* .post-body 闭合 */
} /* .post-card 闭合 */

.hot-grid {
	display: flex;
	flex-direction: column;
	gap: 16rpx;
}

.hot-item {
	display: flex;
	align-items: center;
	background-color: #ffffff;
	padding: 30rpx 24rpx;
	border-radius: 16rpx;
	box-shadow: 0 2px 6px rgba(0,0,0,0.01);
	cursor: pointer;
	
	.rank-badge {
		width: 50rpx;
		height: 50rpx;
		border-radius: 8rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-weight: bold;
		font-size: 28rpx;
		color: #888;
		background-color: #f0f0f2;
		margin-right: 24rpx;
		flex-shrink: 0;
		
		&.rank-1 { background-color: #ff4d4f; color: #fff; }
		&.rank-2 { background-color: #ff7a45; color: #fff; }
		&.rank-3 { background-color: #ffa940; color: #fff; }
	}
	
	.hot-content-box {
		flex: 1;
		min-width: 0;
		
		.hot-title { font-size: 30rpx; font-weight: bold; color: #222; display: block; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
		.hot-preview { font-size: 24rpx; color: #777; display: block; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-top: 6rpx; }
	}
	
	.hot-score-box {
		display: flex;
		flex-direction: column;
		align-items: center;
		margin-left: 20rpx;
		flex-shrink: 0;
		
		.fire-icon { font-size: 28rpx; }
		.score-num { font-size: 22rpx; color: #999; margin-top: 4rpx; font-weight: 500; }
	}
}

.empty-tip {
	text-align: center;
	padding: 100rpx 0;
	color: #bbb;
	font-size: 26rpx;
}

.search-result-tip {
	display: flex;
	justify-content: space-between;
	align-items: center;
	padding: 10rpx 20rpx 24rpx 20rpx;
	font-size: 26rpx;
	color: #666666;
	
	.back-link {
		color: #007aff;
		font-weight: bold;
		cursor: pointer;
	}
}

@media screen and (min-width: 768px) {
	.index-container {
		max-width: 1000px;
		margin: 0 auto;
		padding: 30px 20px;
	}

	.search-bar-wrap {
		border-radius: 20px;
		padding: 12px 20px;
		margin-bottom: 24px;

		.search-input-box {
			height: 44px;
		}
	}

	.tab-header {
		border-radius: 16px;
		height: 52px;
		margin-bottom: 24px;
		
		.tab-item {
			font-size: 16px;
			&.active {
				font-size: 17px;
			}
		}
	}

	.post-grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 20px;
	}

	.post-card {
		margin-bottom: 0;
		&:hover {
			transform: translateY(-4px);
			box-shadow: 0 8px 20px rgba(0,0,0,0.06);
		}
	}

	.hot-grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: 16px;
	}

	.hot-item {
		&:hover {
			background-color: #fbfbfc;
			transform: translateY(-2px);
		}
	}
}
</style>