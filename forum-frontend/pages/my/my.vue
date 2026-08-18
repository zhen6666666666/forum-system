<template>
	<view class="my-container">
		<!-- 1. 用户信息卡片区 -->
		<view class="user-card" @click="handleUserCardClick">
			<image class="avatar" :src="(isLoggedIn && userInfo.avatar) ? userInfo.avatar : '/static/default-avatar.png'" mode="aspectFill"></image>
			
			<view class="user-info">
				<block v-if="isLoggedIn">
					<text class="nickname">{{ userInfo.username || '用户' }}</text>
					<view class="uid-text">UID: {{ userInfo.uid || '获取中...' }}</view>
				</block>
			
				<block v-else>
					<text class="nickname">去登录</text>
					<text class="sub-text">登录解锁更多精彩功能</text>
				</block>
			</view>
			
			<text class="arrow">›</text>
		</view>

		<!-- 2. 功能菜单矩阵 -->
		<view class="menu-group">
			<view class="menu-item" @click="navTo('my-posts')">
				<view class="left-box">
					<view class="icon-wrap post-bg">📝</view>
					<text class="label">我的发布</text>
				</view>
				<text class="arrow">›</text>
			</view>
			<view class="menu-item" @click="navTo('my-likes')">
				<view class="left-box">
					<view class="icon-wrap like-bg">❤️</view>
					<text class="label">我的点赞</text>
				</view>
				<text class="arrow">›</text>
			</view>
			<view class="menu-item" @click="navTo('my-favorites')">
				<view class="left-box">
					<view class="icon-wrap fav-bg">⭐</view>
					<text class="label">我的收藏</text>
				</view>
				<text class="arrow">›</text>
			</view>
			<view class="menu-item" @click="navTo('my-history')">
				<view class="left-box">
					<view class="icon-wrap history-bg">🕒</view>
					<text class="label">浏览历史</text>
				</view>
				<text class="arrow">›</text>
			</view>
		</view>

		<view class="menu-group">
			<view class="menu-item" @click="navTo('my-friends')">
		        <view class="left-box">
		            <view class="icon-wrap friend-bg">👫</view>
		            <text class="label">我的好友</text>
		        </view>
		        <text class="arrow">›</text>
		    </view>
			<view class="menu-item" @click="navTo('my-follows')">
				<view class="left-box">
					<view class="icon-wrap follow-bg">🤝</view>
					<text class="label">我的关注</text>
				</view>
				<text class="arrow">›</text>
			</view>
			<view class="menu-item" @click="navTo('my-fans')">
				<view class="left-box">
					<view class="icon-wrap fans-bg">👥</view>
					<text class="label">我的粉丝</text>
				</view>
				<text class="arrow">›</text>
			</view>
		</view>
		
		<!-- 仅管理员可见的审核菜单 -->
		<view class="menu-group" v-if="isAdmin">
			<view class="menu-item" @click="goToAuditPage">
				<view class="left-box">
					<view class="icon-wrap audit-bg">🛡️</view>
					<text class="label">我的审核</text>
				</view>
				<text class="arrow">›</text>
			</view>
			
			<view class="menu-item" @click="goToReportManagePage">
		        <view class="left-box">
		            <view class="icon-wrap report-bg">🚨</view>
		            <text class="label">举报受理</text>
		        </view>
		        <text class="arrow">›</text>
		    </view>
			
			<view class="menu-item" @click="goToUserManagePage">
				<view class="left-box">
					<view class="icon-wrap user-manage-bg">👑</view>
					<text class="label">用户管理</text>
				</view>
				<text class="arrow">›</text>
			</view>
		</view>

		<view class="menu-group">
			<view class="menu-item" @click="navTo('settings')">
				<view class="left-box">
					<view class="icon-wrap setting-bg">⚙️</view>
					<text class="label">系统设置</text>
				</view>
				<text class="arrow">›</text>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		const token = uni.getStorageSync('token');
		const localUser = uni.getStorageSync('userInfo') || {};
		return {
			isLoggedIn: !!token, 
			userInfo: {
				id: localUser.id || null,
				username: localUser.username || '',
				uid: localUser.uid || '',
				avatar: localUser.avatar || ''
			},
			isAdmin: false
		};
	},
	async onShow() {
		this.checkLoginStatus();
		if (this.isLoggedIn) {
			this.checkAdmin();
			// 异步拉取最新数据刷新界面
			await this.loadFreshUserInfo();
		} else {
			this.isAdmin = false;
			this.userInfo = { id: null, username: '', uid: '', avatar: '' };
		}
	},
	methods: {
		// 校验当前登录状态
		checkLoginStatus() {
			const token = uni.getStorageSync('token');
			this.isLoggedIn = !!token;
		},
		// 顶部个人卡片点击事件
		handleUserCardClick() {
			if (!this.isLoggedIn) {
				// 未登录跳转登录页
				uni.navigateTo({
					url: '/pages/login/login'
				});
			} else {
				// 已登录进入个人空间
				this.goToMySpace();
			}
		},
		goToMySpace() {
			const myId = this.userInfo.id || this.userInfo.userId || (uni.getStorageSync('userInfo') || {}).id;
			if (myId) {
				uni.navigateTo({
					url: `/pages/user/space?userId=${myId}`
				});
			} else {
				uni.showToast({ title: '尚未获取到个人信息，请重试', icon: 'none' });
			}
		},
		async loadFreshUserInfo() {
		    try {
		        const res = await this.$request({
		            url: '/user/info',
		            method: 'GET'
		        });
		        if (res.code === 200 && res.data) {
		            this.userInfo = res.data;
		            uni.setStorageSync('userInfo', res.data);
		        } else {
		            this.readCacheFallback();
		        }
		    } catch (e) {
		        this.readCacheFallback();
		    } finally {
		        this.checkAdmin();
		    }
		},
		readCacheFallback() {
			const localUser = uni.getStorageSync('userInfo');
			if (localUser) {
				this.userInfo = localUser;
			}
		},
		navTo(target) {
			if (!this.isLoggedIn) {
				uni.showToast({
					title: '请先登录',
					icon: 'none',
					duration: 1500
				});
				setTimeout(() => {
					uni.navigateTo({
						url: '/pages/login/login'
					});
				}, 800);
				return;
			}
			uni.navigateTo({
				url: `/pages/my/${target}/${target}`
			});
		},
		checkAdmin() {
		    const rawData = (this.userInfo && (this.userInfo.role !== undefined || this.userInfo.id)) 
		        ? this.userInfo 
		        : (uni.getStorageSync('userInfo') || uni.getStorageSync('user') || {});
		    
		    const user = rawData.user || rawData;
		    const role = user ? user.role : null;
		    
		    this.isAdmin = (String(role) === '1' || String(role).toUpperCase() === 'ADMIN');
		},
		goToAuditPage() {
			if (!this.isLoggedIn) {
				uni.showToast({ title: '请先登录', icon: 'none' });
				setTimeout(() => {
					uni.navigateTo({ url: '/pages/login/login' });
				}, 800);
				return;
			}
			uni.navigateTo({
				url: '/pages/audit/audit'
			});
		},
		goToUserManagePage() {
			if (!this.isLoggedIn) {
				uni.showToast({ title: '请先登录', icon: 'none' });
				setTimeout(() => {
					uni.navigateTo({ url: '/pages/login/login' });
				}, 800);
				return;
			}
			uni.navigateTo({
				url: '/pages/admin/user-manage'
			});
		},
		goToReportManagePage() {
	        if (!this.isLoggedIn) {
	            uni.showToast({ title: '请先登录', icon: 'none' });
	            setTimeout(() => {
	                uni.navigateTo({ url: '/pages/login/login' });
	            }, 800);
	            return;
	        }
	        uni.navigateTo({
	            url: '/pages/admin/report-manage'
	        });
	    }
	}
}
</script>

<style lang="scss">
page { background-color: #f4f6fa; }
.my-container { padding: 30rpx; box-sizing: border-box; }

.user-card {
	background: linear-gradient(135deg, #ffffff 0%, #f9fbff 100%);
	padding: 36rpx 30rpx;
	border-radius: 28rpx;
	display: flex;
	align-items: center;
	margin-bottom: 24rpx;

	.avatar { 
		width: 130rpx; 
		height: 130rpx; 
		border-radius: 50%; 
		background: #eee; 
		flex-shrink: 0;
	}

	.user-info { 
		margin-left: 28rpx; 
		display: flex; 
		flex-direction: column; 
		justify-content: center;
		flex: 1; 
		min-width: 0;

		.nickname { 
			display: block;
			width: 100%;
			font-size: 36rpx; 
			font-weight: bold; 
			color: #1a1a1a; 
			margin-bottom: 10rpx;
			line-height: 1.2;
		}

		.uid-text { 
			display: inline-block;
			font-size: 24rpx; 
			color: #8c939d; 
			background: #f0f2f5; 
			padding: 4rpx 14rpx; 
			border-radius: 10rpx; 
			align-self: flex-start;
			line-height: 1.4;
		}

		.sub-text { 
			display: block;
			font-size: 24rpx; 
			color: #8c939d; 
			margin-top: 4rpx; 
		}
	}
	
	.arrow { 
		color: #c0c4cc; 
		font-size: 34rpx; 
		font-weight: bold; 
		margin-right: 10rpx; 
		flex-shrink: 0; 
	}
}

.menu-group {
	background: #ffffff;
	border-radius: 24rpx;
	padding: 6rpx 0;
	margin-bottom: 20rpx;
	box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.02);
}

.menu-item {
	display: flex;
	justify-content: space-between;
	align-items: center;
	padding: 28rpx 36rpx;
	
	&:active { background-color: #f8f9fa; }
}

.left-box {
	display: flex;
	align-items: center;
	
	.icon-wrap {
		width: 64rpx;
		height: 64rpx;
		border-radius: 18rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 30rpx;
		margin-right: 24rpx;
		
		&.post-bg { background: #e6f7ff; }
		&.like-bg { background: #fff2f0; }
		&.fav-bg { background: #fffbe6; }
		&.history-bg { background: #f6ffed; }
		&.follow-bg { background: #f4f0ff; }
		&.fans-bg { background: #e6fffb; }
		&.audit-bg { background: #f0f5ff; }
		&.setting-bg { background: #fff7e6; }
		&.user-manage-bg { background: #e8f4ff; }
		&.report-bg { background: #fff1f0; }
		&.friend-bg { background: #e8f3ff; }
	}
	
	.label { font-size: 28rpx; color: #303133; font-weight: 500; }
}

.arrow { color: #dcdfe6; font-size: 32rpx; font-weight: 500; }
</style>