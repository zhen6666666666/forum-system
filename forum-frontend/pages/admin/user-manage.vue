<template>
	<view class="user-manage-container">
		<!-- 1. 统计与添加按钮卡片 -->
		<view class="header-card">
			<view class="header-left">
				<text class="total-text">全站用户数：<text class="num">{{ userList.length }}</text></text>
				<text class="sub-tips">点击头像/昵称可查看用户个人主页</text>
			</view>
			<!-- 💡 新增：添加用户按钮 -->
			<button class="add-btn" @click="openAddModal">＋ 添加用户</button>
		</view>

		<!-- 2. 用户列表 -->
		<view class="user-list">
			<view class="user-item" v-for="item in userList" :key="item.id">
				<!-- 左侧：头像与基本信息（点击进入个人主页） -->
				<view class="user-main" @click="goToUserSpace(item.id)">
					<image 
						class="avatar" 
						:src="item.avatar || '/static/default-avatar.png'" 
						mode="aspectFill"
					></image>
					<view class="info-box">
						<view class="name-row">
							<text class="username">{{ item.username || '未知用户' }}</text>
							<!-- 角色标签 -->
							<text class="role-tag admin" v-if="item.role === 1">管理员</text>
							<text class="role-tag normal" v-else>普通用户</text>
							<text class="self-tag" v-if="isSelf(item.id)">(你自己)</text>
						</view>
						<text class="uid-text">UID: {{ item.uid || item.id }}</text>
					</view>
				</view>

				<!-- 右侧：管理操作按钮 -->
				<view class="action-box">
					<!-- 设置/取消管理员 -->
					<button 
						v-if="item.role === 0" 
						class="btn btn-admin" 
						size="mini" 
						@click="handleToggleRole(item, 1)"
					>
						设为管理员
					</button>
					<button 
						v-else-if="item.role === 1 && !isSelf(item.id)" 
						class="btn btn-cancel-admin" 
						size="mini" 
						@click="handleToggleRole(item, 0)"
					>
						取消管理员
					</button>

					<!-- 删除用户（不能删除自己） -->
					<button 
						class="btn btn-delete" 
						size="mini" 
						:disabled="isSelf(item.id)" 
						@click="handleDeleteUser(item)"
					>
						删除
					</button>
				</view>
			</view>

			<!-- 空数据提示 -->
			<view class="empty-box" v-if="userList.length === 0 && !loading">
				<text class="empty-text">暂无用户数据</text>
			</view>
		</view>

		<!-- 3. 💡 新增：添加用户弹窗 (Modal) -->
		<view class="modal-mask" v-if="showAddModal" @click="closeAddModal">
			<view class="modal-content" @click.stop>
				<view class="modal-header">
					<text class="modal-title">添加新用户</text>
					<text class="close-icon" @click="closeAddModal">✕</text>
				</view>
				
				<view class="modal-body">
					<view class="form-item">
						<text class="label">用户名 <text class="required">*</text></text>
						<input class="input" v-model="form.username" placeholder="请输入用户名" />
					</view>

					<view class="form-item">
						<text class="label">初始密码 <text class="required">*</text></text>
						<input class="input" password v-model="form.password" placeholder="请输入初始密码" />
					</view>

					<view class="form-item">
						<text class="label">分配角色</text>
						<radio-group class="radio-group" @change="onRoleChange">
							<label class="radio-label">
								<radio value="0" :checked="form.role === 0" color="#007aff" /> 普通用户
							</label>
							<label class="radio-label">
								<radio value="1" :checked="form.role === 1" color="#007aff" /> 管理员
							</label>
						</radio-group>
					</view>
				</view>

				<view class="modal-footer">
					<button class="modal-btn btn-cancel" @click="closeAddModal">取消</button>
					<button class="modal-btn btn-submit" :loading="submitting" @click="submitAddUser">确认添加</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			userList: [],
			currentUserId: null,
			loading: false,
			
			// 弹窗相关变量
			showAddModal: false,
			submitting: false,
			form: {
				username: '',
				password: '',
				role: 0
			}
		};
	},
	onShow() {
		this.initCurrentUserId();
		this.fetchUserList();
	},
	onPullDownRefresh() {
		this.fetchUserList().then(() => {
			uni.stopPullDownRefresh();
		});
	},
	methods: {
		// 获取当前登录人 ID
		initCurrentUserId() {
			const localUser = uni.getStorageSync('userInfo');
			if (localUser) {
				this.currentUserId = localUser.id || localUser.userId;
			}
		},
		// 判断是否是登录用户本人
		isSelf(userId) {
			return String(this.currentUserId) === String(userId);
		},
		// 获取全站用户列表
		async fetchUserList() {
			this.loading = true;
			try {
				const res = await this.$request({
					url: '/user/admin/list',
					method: 'GET'
				});
				if (res.code === 200 && res.data) {
					this.userList = res.data;
				} else {
					uni.showToast({ title: res.msg || '获取用户列表失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络请求异常', icon: 'none' });
			} finally {
				this.loading = false;
			}
		},
		// 跳转用户主页
		goToUserSpace(userId) {
			if (!userId) return;
			uni.navigateTo({
				url: `/pages/user/space?userId=${userId}`
			});
		},
		
		// --- 添加用户模态弹窗逻辑 ---
		openAddModal() {
			this.form = {
				username: '',
				password: '',
				role: 0
			};
			this.showAddModal = true;
		},
		closeAddModal() {
			this.showAddModal = false;
		},
		onRoleChange(e) {
			this.form.role = Number(e.detail.value);
		},
		async submitAddUser() {
			if (!this.form.username.trim()) {
				uni.showToast({ title: '请输入用户名', icon: 'none' });
				return;
			}
			if (!this.form.password.trim()) {
				uni.showToast({ title: '请输入初始密码', icon: 'none' });
				return;
			}

			this.submitting = true;
			try {
				const res = await this.$request({
					url: '/user/admin/add',
					method: 'POST',
					data: {
						username: this.form.username.trim(),
						password: this.form.password.trim(),
						role: this.form.role
					}
				});

				if (res.code === 200) {
					uni.showToast({ title: '用户添加成功！', icon: 'success' });
					this.closeAddModal();
					this.fetchUserList(); // 刷新列表
				} else {
					uni.showToast({ title: res.msg || '添加失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '服务器开小差了', icon: 'none' });
			} finally {
				this.submitting = false;
			}
		},

		// 切换角色（设为管理员 / 取消管理员）
		handleToggleRole(user, targetRole) {
			const actionText = targetRole === 1 ? '设为管理员' : '取消管理员身份';
			uni.showModal({
				title: '权限变更确认',
				content: `确定要将用户「${user.username}」${actionText}吗？`,
				success: async (res) => {
					if (res.confirm) {
						try {
							const apiRes = await this.$request({
								url: '/user/admin/updateRole',
								method: 'POST',
								data: {
									userId: user.id,
									role: targetRole
								}
							});
							if (apiRes.code === 200) {
								uni.showToast({ title: '操作成功', icon: 'success' });
								this.fetchUserList();
							} else {
								uni.showToast({ title: apiRes.msg || '操作失败', icon: 'none' });
							}
						} catch (e) {
							uni.showToast({ title: '服务器开小差了', icon: 'none' });
						}
					}
				}
			});
		},
		// 删除用户
		handleDeleteUser(user) {
			if (this.isSelf(user.id)) {
				uni.showToast({ title: '不能删除您自己的账号哦！', icon: 'none' });
				return;
			}

			uni.showModal({
				title: '危险操作提示',
				content: `确定要彻底删除用户「${user.username}」吗？此操作不可撤销！`,
				confirmColor: '#ff4d4f',
				success: async (res) => {
					if (res.confirm) {
						try {
							const apiRes = await this.$request({
								url: '/user/admin/delete',
								method: 'POST',
								data: {
									userId: user.id
								}
							});
							if (apiRes.code === 200) {
								uni.showToast({ title: '已安全删除', icon: 'success' });
								this.fetchUserList();
							} else {
								uni.showToast({ title: apiRes.msg || '删除失败', icon: 'none' });
							}
						} catch (e) {
							uni.showToast({ title: '删除失败，请稍后重试', icon: 'none' });
						}
					}
				}
			});
		}
	}
};
</script>

<style lang="scss" scoped>
.user-manage-container {
	padding: 24rpx;
	background-color: #f4f6fa;
	min-height: 100vh;
	box-sizing: border-box;
}

.header-card {
	background: #ffffff;
	padding: 24rpx 30rpx;
	border-radius: 20rpx;
	margin-bottom: 20rpx;
	display: flex;
	align-items: center;
	justify-content: space-between;
	box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.03);

	.header-left {
		display: flex;
		flex-direction: column;

		.total-text {
			font-size: 30rpx;
			color: #333333;
			font-weight: bold;
			.num {
				color: #007aff;
				font-size: 34rpx;
				margin: 0 6rpx;
			}
		}

		.sub-tips {
			font-size: 22rpx;
			color: #909399;
			margin-top: 6rpx;
		}
	}

	.add-btn {
		margin: 0;
		background-color: #007aff;
		color: #ffffff;
		font-size: 24rpx;
		font-weight: 500;
		padding: 0 24rpx;
		height: 60rpx;
		line-height: 60rpx;
		border-radius: 30rpx;
		
		&:active {
			opacity: 0.8;
		}
	}
}

.user-list {
	display: flex;
	flex-direction: column;
	gap: 20rpx;
}

.user-item {
	background: #ffffff;
	padding: 24rpx 28rpx;
	border-radius: 20rpx;
	display: flex;
	align-items: center;
	justify-content: space-between;
	box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.02);

	.user-main {
		display: flex;
		align-items: center;
		flex: 1;
		margin-right: 20rpx;

		.avatar {
			width: 96rpx;
			height: 96rpx;
			border-radius: 50%;
			background: #f0f0f0;
			flex-shrink: 0;
		}

		.info-box {
			margin-left: 20rpx;
			display: flex;
			flex-direction: column;

			.name-row {
				display: flex;
				align-items: center;
				flex-wrap: wrap;
				gap: 10rpx;

				.username {
					font-size: 30rpx;
					font-weight: bold;
					color: #1a1a1a;
					max-width: 200rpx;
					overflow: hidden;
					text-overflow: ellipsis;
					white-space: nowrap;
				}

				.role-tag {
					font-size: 20rpx;
					padding: 2rpx 12rpx;
					border-radius: 8rpx;
					font-weight: normal;

					&.admin {
						background: #e6f7ff;
						color: #1890ff;
						border: 1rpx solid #91d5ff;
					}

					&.normal {
						background: #f5f5f5;
						color: #8c8c8c;
						border: 1rpx solid #d9d9d9;
					}
				}

				.self-tag {
					font-size: 20rpx;
					color: #ff4d4f;
				}
			}

			.uid-text {
				font-size: 22rpx;
				color: #909399;
				margin-top: 6rpx;
			}
		}
	}

	.action-box {
		display: flex;
		align-items: center;
		gap: 12rpx;

		.btn {
			margin: 0;
			font-size: 22rpx;
			padding: 0 18rpx;
			height: 52rpx;
			line-height: 50rpx;
			border-radius: 26rpx;

			&.btn-admin {
				background-color: #007aff;
				color: #ffffff;
			}

			&.btn-cancel-admin {
				background-color: #faad14;
				color: #ffffff;
			}

			&.btn-delete {
				background-color: #fff1f0;
				color: #ff4d4f;
				border: 1rpx solid #ffa39e;

				&[disabled] {
					background-color: #f5f5f5 !important;
					color: #c0c4cc !important;
					border-color: #e4e7ed !important;
				}
			}
		}
	}
}

.empty-box {
	padding: 100rpx 0;
	text-align: center;
	.empty-text {
		color: #909399;
		font-size: 28rpx;
	}
}

/* 弹窗样式 */
.modal-mask {
	position: fixed;
	top: 0;
	left: 0;
	right: 0;
	bottom: 0;
	background-color: rgba(0, 0, 0, 0.45);
	display: flex;
	align-items: center;
	justify-content: center;
	z-index: 999;

	.modal-content {
		width: 82%;
		background: #ffffff;
		border-radius: 24rpx;
		padding: 36rpx;
		box-sizing: border-box;
		animation: modalFadeIn 0.2s ease-out;

		.modal-header {
			display: flex;
			justify-content: space-between;
			align-items: center;
			margin-bottom: 30rpx;

			.modal-title {
				font-size: 32rpx;
				font-weight: bold;
				color: #1a1a1a;
			}

			.close-icon {
				font-size: 32rpx;
				color: #909399;
				padding: 10rpx;
			}
		}

		.modal-body {
			.form-item {
				margin-bottom: 24rpx;

				.label {
					font-size: 26rpx;
					color: #333333;
					margin-bottom: 12rpx;
					display: block;

					.required {
						color: #ff4d4f;
					}
				}

				.input {
					background: #f8f9fa;
					border: 1rpx solid #e4e7ed;
					height: 72rpx;
					border-radius: 12rpx;
					padding: 0 20rpx;
					font-size: 28rpx;
				}

				.radio-group {
					display: flex;
					gap: 30rpx;
					margin-top: 10rpx;

					.radio-label {
						font-size: 26rpx;
						color: #333;
						display: flex;
						align-items: center;
					}
				}
			}
		}

		.modal-footer {
			display: flex;
			gap: 20rpx;
			margin-top: 36rpx;

			.modal-btn {
				flex: 1;
				height: 72rpx;
				line-height: 72rpx;
				font-size: 28rpx;
				border-radius: 36rpx;

				&.btn-cancel {
					background: #f0f2f5;
					color: #606266;
				}

				&.btn-submit {
					background: #007aff;
					color: #ffffff;
				}
			}
		}
	}
}

@keyframes modalFadeIn {
	from {
		opacity: 0;
		transform: scale(0.9);
	}
	to {
		opacity: 1;
		transform: scale(1);
	}
}
</style>