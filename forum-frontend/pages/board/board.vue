<template>
	<view class="container">
		<!-- 顶部标题与新建按钮区 -->
		<view class="header-box">
			<view class="header-left">
				<text class="page-title">探索板块</text>
				<text class="page-sub">选择感兴趣的圈子，参与讨论吧~</text>
			</view>
			<!-- 管理员可见创建按钮 -->
			<button v-if="isAdmin" class="add-btn" @click="openModal">+ 创建板块</button>
		</view>

		<!-- 板块网格展示区 -->
		<view class="board-grid" v-if="boardList.length > 0">
			<view 
				class="board-card" 
				v-for="item in boardList" 
				:key="item.id" 
				@click="goToBoardDetail(item.id)"
			>
				<text v-if="isAdmin" class="delete-btn" @click.stop="confirmDelete(item)">✕</text>
				<image class="board-icon" :src="item.icon || 'https://cdn-icons-png.flaticon.com/512/3898/3898182.png'" mode="aspectFill"></image>
				<view class="board-info">
					<text class="board-name">{{ item.name }}</text>
					<text class="board-desc">{{ item.description || '暂无板块简介' }}</text>
					<view class="board-tag">
						<text class="tag-text">合计：{{ item.postCount || 0 }} 篇</text>
					</view>
				</view>
			</view>
		</view>

		<!-- 空状态兜底 -->
		<view class="empty-box" v-else>
			<text class="empty-text">暂无可用板块{{ isAdmin ? '，点击右上角创建一个吧~' : '' }}</text>
		</view>

		<!-- 新建板块弹窗 -->
		<view class="modal-mask" v-if="showModal" @click.self="closeModal">
			<view class="modal-content">
				<view class="modal-header">
					<text class="modal-title">创建新板块</text>
					<text class="modal-close" @click="closeModal">✕</text>
				</view>
				<view class="modal-body">
					<view class="input-item">
						<text class="label">板块名称 <text class="required">*</text></text>
						<input class="input" v-model="form.name" placeholder="请输入板块名称" maxlength="15" />
					</view>
					<view class="input-item">
						<text class="label">板块简介</text>
						<textarea class="textarea" v-model="form.description" placeholder="简单描述一下这个板块的主题吧..." maxlength="100" />
					</view>
					<view class="input-item">
						<text class="label">板块图标</text>
						<view class="icon-uploader" @click="chooseIcon">
							<image v-if="form.icon" class="preview-img" :src="form.icon" mode="aspectFill"></image>
							<view v-else class="upload-placeholder">
								<text class="plus">+</text>
								<text class="tip">上传图片</text>
							</view>
						</view>
					</view>
				</view>
				<view class="modal-footer">
					<button class="btn btn-cancel" @click="closeModal">取消</button>
					<button class="btn btn-submit" :loading="submitting" @click="submitBoard">立即创建</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			boardList: [],
			showModal: false,
			submitting: false,
			form: {
				name: '',
				description: '',
				icon: ''
			},
			isAdmin: false
		};
	},
	onShow() {
		this.checkAdminStatus();
		this.fetchBoards();
	},
	methods: {
		// ✅ 1. 优化管理员权限判定，兼顾 role 和 userType 字段
		checkAdminStatus() {
			try {
				const info = uni.getStorageSync('userInfo') || uni.getStorageSync('user') || {};
				const user = info.user || info;
				const role = user ? (user.role || user.userType) : null;
				
				this.isAdmin = !!role && (String(role) === '1' || String(role).toUpperCase() === 'ADMIN');
			} catch (e) {
				this.isAdmin = false;
			}
		},

		// ✅ 2. 获取所有板块列表
		async fetchBoards() {
			try {
				const res = await this.$request({
					url: '/board/list',
					method: 'GET'
				});
				let listData = [];
				if (res && res.code === 200) {
					listData = res.data;
				} else if (res && res.data && res.data.code === 200) {
					listData = res.data.data;
				}
				if (Array.isArray(listData)) {
					this.boardList = listData;
				}
			} catch (e) {
				uni.showToast({ title: '加载板块失败', icon: 'none' });
			}
		},

		// 3. 打开与关闭弹窗
		openModal() {
			this.form = { name: '', description: '', icon: '' };
			this.showModal = true;
		},
		closeModal() {
			this.showModal = false;
		},

		// 4. 提交创建板块
		async submitBoard() {
			if (!this.form.name.trim()) {
				return uni.showToast({ title: '请输入板块名称', icon: 'none' });
			}

			this.submitting = true;
			try {
				const res = await this.$request({
					url: '/board/add',
					method: 'POST',
					data: {
						name: this.form.name.trim(),
						description: this.form.description.trim(),
						icon: this.form.icon
					}
				});

				let code = res.code || (res.data && res.data.code);
				if (code === 200) {
					uni.showToast({ title: '创建成功！', icon: 'success' });
					this.closeModal();
					this.fetchBoards(); // 刷新列表
				} else {
					let msg = res.msg || (res.data && res.data.msg) || '创建失败';
					uni.showToast({ title: msg, icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			} finally {
				this.submitting = false;
			}
		},

		// ✅ 5. 选择图标上传（动态拼装接口基地址，避免硬编码地址失效）
		chooseIcon() {
			uni.chooseImage({
				count: 1,
				sizeType: ['compressed'],
				sourceType: ['album', 'camera'],
				success: (chooseRes) => {
					const tempFilePath = chooseRes.tempFilePaths[0];
					uni.showLoading({ title: '上传中...' });

					// 取出全局请求的 baseURL（如有），否则降级使用当前 Host 或配置路径
					const baseUrl = (this.$request && this.$request.baseUrl) || 'http://localhost:8080';

					uni.uploadFile({
						url: `${baseUrl}/upload/image`,
						filePath: tempFilePath,
						name: 'file',
						header: {
							'token': uni.getStorageSync('token') || ''
						},
						success: (uploadRes) => {
							uni.hideLoading();
							try {
								let res = typeof uploadRes.data === 'string' ? JSON.parse(uploadRes.data) : uploadRes.data;
								let code = res.code || (res.data && res.data.code);
								let url = res.data || (res.data && res.data.url);

								if (code === 200 || res.statusCode === 200) {
									this.form.icon = typeof res.data === 'string' ? res.data : url;
									uni.showToast({ title: '上传成功', icon: 'success' });
								} else {
									uni.showToast({ title: res.msg || '上传失败', icon: 'none' });
								}
							} catch (e) {
								uni.showToast({ title: '解析数据失败', icon: 'none' });
							}
						},
						fail: () => {
							uni.hideLoading();
							uni.showToast({ title: '上传失败，检查网络', icon: 'none' });
						}
					});
				}
			});
		},

		// 6. 删除板块
		confirmDelete(board) {
			uni.showModal({
				title: '删除确认',
				content: `确定要删除板块【${board.name}】吗？删除后不可恢复！`,
				confirmColor: '#ff4d4f',
				success: async (res) => {
					if (res.confirm) {
						try {
							const resp = await this.$request({
								url: `/board/delete?id=${board.id}`,
								method: 'POST'
							});

							let code = resp.code || (resp.data && resp.data.code);
							if (code === 200) {
								uni.showToast({ title: '删除成功！', icon: 'success' });
								this.fetchBoards(); // 刷新列表
							} else {
								let msg = resp.msg || (resp.data && resp.data.msg) || '无权删除板块';
								uni.showToast({ title: msg, icon: 'none' });
							}
						} catch (err) {
							uni.showToast({ title: '请求失败', icon: 'none' });
						}
					}
				}
			});
		},

		// 7. 跳转详情页
		goToBoardDetail(boardId) {
			uni.navigateTo({
				url: `/pages/board/detail?id=${boardId}`
			});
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

.header-box {
	display: flex;
	justify-content: space-between;
	align-items: center;
	margin-bottom: 30rpx;

	.header-left {
		.page-title {
			font-size: 40rpx;
			font-weight: bold;
			color: #111;
			display: block;
		}
		.page-sub {
			font-size: 24rpx;
			color: #888;
			margin-top: 6rpx;
			display: block;
		}
	}

	.add-btn {
		background: #007aff;
		color: #ffffff;
		font-size: 26rpx;
		font-weight: bold;
		padding: 0 24rpx;
		height: 64rpx;
		line-height: 64rpx;
		border-radius: 32rpx;
		box-shadow: 0 4rpx 12rpx rgba(0, 122, 255, 0.3);
		margin: 0;

		&:active {
			opacity: 0.8;
		}
	}
}

/* 布局卡片 */
.board-grid {
	display: grid;
	grid-template-columns: repeat(2, 1fr);
	gap: 20rpx;
}

.board-card {
	position: relative;
	background: #ffffff;
	border-radius: 20rpx;
	padding: 24rpx;
	display: flex;
	flex-direction: column;
	align-items: center;
	text-align: center;
	box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.02);

	&:active {
		transform: scale(0.98);
		background-color: #f9f9f9;
	}

	.delete-btn {
		position: absolute;
		top: 12rpx;
		right: 16rpx;
		font-size: 24rpx;
		color: #bbb;
		padding: 8rpx 12rpx;
		border-radius: 50%;
		line-height: 1;

		&:active {
			color: #ff4d4f;
			background-color: #fff1f0;
		}
	}

	.board-icon {
		width: 100rpx;
		height: 100rpx;
		border-radius: 50%;
		background-color: #eee;
		margin-bottom: 16rpx;
	}

	.board-info {
		width: 100%;
		display: flex;
		flex-direction: column;
		align-items: center;
	}

	.board-name {
		font-size: 30rpx;
		font-weight: bold;
		color: #222;
		margin-bottom: 8rpx;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		width: 100%;
	}

	.board-desc {
		font-size: 22rpx;
		color: #888;
		line-height: 1.4;
		height: 62rpx;
		overflow: hidden;
		text-overflow: ellipsis;
		display: -webkit-box;
		-webkit-line-clamp: 2;
		-webkit-box-orient: vertical;
		margin-bottom: 16rpx;
	}

	.board-tag {
		background: #e6f7ff;
		padding: 4rpx 16rpx;
		border-radius: 20rpx;
		.tag-text {
			font-size: 20rpx;
			color: #007aff;
			font-weight: 500;
		}
	}
}

.empty-box {
	text-align: center;
	padding: 100rpx 0;
	.empty-text {
		font-size: 26rpx;
		color: #bbb;
	}
}

/* 自定义弹窗样式 */
.modal-mask {
	position: fixed;
	top: 0;
	left: 0;
	right: 0;
	bottom: 0;
	background: rgba(0, 0, 0, 0.5);
	display: flex;
	justify-content: center;
	align-items: center;
	z-index: 999;
}

.modal-content {
	background: #ffffff;
	width: 82%;
	border-radius: 24rpx;
	padding: 36rpx;
	box-shadow: 0 10rpx 30rpx rgba(0, 0, 0, 0.15);

	.modal-header {
		display: flex;
		justify-content: space-between;
		align-items: center;
		margin-bottom: 24rpx;

		.modal-title {
			font-size: 32rpx;
			font-weight: bold;
			color: #222;
		}

		.modal-close {
			font-size: 32rpx;
			color: #aaa;
			padding: 10rpx;
		}
	}

	.modal-body {
		.input-item {
			margin-bottom: 20rpx;

			.label {
				font-size: 26rpx;
				color: #444;
				font-weight: bold;
				margin-bottom: 10rpx;
				display: block;

				.required {
					color: #ff4d4f;
				}
			}

			.input {
				background: #f5f6f8;
				border-radius: 12rpx;
				padding: 16rpx 20rpx;
				font-size: 26rpx;
				height: 70rpx;
			}

			.textarea {
				background: #f5f6f8;
				border-radius: 12rpx;
				padding: 16rpx 20rpx;
				font-size: 26rpx;
				width: 100%;
				height: 120rpx;
				box-sizing: border-box;
			}
		}

		.icon-uploader {
			width: 140rpx;
			height: 140rpx;
			background: #f5f6f8;
			border: 2rpx dashed #cccccc;
			border-radius: 20rpx;
			display: flex;
			align-items: center;
			justify-content: center;
			overflow: hidden;

			&:active {
				background: #eee;
			}

			.preview-img {
				width: 100%;
				height: 100%;
			}

			.upload-placeholder {
				display: flex;
				flex-direction: column;
				align-items: center;

				.plus {
					font-size: 48rpx;
					color: #999999;
					line-height: 1;
				}

				.tip {
					font-size: 20rpx;
					color: #999999;
					margin-top: 8rpx;
				}
			}
		}
	}

	.modal-footer {
		display: flex;
		gap: 20rpx;
		margin-top: 30rpx;

		.btn {
			flex: 1;
			height: 72rpx;
			line-height: 72rpx;
			font-size: 28rpx;
			border-radius: 36rpx;

			&.btn-cancel {
				background: #f0f2f5;
				color: #666;
			}

			&.btn-submit {
				background: #007aff;
				color: #fff;
			}
		}
	}
}
</style>