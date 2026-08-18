<template>
	<view class="container">
		<!-- 用户列表 -->
		<view class="user-list" v-if="userList.length > 0">
			<view class="user-card" @click="goToSpace(item.id)" v-for="item in userList" :key="item.id">
				<image 
					class="avatar" 
					:src="item.avatar || '/static/default-avatar.png'" 
					mode="aspectFill"
				></image>
				
				<view class="info-box">
					<text class="username" @click.stop="goToSpace(item.id)">{{ item.username }}</text>
					<text class="uid">UID: {{ item.uid || '暂无UID' }}</text>
				</view>

				<!-- 💡 关注状态按钮：动态样式绑定与文案获取 -->
				<button 
					class="action-btn" 
					:class="{ 'followed': item.isFollowed }" 
					@click.stop="toggleFollow(item)"
				>
					{{ getFollowText(item) }}
				</button>
			</view>
		</view>

		<!-- 空状态 -->
		<view class="empty-box" v-else>
			<text class="empty-txt">暂无关注的人，去论坛逛逛吧~</text>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			userList: []
		};
	},
	onShow() {
		this.fetchFollowingList();
	},
	methods: {
		// 获取我关注的人列表
		async fetchFollowingList() {
			try {
				const res = await this.$request({
					url: '/user/follow/followingList',
					method: 'GET'
				});
				if (res.code === 200) {
					// 默认关注列表里的用户均为已关注 (isFollowed = true)
					this.userList = (res.data || []).map(item => ({
						...item,
						isFollowed: true
					}));
				}
			} catch (e) {
				uni.showToast({ title: '加载失败', icon: 'none' });
			}
		},

		// 计算按钮显示文本
		getFollowText(item) {
			if (!item.isFollowed) {
				return '+ 关注';
			}
			if (item.isMutual || item.isFollowingMe) {
				return '互相关注';
			}
			return '已关注';
		},

		// 取消关注 / 重新关注
		async toggleFollow(item) {
			try {
				const res = await this.$request({
					url: `/user/follow/toggle?followUserId=${item.id}`,
					method: 'POST'
				});

				if (res.code === 200) {
					item.isFollowed = !!res.data; // 更新状态 true / false
					uni.showToast({
						title: item.isFollowed ? '已重新关注' : '已取消关注',
						icon: 'none'
					});
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (err) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},
		
		goToSpace(userId) {
			if (!userId) return;
			uni.navigateTo({
				url: `/pages/user/space?userId=${userId}`
			});
		}
	}
};
</script>

<style lang="scss">
page { background-color: #f7f8fa; }
.container { padding: 20rpx 30rpx; }

.user-list {
	.user-card {
		background-color: #ffffff;
		border-radius: 20rpx;
		padding: 24rpx 30rpx;
		margin-bottom: 20rpx;
		display: flex;
		align-items: center;
		box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.02);

		.avatar {
			width: 96rpx;
			height: 96rpx;
			border-radius: 50%;
			background-color: #eee;
			margin-right: 24rpx;
			flex-shrink: 0;
		}

		.info-box {
			flex: 1;
			display: flex;
			flex-direction: column;

			.username {
				font-size: 30rpx;
				font-weight: bold;
				color: #222222;
			}

			.uid {
				font-size: 22rpx;
				color: #999999;
				margin-top: 8rpx;
			}
		}

		/* 按钮样式：默认蓝色表示未关注，带 followed 样式为灰色表示已关注/互相关注 */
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

			&::after { border: none; }

			&.followed {
				background-color: #f0f2f5;
				color: #888888;
			}

			&:active { opacity: 0.8; }
		}
	}
}

.empty-box {
	text-align: center;
	padding-top: 150rpx;
	.empty-txt { font-size: 26rpx; color: #bbbbbb; }
}
</style>