<template>
	<view class="container">
		<!-- 1. 加载中状态 -->
		<view class="loading-state" v-if="loading">
			<text class="loading-text">加载中...</text>
		</view>

		<!-- 2. 用户不存在或加载失败状态 -->
		<view class="error-state" v-else-if="!userInfo">
			<text class="error-icon">📭</text>
			<text class="error-title">该用户不存在或无法访问</text>
			<button class="back-btn" @click="goBack">返回上一页</button>
		</view>

		<!-- 3. 正常内容展示区 -->
		<block v-else>
			<!-- 个人资料卡片 -->
			<view class="profile-card">
				<image 
					class="avatar" 
					:src="userInfo.avatar || '/static/default-avatar.png'" 
					mode="aspectFill"
				></image>
				
				<view class="meta-box">
					<text class="username">{{ userInfo.username }}</text>
					<text class="uid">UID: {{ userInfo.uid || '暂无UID' }}</text>
					<text class="bio">{{ userInfo.bio || '这个人很懒，什么都没有留下~' }}</text>
				</view>

				<!-- 关注数与粉丝数统计 -->
				<view class="stats-row">
					<view class="stat-item" @click="goToFollowPage('following')">
						<text class="num">{{ followingCount }}</text>
						<text class="label">关注</text>
					</view>
					<view class="stat-divider"></view>
					<view class="stat-item" @click="goToFollowPage('followers')">
						<text class="num">{{ followerCount }}</text>
						<text class="label">粉丝</text>
					</view>
				</view>

				<!-- 按钮控制区 -->
				<view class="action-row">
					<!-- 情况 A：如果是登录用户自己，显示【编辑资料】按钮 -->
					<template v-if="isSelf">
						<button class="btn edit-btn" @click="openEditModal">
							✏️ 编辑资料
						</button>
					</template>

					<!-- 情况 B：如果是他人主页，显示【关注/回关】 + 【加好友】 + 【发起对话】 + 【拉黑】 -->
					<template v-else>
						<button 
							class="btn follow-btn" 
							:class="{ 'followed': isFollowing }" 
							@click="handleToggleFollow"
						>
							{{ followBtnText }}
						</button>

						<!-- 🌟【新增：加好友按钮】 -->
						<button 
							class="btn add-friend-btn" 
							:class="{ 'is-friend': isFriend }"
							@click="handleApplyFriend"
						>
							{{ isFriend ? '✓ 已是好友' : '➕ 加好友' }}
						</button>

						<button class="btn chat-btn" @click="goToChat">
							💬 对话
						</button>

						<button 
							class="btn block-btn" 
							:class="{ 'is-blacked': isBlacked }" 
							@click="handleToggleBlack"
						>
							{{ isBlacked ? '已拉黑' : '拉黑' }}
						</button>
					</template>
				</view>
			</view>

			<!-- 该用户发布的帖子列表 -->
			<view class="posts-section">
				<view class="section-title">
					{{ isSelf ? '我发布的吐槽' : 'Ta 发布的吐槽' }} ({{ postList.length }})
				</view>
				
				<view class="post-list" v-if="postList.length > 0">
					<view 
						class="post-item" 
						v-for="post in postList" 
						:key="post.id" 
						@click="goToPostDetail(post.id)"
					>
						<text class="post-title">{{ post.title }}</text>
						<text class="post-content-clamp">{{ post.content }}</text>
						<view class="post-media-single" v-if="post.images && post.images.length > 0">
							<image 
								class="cover-image" 
								:src="post.images[0]" 
								mode="aspectFill"
								@click.stop="previewImage(0, post.images)"
							></image>
						</view>
						<text class="post-time">{{ formatTime(post.createTime) }}</text>
					</view>
				</view>
			
				<view v-else class="empty-box">
					<text class="empty-txt">暂未发表任何吐槽~</text>
				</view>
			</view>

			<!-- 🌟【新增：发送好友申请验证弹窗 Modal】 -->
			<view class="modal-mask" v-if="showApplyModal" @click="closeApplyModal">
				<view class="modal-content" @click.stop>
					<view class="modal-header">
						<text class="modal-title">添加好友</text>
						<text class="close-btn" @click="closeApplyModal">✕</text>
					</view>

					<view class="form-item">
						<text class="form-label">验证信息</text>
						<input class="form-input" v-model="applyReason" placeholder="请输入打招呼内容..." maxlength="30" />
					</view>

					<view class="modal-footer">
						<button class="btn-cancel" @click="closeApplyModal">取消</button>
						<button class="btn-confirm" @click="submitApplyFriend">发送申请</button>
					</view>
				</view>
			</view>

			<!-- 编辑个人资料弹窗 (Modal) -->
			<view class="modal-mask" v-if="showEditModal" @click="closeEditModal">
				<view class="modal-content" @click.stop>
					<view class="modal-header">
						<text class="modal-title">编辑个人资料</text>
						<text class="close-btn" @click="closeEditModal">✕</text>
					</view>

					<view class="form-item avatar-item">
						<text class="form-label">头像</text>
						<view class="avatar-wrapper" @click="chooseAvatar">
							<image class="edit-avatar" :src="editForm.avatar || '/static/default-avatar.png'" mode="aspectFill"></image>
							<text class="avatar-tip">更换</text>
						</view>
					</view>

					<view class="form-item">
						<text class="form-label">昵称</text>
						<input class="form-input" v-model="editForm.username" placeholder="请输入新昵称" />
					</view>

					<view class="form-item">
						<text class="form-label">个人简介</text>
						<textarea class="form-textarea" v-model="editForm.bio" placeholder="介绍一下你自己吧..." maxlength="80" />
					</view>

					<view class="modal-footer">
						<button class="btn-cancel" @click="closeEditModal">取消</button>
						<button class="btn-confirm" @click="submitEditProfile">保存修改</button>
					</view>
				</view>
			</view>
		</block>
	</view>
</template>

<script>
export default {
	data() {
		return {
			loading: true,
			targetUserId: null,
			userInfo: null,
			followingCount: 0,
			followerCount: 0,
			isFollowing: false,
			isFollower: false,
			isSelf: false,
			isBlacked: false,
			isFriend: false, // 🌟 新增：好友状态
			showApplyModal: false, // 🌟 新增：加好友弹窗控制
			applyReason: '', // 🌟 新增：申请附言
			postList: [],
			showEditModal: false,
			editForm: {
				username: '',
				avatar: '',
				bio: ''
			}
		};
	},
	computed: {
		followBtnText() {
			if (this.isFollowing && this.isFollower) return '互相关注';
			if (this.isFollowing) return '已关注';
			if (this.isFollower) return '+ 回关';
			return '+ 关注';
		},
		isTargetAdmin() {
			if (!this.userInfo) return false;
			const role = this.userInfo.role;
			return String(role) === '1' || String(role).toUpperCase() === 'ADMIN';
		}
	},
	onLoad(options) {
		this.targetUserId = options.userId;
		if (!this.targetUserId) {
			this.loading = false;
			return;
		}
		this.loadUserProfile();
		this.loadUserPosts();
	},
	methods: {
		goBack() {
			uni.navigateBack({
				fail: () => {
					uni.reLaunch({ url: '/pages/index/index' });
				}
			});
		},
		async loadUserProfile() {
			this.loading = true;
			try {
				const res = await this.$request({
					url: `/user/profile?userId=${this.targetUserId}`,
					method: 'GET'
				});

				if (res.code === 403) {
					uni.showModal({
						title: '提示',
						content: '由于对方隐私设置，无法查看该主页',
						showCancel: false,
						success: () => {
							this.goBack();
						}
					});
					return;
				}

				if (res.code === 200 && res.data) {
					const data = res.data;
					this.userInfo = data.user;
					this.followingCount = data.followingCount || 0;
					this.followerCount = data.followerCount || 0;
					this.isFollowing = !!data.isFollowing;
					this.isFollower = !!data.isFollower;
					this.isSelf = !!data.isSelf;
					this.isBlacked = data.isBlacked || false;
					this.isFriend = data.isFriend || false; // 🌟 接收后端返回的好友状态
				}
			} catch (e) {
				uni.showToast({ title: '获取用户信息失败', icon: 'none' });
			} finally {
				this.loading = false;
			}
		},

		// 🌟【新增：点击加好友】
		handleApplyFriend() {
			if (this.isFriend) {
				uni.showToast({ title: '你们已经是好友啦', icon: 'none' });
				return;
			}
			if (this.isBlacked) {
				uni.showToast({ title: '请先解除拉黑再添加好友', icon: 'none' });
				return;
			}
			// 默认附言
			this.applyReason = '你好，想加你为好友';
			this.showApplyModal = true;
		},

		closeApplyModal() {
			this.showApplyModal = false;
		},

		// 🌟【新增：提交好友申请】
		async submitApplyFriend() {
			try {
				const res = await this.$request({
					url: '/friend/apply',
					method: 'POST',
					data: {
						toUserId: this.targetUserId,
						reason: this.applyReason || '请求加为好友'
					}
				});

				if (res.code === 200) {
					uni.showToast({ title: '申请已发送', icon: 'success' });
					this.showApplyModal = false;
				} else {
					uni.showToast({ title: res.msg || res.message || '发送失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常，发送失败', icon: 'none' });
			}
		},

		async handleToggleBlack() {
			if (!this.isBlacked && this.isTargetAdmin) {
				uni.showToast({ title: '管理员不能被拉黑', icon: 'none' });
				return;
			}

			const actionText = this.isBlacked ? '解除拉黑' : '拉黑';
			uni.showModal({
				title: '提示',
				content: `确定要${actionText}该用户吗？`,
				confirmColor: this.isBlacked ? '#007aff' : '#ff4d4f',
				success: async (modalRes) => {
					if (modalRes.confirm) {
						try {
							const url = this.isBlacked ? '/blacklist/remove' : '/blacklist/add';
							const res = await this.$request({
								url: url,
								method: 'POST',
								data: { targetUserId: this.targetUserId }
							});

							if (res.code === 200) {
								this.isBlacked = !this.isBlacked;
								uni.showToast({
									title: this.isBlacked ? '已拉黑该用户' : '已解除拉黑',
									icon: 'success'
								});

								if (this.isBlacked && this.isFollowing) {
									this.isFollowing = false;
									this.followerCount = Math.max(0, this.followerCount - 1);
								}
							} else {
								const msg = res.message || res.msg || '';
								if (msg.includes('管理员') || msg.includes('admin') || this.isTargetAdmin) {
									uni.showToast({ title: '管理员不能被拉黑', icon: 'none' });
								} else {
									uni.showToast({ title: msg || '操作失败', icon: 'none' });
								}
							}
						} catch (e) {
							uni.showToast({ title: '网络异常', icon: 'none' });
						}
					}
				}
			});
		},

		openEditModal() {
			this.editForm = {
				username: this.userInfo.username || '',
				avatar: this.userInfo.avatar || '',
				bio: this.userInfo.bio || ''
			};
			this.showEditModal = true;
		},

		closeEditModal() {
			this.showEditModal = false;
		},

		chooseAvatar() {
			uni.chooseImage({
				count: 1,
				success: async (chooseRes) => {
					const tempFilePath = chooseRes.tempFilePaths[0];
					uni.showLoading({ title: '上传头像中...' });
					
					const token = uni.getStorageSync('token') || '';
					uni.uploadFile({
						url: this.$baseUrl ? `${this.$baseUrl}/upload/image` : 'http://localhost:8080/upload/image',
						filePath: tempFilePath,
						name: 'file',
						header: { 'Authorization': token },
						success: (uploadRes) => {
							const res = JSON.parse(uploadRes.data);
							if (res.code === 200) {
								this.editForm.avatar = res.data;
								uni.showToast({ title: '头像选择成功', icon: 'success' });
							} else {
								uni.showToast({ title: res.msg || '上传失败', icon: 'none' });
							}
						},
						fail: () => {
							uni.showToast({ title: '上传异常', icon: 'none' });
						},
						complete: () => {
							uni.hideLoading();
						}
					});
				}
			});
		},

		async submitEditProfile() {
			if (!this.editForm.username.trim()) {
				return uni.showToast({ title: '昵称不能为空', icon: 'none' });
			}

			try {
				const res = await this.$request({
					url: '/user/update',
					method: 'POST',
					data: {
						id: this.userInfo.id,
						username: this.editForm.username.trim(),
						avatar: this.editForm.avatar,
						bio: this.editForm.bio.trim()
					}
				});

				if (res.code === 200) {
					uni.showToast({ title: '资料更新成功', icon: 'success' });
					this.showEditModal = false;

					this.userInfo.username = this.editForm.username.trim();
					this.userInfo.avatar = this.editForm.avatar;
					this.userInfo.bio = this.editForm.bio.trim();

					const localUser = uni.getStorageSync('userInfo') || {};
					if (localUser.user) {
						localUser.user.username = this.userInfo.username;
						localUser.user.avatar = this.userInfo.avatar;
						localUser.user.bio = this.userInfo.bio;
					} else {
						localUser.username = this.userInfo.username;
						localUser.avatar = this.userInfo.avatar;
						localUser.bio = this.userInfo.bio;
					}
					uni.setStorageSync('userInfo', localUser);
				} else {
					uni.showToast({ title: res.msg || '更新失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},

		async handleToggleFollow() {
			try {
				const res = await this.$request({
					url: `/user/follow/toggle?followUserId=${this.targetUserId}`,
					method: 'POST'
				});

				if (res.code === 200) {
					this.isFollowing = res.data;
					this.followerCount += this.isFollowing ? 1 : -1;
					uni.showToast({ title: this.isFollowing ? '关注成功' : '已取消关注', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '操作失败', icon: 'none' });
			}
		},

		async goToChat() {
			if (!this.userInfo || !this.userInfo.id) return;
			
			await this.$request({
				url: `/chat/touch-session?targetUserId=${this.userInfo.id}`,
				method: 'POST'
			});
		
			uni.navigateTo({
				url: `/pages/chat/chat-detail?targetUserId=${this.userInfo.id}&targetUsername=${encodeURIComponent(this.userInfo.username || '')}&targetAvatar=${encodeURIComponent(this.userInfo.avatar || '')}`
			});
		},

		goToFollowPage(type) {
			const path = type === 'following' ? '/pages/my/my-follows/my-follows' : '/pages/my/my-fans/my-fans';
			uni.navigateTo({ url: path });
		},

		async loadUserPosts() {
			if (!this.targetUserId) return;
			try {
				const res = await this.$request({ url: `/post/list?userId=${this.targetUserId}`, method: 'GET' });
				if (res.code === 200) {
					this.postList = (res.data || []).map(post => ({
						...post,
						images: this.parseImages(post.mediaUrls)
					}));
				}
			} catch (e) {
				console.error(e);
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

		goToPostDetail(postId) {
			uni.navigateTo({ url: `/pages/detail/detail?id=${postId}` });
		},

		formatTime(timeStr) {
			return timeStr ? timeStr.replace('T', ' ').substring(0, 16) : '';
		}
	}
};
</script>

<style lang="scss">
page { background-color: #f7f8fa; }
.container { padding: 24rpx; }

/* 加载中与错误状态样式 */
.loading-state, .error-state {
	display: flex;
	flex-direction: column;
	align-items: center;
	justify-content: center;
	padding-top: 200rpx;
	
	.loading-text, .error-title {
		font-size: 28rpx;
		color: #999;
		margin-top: 20rpx;
	}
	
	.error-icon {
		font-size: 80rpx;
	}
	
	.back-btn {
		margin-top: 40rpx;
		width: 240rpx;
		height: 72rpx;
		line-height: 72rpx;
		background-color: #007aff;
		color: #fff;
		font-size: 26rpx;
		border-radius: 36rpx;
		border: none;
	}
}

/* 个人资料卡片 */
.profile-card {
	background-color: #ffffff;
	border-radius: 24rpx;
	padding: 40rpx 24rpx;
	display: flex;
	flex-direction: column;
	align-items: center;
	box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.02);
	margin-bottom: 24rpx;

	.avatar {
		width: 140rpx;
		height: 140rpx;
		border-radius: 50%;
		background-color: #f0f0f0;
		margin-bottom: 20rpx;
	}

	.meta-box {
		display: flex;
		flex-direction: column;
		align-items: center;

		.username { font-size: 36rpx; font-weight: bold; color: #222222; }
		.uid { font-size: 22rpx; color: #999999; margin-top: 6rpx; }
		.bio { font-size: 26rpx; color: #666666; margin-top: 16rpx; text-align: center; padding: 0 20rpx; }
	}

	.stats-row {
		display: flex;
		align-items: center;
		margin-top: 30rpx;
		width: 100%;
		justify-content: center;

		.stat-item {
			display: flex;
			flex-direction: column;
			align-items: center;
			width: 160rpx;

			.num { font-size: 32rpx; font-weight: bold; color: #111111; }
			.label { font-size: 22rpx; color: #999999; margin-top: 4rpx; }
		}

		.stat-divider { width: 1rpx; height: 36rpx; background-color: #eee; }
	}

	/* 🌟【微调：4个按钮等宽横向排列】 */
	.action-row {
		display: flex;
		gap: 12rpx;
		margin-top: 36rpx;
		width: 100%;

		.btn {
			flex: 1;
			height: 72rpx;
			line-height: 72rpx;
			border-radius: 36rpx;
			font-size: 24rpx; /* 调小一点字号适配 4 个按钮 */
			font-weight: bold;
			border: none;
			margin: 0;
			padding: 0;
			text-align: center;
			&::after { border: none; }
		}

		.edit-btn {
			background-color: #f0f7ff;
			color: #007aff;
			border: 1rpx solid #bae0ff;
			width: 100%;
		}

		.follow-btn {
			background-color: #007aff;
			color: #ffffff;
			&.followed { background-color: #f0f2f5; color: #666666; }
		}

		/* 🌟 加好友按钮样式 */
		.add-friend-btn {
			background-color: #e6f7ff;
			color: #1890ff;
			border: 1rpx solid #91d5ff;

			&.is-friend {
				background-color: #f5f5f5;
				color: #8c8c8c;
				border: 1rpx solid #d9d9d9;
			}
		}

		.chat-btn {
			background-color: #f0f7ff;
			color: #007aff;
			border: 1rpx solid #bae0ff;
		}

		.block-btn {
			background-color: #fff1f0;
			color: #ff4d4f;
			border: 1rpx solid #ffccc7;

			&.is-blacked {
				background-color: #f5f5f5;
				color: #8c8c8c;
				border: 1rpx solid #d9d9d9;
			}
		}
	}
}

/* 帖子区 */
.posts-section {
	background-color: #ffffff;
	border-radius: 24rpx;
	padding: 30rpx;

	.section-title {
		font-size: 28rpx;
		font-weight: bold;
		color: #333;
		border-left: 6rpx solid #007aff;
		padding-left: 14rpx;
		margin-bottom: 24rpx;
	}

	.post-item {
		padding: 24rpx 0;
		border-bottom: 1rpx solid #f5f6f7;
		&:last-child { border-bottom: none; }

		.post-title { 
			font-size: 30rpx; 
			font-weight: bold; 
			color: #222; 
			display: block;
		}

		.post-content-clamp { 
			font-size: 26rpx; 
			color: #666; 
			margin-top: 10rpx; 
			line-height: 1.5;
			display: -webkit-box;
			-webkit-box-orient: vertical;
			-webkit-line-clamp: 2;
			overflow: hidden;
			text-overflow: ellipsis;
			word-break: break-all;
		}

		.post-media-single {
			margin-top: 14rpx;
			.cover-image {
				width: 100%;
				height: 300rpx;
				border-radius: 12rpx;
				background-color: #f0f0f0;
			}
		}

		.post-time { font-size: 22rpx; color: #ccc; margin-top: 12rpx; display: block; }
	}

	.empty-box { text-align: center; padding: 50rpx 0; .empty-txt { font-size: 26rpx; color: #ccc; } }
}

/* Modal 遮罩层 */
.modal-mask {
	position: fixed;
	top: 0; left: 0; right: 0; bottom: 0;
	background-color: rgba(0, 0, 0, 0.5);
	display: flex;
	align-items: center;
	justify-content: center;
	z-index: 999;

	.modal-content {
		width: 620rpx;
		background-color: #ffffff;
		border-radius: 24rpx;
		padding: 36rpx;
		box-sizing: border-box;

		.modal-header {
			display: flex;
			justify-content: space-between;
			align-items: center;
			margin-bottom: 30rpx;

			.modal-title { font-size: 32rpx; font-weight: bold; color: #222; }
			.close-btn { font-size: 32rpx; color: #aaa; padding: 10rpx; }
		}

		.form-item {
			margin-bottom: 24rpx;

			.form-label { font-size: 26rpx; font-weight: 500; color: #666; margin-bottom: 12rpx; display: block; }

			.form-input {
				height: 72rpx;
				background-color: #f5f6f7;
				border-radius: 12rpx;
				padding: 0 20rpx;
				font-size: 28rpx;
				color: #333;
			}

			.form-textarea {
				width: 100%;
				height: 140rpx;
				background-color: #f5f6f7;
				border-radius: 12rpx;
				padding: 16rpx 20rpx;
				font-size: 28rpx;
				color: #333;
				box-sizing: border-box;
			}
		}

		.avatar-item {
			display: flex;
			align-items: center;
			justify-content: space-between;

			.avatar-wrapper {
				display: flex;
				align-items: center;
				gap: 16rpx;

				.edit-avatar { width: 90rpx; height: 90rpx; border-radius: 50%; background-color: #eee; }
				.avatar-tip { font-size: 24rpx; color: #007aff; }
			}
		}

		.modal-footer {
			display: flex;
			gap: 20rpx;
			margin-top: 36rpx;

			button {
				flex: 1;
				height: 72rpx;
				line-height: 72rpx;
				border-radius: 36rpx;
				font-size: 26rpx;
				border: none;
				&::after { border: none; }
			}

			.btn-cancel { background-color: #f0f2f5; color: #666; }
			.btn-confirm { background-color: #007aff; color: #ffffff; font-weight: bold; }
		}
	}
}
</style>