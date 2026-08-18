<template>
	<view class="settings-container">
		<!-- 1. 功能菜单列表 -->
		<view class="menu-group">
			<view class="menu-item" @click="openProfileModal">
				<text class="label">账号资料</text>
				<text class="arrow">›</text>
			</view>
			<view class="menu-item" @click="openPasswordModal">
				<text class="label">安全设置</text>
				<text class="arrow">›</text>
			</view>
			<view class="menu-item" @click="openBlacklistModal">
				<text class="label">黑名单</text>
				<text class="arrow">›</text>
			</view>
		</view>

		<!-- 2. 退出登录按钮（置于页面主体底部） -->
		<view class="logout-btn-box">
			<button class="logout-btn" @click="handleLogout">退出登录</button>
		</view>

		<!-- 3. 黑名单管理弹窗 -->
		<view class="modal-mask" v-if="showBlacklistModal" @click="closeBlacklistModal">
			<view class="modal-content blacklist-modal" @click.stop>
				<view class="modal-header">
					<text class="modal-title">黑名单管理</text>
					<text class="close-btn" @click="closeBlacklistModal">✕</text>
				</view>

				<view class="modal-body blacklist-body">
					<view v-if="blacklist.length > 0" class="blacklist-group">
						<view class="black-item" v-for="user in blacklist" :key="user.id">
							<view class="user-info">
								<image 
						            class="user-avatar" 
						            :src="user.avatar || '/static/default-avatar.png'" 
						            mode="aspectFill"
						            @error="handleAvatarError(user)"
						        ></image>
								<text class="user-name">{{ user.username }}</text>
							</view>
							<button class="unblock-btn" @click="unblockUser(user.id)">解除拉黑</button>
						</view>
					</view>
					
					<view v-else class="empty-box">
						<text class="empty-text">黑名单暂无用户</text>
					</view>
				</view>
			</view>
		</view>

		<!-- 4. 编辑个人资料弹窗 -->
		<view class="modal-mask" v-if="showProfileModal" @click="closeProfileModal">
			<view class="modal-content" @click.stop>
				<view class="modal-header">
					<text class="modal-title">编辑个人资料</text>
					<text class="close-btn" @click="closeProfileModal">✕</text>
				</view>

				<view class="modal-body">
					<view class="form-row avatar-row">
						<text class="row-label">头像</text>
						<view class="avatar-wrap" @click="chooseAvatar">
							<image class="avatar-img" :src="profileForm.avatar || '/static/default-avatar.png'" mode="aspectFill"></image>
							<text class="change-link">更换</text>
						</view>
					</view>

					<view class="form-row vertical">
						<text class="row-label">昵称</text>
						<input class="form-input" type="text" v-model="profileForm.username" placeholder="请输入昵称" />
					</view>

					<view class="form-row vertical">
						<text class="row-label">个人简介</text>
						<textarea class="form-textarea" v-model="profileForm.bio" placeholder="介绍一下你自己吧..." maxlength="100"></textarea>
					</view>
				</view>

				<view class="modal-footer">
					<button class="btn btn-cancel" @click="closeProfileModal">取消</button>
					<button class="btn btn-submit" :loading="savingProfile" @click="saveProfile">保存修改</button>
				</view>
			</view>
		</view>

		<!-- 5. 安全设置弹窗 -->
		<view class="modal-mask" v-if="showPasswordModal" @click="closePasswordModal">
			<view class="modal-content" @click.stop>
				<view class="modal-header">
					<text class="modal-title">修改登录密码</text>
					<text class="close-btn" @click="closePasswordModal">✕</text>
				</view>

				<view class="modal-body">
					<view class="form-row vertical">
						<text class="row-label">原密码</text>
						<input class="form-input" type="password" v-model="passwordForm.oldPassword" placeholder="请输入当前密码" />
					</view>
					<view class="form-row vertical">
						<text class="row-label">新密码</text>
						<input class="form-input" type="password" v-model="passwordForm.newPassword" placeholder="请输入新密码" />
					</view>
					<view class="form-row vertical">
						<text class="row-label">确认密码</text>
						<input class="form-input" type="password" v-model="passwordForm.confirmPassword" placeholder="请再次输入新密码" />
					</view>
				</view>

				<view class="modal-footer">
					<button class="btn btn-cancel" @click="closePasswordModal">取消</button>
					<button class="btn btn-submit" :loading="savingPassword" @click="savePassword">确认修改</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			userInfo: {},
			showBlacklistModal: false,
			blacklist: [],
			
			// 编辑资料弹窗相关
			showProfileModal: false,
			savingProfile: false,
			profileForm: {
				avatar: '',
				username: '',
				bio: ''
			},
			
			// 修改密码弹窗相关
			showPasswordModal: false,
			savingPassword: false,
			passwordForm: {
				oldPassword: '',
				newPassword: '',
				confirmPassword: ''
			}
		};
	},
	onShow() {
		this.loadUserInfo();
	},
	methods: {
		// ------------------- 黑名单管理 -------------------
		openBlacklistModal() {
			this.showBlacklistModal = true;
			this.fetchBlacklist();
		},
		closeBlacklistModal() {
			this.showBlacklistModal = false;
		},
		async fetchBlacklist() {
		    try {
		        const res = await this.$request({
		            url: '/blacklist/list',
		            method: 'GET'
		        });
		        if (res.code === 200) {
		            this.blacklist = (res.data || []).map(user => {
		                const isInvalidAvatar = !user.avatar || 
		                                        user.avatar.includes('example.com') || 
		                                        user.avatar === 'null';
		                return {
		                    ...user,
		                    avatar: isInvalidAvatar ? '/static/default-avatar.png' : user.avatar
		                };
		            });
		        }
		    } catch (e) {
		        uni.showToast({ title: '获取黑名单失败', icon: 'none' });
		    }
		},
		async unblockUser(targetUserId) {
			try {
				const res = await this.$request({
					url: '/blacklist/remove',
					method: 'POST',
					data: { targetUserId }
				});
				if (res.code === 200) {
					uni.showToast({ title: '已移除黑名单', icon: 'success' });
					this.blacklist = this.blacklist.filter(item => item.id !== targetUserId);
				}
			} catch (e) {
				uni.showToast({ title: '操作失败', icon: 'none' });
			}
		},
		
		handleAvatarError(user) {
		    user.avatar = '/static/default-avatar.png';
		},
		
		// ------------------- 用户基本信息 -------------------
		async loadUserInfo() {
			const cacheUser = uni.getStorageSync('userInfo') || {};
			this.userInfo = cacheUser;
			
			try {
				const res = await this.$request({
					url: '/user/info',
					method: 'GET'
				});
				if (res.code === 200 && res.data) {
					this.userInfo = res.data;
					uni.setStorageSync('userInfo', res.data);
				}
			} catch (e) {
				console.error(e);
			}
		},

		// ------------------- 账号资料相关 -------------------
		openProfileModal() {
			this.profileForm = {
				avatar: this.userInfo.avatar || '',
				username: this.userInfo.username || '',
				bio: this.userInfo.bio || this.userInfo.intro || ''
			};
			this.showProfileModal = true;
		},
		closeProfileModal() {
			this.showProfileModal = false;
		},
		chooseAvatar() {
			uni.chooseImage({
				count: 1,
				sizeType: ['compressed'],
				sourceType: ['album', 'camera'],
				success: (res) => {
					this.profileForm.avatar = res.tempFilePaths[0];
				}
			});
		},
		async saveProfile() {
			if (!this.profileForm.username.trim()) {
				return uni.showToast({ title: '昵称不能为空', icon: 'none' });
			}
			this.savingProfile = true;
			try {
				const res = await this.$request({
					url: '/user/update',
					method: 'POST',
					data: this.profileForm
				});
				if (res.code === 200) {
					uni.showToast({ title: '修改成功', icon: 'success' });
					this.userInfo = { ...this.userInfo, ...this.profileForm };
					uni.setStorageSync('userInfo', this.userInfo);
					this.closeProfileModal();
				} else {
					uni.showToast({ title: res.message || '修改失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			} finally {
				this.savingProfile = false;
			}
		},

		// ------------------- 安全设置（修改密码） -------------------
		openPasswordModal() {
			this.passwordForm = {
				oldPassword: '',
				newPassword: '',
				confirmPassword: ''
			};
			this.showPasswordModal = true;
		},
		closePasswordModal() {
			this.showPasswordModal = false;
		},
		async savePassword() {
			const { oldPassword, newPassword, confirmPassword } = this.passwordForm;
			if (!oldPassword) return uni.showToast({ title: '请输入当前密码', icon: 'none' });
			if (!newPassword) return uni.showToast({ title: '请输入新密码', icon: 'none' });
			if (newPassword !== confirmPassword) {
				return uni.showToast({ title: '两次输入的密码不一致', icon: 'none' });
			}
			
			this.savingPassword = true;
			try {
				const res = await this.$request({
					url: '/user/update-password',
					method: 'POST',
					data: { oldPassword, newPassword }
				});
				if (res.code === 200) {
					uni.showToast({ title: '密码修改成功，请重新登录', icon: 'none' });
					this.closePasswordModal();
					setTimeout(() => {
						this.handleLogoutDirectly();
					}, 1200);
				} else {
					uni.showToast({ title: res.message || '修改失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			} finally {
				this.savingPassword = false;
			}
		},

		// ------------------- 退出登录 -------------------
		handleLogout() {
			uni.showModal({
				title: '提示',
				content: '确定要退出当前账号吗？',
				confirmColor: '#ff4d4f',
				success: (res) => {
					if (res.confirm) {
						this.handleLogoutDirectly();
					}
				}
			});
		},
		handleLogoutDirectly() {
			uni.removeStorageSync('token');
			uni.removeStorageSync('userInfo');
			
			uni.showToast({ title: '已退出登录', icon: 'success' });
			setTimeout(() => {
				uni.reLaunch({
					url: '/pages/login/login'
				});
			}, 800);
		}
	}
};
</script>

<style lang="scss">
page {
	background-color: #f4f6fa;
}

.settings-container {
	padding: 30rpx 20rpx;
	box-sizing: border-box;
}

/* 顶部列表菜单组 */
.menu-group {
	background: #ffffff;
	border-radius: 20rpx;
	margin-bottom: 40rpx;
	overflow: hidden;
	box-shadow: 0 2rpx 10rpx rgba(0, 0, 0, 0.02);
}

.menu-item {
	display: flex;
	justify-content: space-between;
	align-items: center;
	padding: 32rpx 30rpx;
	border-bottom: 1rpx solid #f5f6f8;

	&:last-child {
		border-bottom: none;
	}

	&:active {
		background-color: #f9f9f9;
	}

	.label {
		font-size: 30rpx;
		color: #333333;
		font-weight: 400;
	}

	.arrow {
		font-size: 32rpx;
		color: #cccccc;
	}
}

/* 退出登录按钮样式 */
.logout-btn-box {
	margin-top: 50rpx;
	padding: 0 10rpx;
}

.logout-btn {
	width: 100%;
	height: 90rpx;
	line-height: 90rpx;
	background-color: #ffffff;
	color: #f55b5b;
	border-radius: 45rpx;
	font-size: 32rpx;
	font-weight: 500;
	text-align: center;
	border: 1rpx solid #e8e8e8;
	box-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.02);

	&::after {
		border: none;
	}

	&:active {
		background-color: #fcfcfc;
		opacity: 0.9;
	}
}

/* 弹窗遮罩 */
.modal-mask {
	position: fixed;
	top: 0;
	left: 0;
	right: 0;
	bottom: 0;
	background-color: rgba(0, 0, 0, 0.5);
	display: flex;
	align-items: center;
	justify-content: center;
	z-index: 999;
	padding: 40rpx;
}

/* 统一弹窗主体 */
.modal-content {
	width: 100%;
	max-width: 620rpx;
	background-color: #ffffff;
	border-radius: 32rpx;
	padding: 40rpx 36rpx;
	box-sizing: border-box;
	animation: popIn 0.2s ease-out;
}

@keyframes popIn {
	from { opacity: 0; transform: scale(0.9); }
	to { opacity: 1; transform: scale(1); }
}

.modal-header {
	display: flex;
	justify-content: space-between;
	align-items: center;
	margin-bottom: 30rpx;

	.modal-title {
		font-size: 36rpx;
		font-weight: bold;
		color: #1a1a1a;
	}

	.close-btn {
		font-size: 36rpx;
		color: #999999;
		padding: 10rpx;
	}
}

.modal-body {
	margin-bottom: 20rpx;
}

/* 表单行样式（账号资料与安全设置统一使用） */
.form-row {
	margin-bottom: 28rpx;

	&.vertical {
		display: flex;
		flex-direction: column;
	}

	.row-label {
		font-size: 28rpx;
		color: #666666;
		margin-bottom: 12rpx;
	}

	.form-input {
		background-color: #f5f6f8;
		height: 84rpx;
		border-radius: 16rpx;
		padding: 0 24rpx;
		font-size: 28rpx;
		color: #333333;
	}

	.form-textarea {
		background-color: #f5f6f8;
		width: 100%;
		height: 160rpx;
		border-radius: 16rpx;
		padding: 20rpx 24rpx;
		font-size: 28rpx;
		color: #333333;
		box-sizing: border-box;
	}
}

.avatar-row {
	display: flex;
	justify-content: space-between;
	align-items: center;
	margin-bottom: 32rpx;

	.avatar-wrap {
		display: flex;
		align-items: center;
	}

	.avatar-img {
		width: 100rpx;
		height: 100rpx;
		border-radius: 50%;
		background-color: #eeeeee;
		margin-right: 20rpx;
	}

	.change-link {
		font-size: 30rpx;
		color: #2b77ff;
		font-weight: 500;
	}
}

.modal-footer {
	display: flex;
	gap: 20rpx;

	.btn {
		flex: 1;
		height: 88rpx;
		line-height: 88rpx;
		border-radius: 44rpx;
		font-size: 30rpx;
		font-weight: 500;
		text-align: center;
		border: none;

		&::after {
			border: none;
		}
	}

	.btn-cancel {
		background-color: #f2f3f5;
		color: #666666;
	}

	.btn-submit {
		background-color: #2b77ff;
		color: #ffffff;
	}
}

/* 黑名单专有统一样式 */
.blacklist-modal {
	max-height: 80vh;
	display: flex;
	flex-direction: column;
}

.blacklist-body {
	max-height: 500rpx;
	overflow-y: auto;
	padding-right: 6rpx;
}

.black-item {
	display: flex;
	justify-content: space-between;
	align-items: center;
	padding: 24rpx 0;
	border-bottom: 1rpx solid #f5f6f8;

	&:last-child {
		border-bottom: none;
	}

	.user-info {
		display: flex;
		align-items: center;

		.user-avatar {
			width: 80rpx;
			height: 80rpx;
			border-radius: 50%;
			margin-right: 20rpx;
			background-color: #f5f6f8;
		}

		.user-name {
			font-size: 28rpx;
			color: #333333;
			font-weight: 500;
		}
	}

	.unblock-btn {
		font-size: 24rpx;
		color: #2b77ff;
		background-color: #f0f7ff;
		border: 1rpx solid #bae0ff;
		border-radius: 30rpx;
		padding: 0 28rpx;
		height: 56rpx;
		line-height: 54rpx;
		margin: 0;
		font-weight: 500;
		&::after { border: none; }
		
		&:active {
			background-color: #e6f7ff;
		}
	}
}

.empty-box {
	padding: 80rpx 0;
	text-align: center;
	.empty-text {
		font-size: 28rpx;
		color: #aaaaaa;
	}
}
</style>