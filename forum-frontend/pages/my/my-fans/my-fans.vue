<template>
	<view class="container">
		<!-- 粉丝列表 -->
		<view class="user-list" v-if="userList.length > 0">
			<view class="user-card" @click="goToSpace(item.id)" v-for="item in userList" :key="item.id">
				<image 
					class="avatar" 
					:src="item.avatar || '/static/default-avatar.png'" 
					mode="aspectFill"
				></image>
				
				<view class="info-box">
					<text class="username" @click="goToSpace(item.id)">{{ item.username }}</text>
					<text class="uid">UID: {{ item.uid || '暂无UID' }}</text>
				</view>

				<!-- 判断显示【已关注】还是【+ 回关】 -->
				<button 
					class="action-btn" 
					:class="{ 'followed': item.isFollowed }" 
					@click="toggleFollow(item)"
				>
					{{ item.isFollowed ? '互相关注' : '+ 回关' }}
				</button>
			</view>
		</view>

		<!-- 空状态 -->
		<view class="empty-box" v-else>
			<text class="empty-txt">还没有粉丝关注你哦~</text>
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
		this.fetchFollowersList();
	},
	methods: {
		// 获取粉丝列表
		async fetchFollowersList() {
			try {
				const res = await this.$request({
					url: '/user/follow/followersList',
					method: 'GET'
				});
				if (res.code === 200) {
					this.userList = res.data || [];
				}
			} catch (e) {
				uni.showToast({ title: '加载失败', icon: 'none' });
			}
		},

		// 回关 / 取消关注
		async toggleFollow(item) {
			try {
				const res = await this.$request({
					url: `/user/follow/toggle?followUserId=${item.id}`,
					method: 'POST'
				});

				if (res.code === 200) {
					item.isFollowed = res.data; // 实时切状态
					uni.showToast({
						title: item.isFollowed ? '关注成功 🎉' : '已取消关注',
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
			cursor: pointer; /* 鼠标悬停时显示小手（网页端友好） */
		}

		.info-box {
			flex: 1;
			display: flex;
			flex-direction: column;

			.username {
				font-size: 30rpx;
				font-weight: bold;
				color: #222222;
				cursor: pointer;
				
				&:active {
					opacity: 0.7;
				}
			}

			.uid {
				font-size: 22rpx;
				color: #999999;
				margin-top: 8rpx;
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