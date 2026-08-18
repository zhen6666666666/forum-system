<template>
	<view class="container">
		<!-- 1. 标题输入框 -->
		<view class="input-card">
			<input 
				class="title-input" 
				type="text" 
				v-model="form.title" 
				placeholder="有个惊天大瓜？写个标题吧..." 
				maxlength="50"
			/>
		</view>

		<!-- 2. 正文输入框 -->
		<view class="input-card">
			<textarea 
				class="content-textarea" 
				v-model="form.content" 
				placeholder="尽情吐槽吧，理性发言更酷哦~" 
				maxlength="1000"
			/>
		</view>

		<!-- 3. 下拉框选择发布板块 -->
		<view class="section-box">
			<view class="section-title">
				<text class="title-txt">选择发布板块</text>
				<text class="sub-txt">（选填）</text>
			</view>

			<!-- 原生 Selector Picker 下拉选择器 -->
			<picker 
				mode="selector" 
				:range="pickerBoardList" 
				range-key="name" 
				:value="boardIndex" 
				@change="onBoardChange"
			>
				<view class="dropdown-box">
					<view class="selected-info">
						<text :class="['dropdown-text', { 'is-placeholder': form.boardId === null }]">
							{{ currentBoardName }}
						</text>
					</view>
					<text class="arrow-icon">▼</text>
				</view>
			</picker>
		</view>

		<!-- 4. 添加图片 -->
		<view class="section-box">
			<view class="section-title">
				<text class="title-txt">添加图片</text>
				<text class="sub-txt">（选填）</text>
			</view>

			<view class="media-grid">
				<!-- 已选图片预览 -->
				<view class="img-item" v-for="(img, index) in imageList" :key="index">
					<image class="preview-img" :src="img" mode="aspectFill" @click="previewImage(index)"></image>
					<view class="del-btn" @click="deleteImage(index)">✕</view>
				</view>

				<!-- 上传触发框 -->
				<view class="upload-btn" v-if="imageList.length < 9" @click="chooseImages">
					<text class="plus">+</text>
					<text class="tip">选择照片</text>
				</view>
			</view>
		</view>

		<!-- 5. 添加文档附件 -->
		<view class="section-box">
			<view class="section-title">
				<text class="title-txt">添加文档附件</text>
				<!-- 💡 已更新提示文案 -->
				<text class="sub-txt">（选填，仅支持 PDF 格式）</text>
			</view>

			<view class="file-list-box">
				<!-- 已上传文件卡片 -->
				<view 
					class="file-item" 
					v-for="(file, index) in fileList" 
					:key="index"
					@click="previewAndDownloadFile(file.url, file.name)"
				>
					<text class="file-icon">📄</text>
					<view class="file-info">
						<text class="file-name">{{ file.name }}</text>
						<text class="file-tip">点击预览文件</text>
					</view>
					<view class="del-file-btn" @click.stop="deleteFile(index)">✕</view>
				</view>

				<!-- 文件上传触发按钮：已修正方法名定义为 chooseFile -->
				<view class="upload-file-btn" @click="chooseFile">
					<text class="plus-icon">📁</text>
					<text class="btn-txt">选择 PDF 文档</text>
				</view>
			</view>
		</view>

		<!-- 6. 发布/重新提交大按钮 -->
		<view class="submit-btn-box">
			<button class="submit-btn" :loading="submitting" @click="submitPost">
				{{ isEdit ? '重新提交审核' : '发布吐槽' }}
			</button>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			isGuest: false,        // 💡 标识是否为游客
			isEdit: false,
			postId: null,
			submitting: false,
			form: {
				title: '',
				content: '',
				boardId: null
			},
			boardList: [],
			imageList: [],
			fileList: []
		};
	},
	computed: {
		pickerBoardList() {
			return [{ id: null, name: '不指定板块' }, ...this.boardList];
		},
		boardIndex() {
			const index = this.pickerBoardList.findIndex(item => item.id === this.form.boardId);
			return index >= 0 ? index : 0;
		},
		currentBoardName() {
			const current = this.pickerBoardList[this.boardIndex];
			return current ? current.name : '不指定板块';
		}
	},
	async onLoad(options) {
		// 💡 1. 加载页面时先校验是否为游客
		if (!this.checkAuth('发布内容需要先登录账号哦~')) {
			this.isGuest = true;
			return; // 未登录时不继续拉取数据
		}

		// 先加载板块列表，保证下拉框数据准备完毕
		await this.fetchBoardList();

		if (options.boardId) {
			this.form.boardId = Number(options.boardId);
		}

		const targetId = options.id || options.postId;
		if (targetId) {
			this.isEdit = true;
			this.postId = targetId;
			uni.setNavigationBarTitle({ title: '重新编辑吐槽' });
			this.loadOriginalPost(targetId);
		}
	},
	methods: {
		// 💡 统一登录权限拦截校验器
		checkAuth(tipMessage = '请先登录后再进行此操作') {
			const token = uni.getStorageSync('token');
			if (!token) {
				uni.showModal({
					title: '提示',
					content: tipMessage,
					confirmText: '去登录',
					cancelText: '返回',
					success: (res) => {
						if (res.confirm) {
							// 💡 跳转到你的登录页面
							uni.navigateTo({ url: '/pages/login/login' });
						} else {
							// 点击取消则返回上一页
							uni.navigateBack();
						}
					}
				});
				return false;
			}
			return true;
		},

		async fetchBoardList() {
			try {
				const res = await this.$request({
					url: '/board/list',
					method: 'GET'
				});
				if (res.code === 200 && Array.isArray(res.data)) {
					this.boardList = res.data;
				} else if (Array.isArray(res)) {
					this.boardList = res;
				}
			} catch (e) {
				console.error('获取板块列表失败:', e);
			}
		},

		async loadOriginalPost(id) {
			try {
				uni.showLoading({ title: '加载原帖中...' });
				const res = await this.$request({
					url: `/post/detail?id=${id}`,
					method: 'GET'
				});
				uni.hideLoading();

				if (res.code === 200 && res.data) {
					const post = res.data;
					this.form.title = post.title || '';
					this.form.content = post.content || '';
					this.form.boardId = post.boardId || null;

					if (post.mediaUrls) {
						try {
							if (post.mediaUrls.startsWith('[')) {
								this.imageList = JSON.parse(post.mediaUrls);
							} else {
								this.imageList = post.mediaUrls.split(',').filter(u => u.trim() !== '');
							}
						} catch (e) {
							this.imageList = [];
						}
					}

					this.fileList = [];
					if (post.fileUrls) {
						try {
							if (post.fileUrls.startsWith('[')) {
								this.fileList = JSON.parse(post.fileUrls);
							}
						} catch (e) {
							console.error('解析 fileUrls 失败', e);
						}
					} else if (post.fileUrl) {
						this.fileList.push({
							name: post.fileName || '附件文档.pdf',
							url: post.fileUrl
						});
					}
				}
			} catch (e) {
				uni.hideLoading();
				uni.showToast({ title: '加载原帖失败', icon: 'none' });
			}
		},

		onBoardChange(e) {
			const selectedIdx = e.detail.value;
			const selectedBoard = this.pickerBoardList[selectedIdx];
			this.form.boardId = selectedBoard ? selectedBoard.id : null;
		},

		chooseImages() {
			// 💡 增加游客校验
			if (!this.checkAuth()) return;

			uni.chooseImage({
				count: 9 - this.imageList.length,
				sizeType: ['compressed'],
				sourceType: ['album', 'camera'],
				success: (res) => {
					res.tempFilePaths.forEach(filePath => {
						this.uploadSingleFile(filePath, 'image');
					});
				}
			});
		},

		chooseFile() {
			// 💡 增加游客校验
			if (!this.checkAuth()) return;

			// #ifdef H5
			uni.chooseFile({
				count: 1,
				extension: ['.pdf'],
				success: (res) => {
					const file = res.tempFiles[0];
					if (!file.name.toLowerCase().endsWith('.pdf')) {
						return uni.showToast({ title: '仅支持上传 PDF 格式文件', icon: 'none' });
					}
					this.uploadSingleFile(file.path, 'file', file.name);
				}
			});
			// #endif

			// #ifndef H5
			wx.chooseMessageFile({
				count: 1,
				type: 'file',
				extension: ['pdf'],
				success: (res) => {
					const file = res.tempFiles[0];
					if (!file.name.toLowerCase().endsWith('.pdf')) {
						return uni.showToast({ title: '仅支持上传 PDF 格式文件', icon: 'none' });
					}
					this.uploadSingleFile(file.path, 'file', file.name);
				}
			});
			// #endif
		},

		uploadSingleFile(filePath, type = 'image', fileName = '') {
			const isImage = type === 'image';
			uni.showLoading({ title: isImage ? '图片上传中...' : '文件上传中...' });
			
			const uploadUrl = isImage 
				? 'http://localhost:8080/upload/image' 
				: 'http://localhost:8080/upload/file';

			uni.uploadFile({
				url: uploadUrl,
				filePath: filePath,
				name: 'file',
				formData: { 'fileName': fileName },
				header: { 'token': uni.getStorageSync('token') || '' },
				success: (uploadRes) => {
					uni.hideLoading();
					try {
						let res = JSON.parse(uploadRes.data);
						let rawData = res.data || res;
						let url = typeof rawData === 'object' ? rawData.url : rawData;

						if ((res.code === 200 || res.statusCode === 200) && url) {
							if (isImage) {
								this.imageList.push(url);
							} else {
								this.fileList.push({ name: fileName || '附件文档.pdf', url: url });
							}
							uni.showToast({ title: '上传成功', icon: 'success' });
						} else {
							let errorMsg = res.msg || '上传失败';
							uni.showToast({ title: errorMsg, icon: 'none' });
						}
					} catch (e) {
						uni.showToast({ title: '解析响应异常', icon: 'none' });
					}
				},
				fail: () => {
					uni.hideLoading();
					uni.showToast({ title: '网络上传失败', icon: 'none' });
				}
			});
		},

		deleteImage(index) {
			this.imageList.splice(index, 1);
		},

		deleteFile(index) {
			this.fileList.splice(index, 1);
		},

		previewImage(index) {
			uni.previewImage({
				current: index,
				urls: this.imageList
			});
		},

		previewAndDownloadFile(url, fileName) {
			if (!url) {
				return uni.showToast({ title: '文件地址无效', icon: 'none' });
			}

			// #ifdef H5
			window.open(url, '_blank');
			// #endif

			// #ifndef H5
			uni.showLoading({ title: '正在加载 PDF...' });
			uni.downloadFile({
				url: url,
				success: (res) => {
					uni.hideLoading();
					if (res.statusCode === 200) {
						uni.openDocument({
							filePath: res.tempFilePath,
							fileType: 'pdf',
							showMenu: true,
							fail: () => uni.showToast({ title: '预览 PDF 失败', icon: 'none' })
						});
					} else {
						uni.showToast({ title: '文件加载失败', icon: 'none' });
					}
				},
				fail: () => {
					uni.hideLoading();
					uni.showToast({ title: '网络下载异常', icon: 'none' });
				}
			});
			// #endif
		},

		async submitPost() {
			// 💡 提交前增加游客校验
			if (!this.checkAuth('提交内容需要先登录哦~')) return;

			if (!this.form.title.trim()) {
				return uni.showToast({ title: '写个吸引人的标题吧！', icon: 'none' });
			}
			if (!this.form.content.trim()) {
				return uni.showToast({ title: '吐槽内容不能为空哦！', icon: 'none' });
			}

			this.submitting = true;
			try {
				const apiUrl = this.isEdit ? '/post/update' : '/post/publish';

				const payload = {
					title: this.form.title,
					content: this.form.content,
					boardId: this.form.boardId,
					mediaUrls: this.imageList.length > 0 ? JSON.stringify(this.imageList) : null,
					fileUrls: this.fileList.length > 0 ? JSON.stringify(this.fileList) : null,
					fileUrl: this.fileList.length > 0 ? this.fileList[0].url : null,
					fileName: this.fileList.length > 0 ? this.fileList[0].name : null
				};

				if (this.isEdit) {
					payload.id = this.postId;
				}

				const res = await this.$request({
					url: apiUrl,
					method: 'POST',
					data: payload
				});

				let code = res.code || (res.data && res.data.code);
				if (code === 200) {
					const successTip = this.isEdit ? '已重新提交审核！' : '发布成功，等待审核！';
					uni.showToast({ title: successTip, icon: 'success' });
					setTimeout(() => {
						uni.navigateBack();
					}, 1200);
				} else {
					let msg = res.msg || (res.data && res.data.msg) || '提交失败';
					uni.showToast({ title: msg, icon: 'none' });
				}
			} catch (err) {
				uni.showToast({ title: '网络开小差了', icon: 'none' });
			} finally {
				this.submitting = false;
			}
		}
	}
};
</script>

<style lang="scss">
page {
	background-color: #ffffff;
}

.container {
	padding: 30rpx;
	padding-bottom: 80rpx;
}

/* 输入框区域 */
.input-card {
	margin-bottom: 30rpx;

	.title-input {
		font-size: 36rpx;
		font-weight: bold;
		color: #111111;
		height: 90rpx;
		border-bottom: 1rpx solid #f0f0f0;
	}

	.content-textarea {
		width: 100%;
		height: 280rpx;
		font-size: 30rpx;
		color: #333333;
		line-height: 1.6;
		padding-top: 10rpx;
		box-sizing: border-box;
	}
}

/* 通用分区标题 */
.section-box {
	margin-top: 40rpx;

	.section-title {
		margin-bottom: 20rpx;

		.title-txt {
			font-size: 28rpx;
			font-weight: bold;
			color: #333333;
		}

		.sub-txt {
			font-size: 24rpx;
			color: #999999;
		}
	}
}

/* 下拉框选择 */
.dropdown-box {
	display: flex;
	align-items: center;
	justify-content: space-between;
	background-color: #f7f8fa;
	border: 1rpx solid #e8e8e8;
	border-radius: 16rpx;
	padding: 24rpx 28rpx;
	transition: all 0.2s;

	&:active {
		background-color: #f0f1f4;
	}

	.selected-info {
		display: flex;
		align-items: center;
		flex: 1;
		overflow: hidden;

		.dropdown-text {
			font-size: 28rpx;
			color: #333333;
			font-weight: 500;
			white-space: nowrap;
			overflow: hidden;
			text-overflow: ellipsis;

			&.is-placeholder {
				color: #888888;
				font-weight: normal;
			}
		}
	}

	.arrow-icon {
		font-size: 22rpx;
		color: #999999;
		margin-left: 20rpx;
	}
}

/* 图片上传网格 */
.media-grid {
	display: grid;
	grid-template-columns: repeat(3, 1fr);
	gap: 20rpx;

	.img-item {
		position: relative;
		width: 100%;
		height: 210rpx;
		border-radius: 16rpx;
		overflow: hidden;

		.preview-img {
			width: 100%;
			height: 100%;
		}

		.del-btn {
			position: absolute;
			top: 8rpx;
			right: 8rpx;
			width: 38rpx;
			height: 38rpx;
			background: rgba(0, 0, 0, 0.5);
			color: #ffffff;
			border-radius: 50%;
			text-align: center;
			line-height: 38rpx;
			font-size: 22rpx;
		}
	}

	.upload-btn {
		height: 210rpx;
		background: #f7f8fa;
		border: 2rpx dashed #d9d9d9;
		border-radius: 16rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;

		.plus {
			font-size: 50rpx;
			color: #999999;
			line-height: 1;
		}

		.tip {
			font-size: 22rpx;
			color: #999999;
			margin-top: 10rpx;
		}

		&:active {
			background: #eee;
		}
	}
}

/* 文件上传样式列表 */
.file-list-box {
	.file-item {
		display: flex;
		align-items: center;
		background-color: #f7f8fa;
		border: 1rpx solid #e8e8e8;
		border-radius: 16rpx;
		padding: 20rpx 24rpx;
		margin-bottom: 16rpx;

		.file-icon {
			font-size: 40rpx;
			margin-right: 16rpx;
		}

		.file-info {
			flex: 1;
			min-width: 0;

			.file-name {
				font-size: 26rpx;
				color: #333333;
				font-weight: 500;
				display: block;
				overflow: hidden;
				text-overflow: ellipsis;
				white-space: nowrap;
			}

			.file-tip {
				font-size: 20rpx;
				color: #007aff;
				margin-top: 4rpx;
				display: block;
			}
		}

		.del-file-btn {
			font-size: 28rpx;
			color: #999999;
			padding: 10rpx 16rpx;
		}
	}

	.upload-file-btn {
		display: flex;
		align-items: center;
		justify-content: center;
		height: 84rpx;
		background-color: #f0f7ff;
		border: 1rpx dashed #91caff;
		border-radius: 16rpx;
		color: #007aff;

		.plus-icon {
			font-size: 32rpx;
			margin-right: 12rpx;
		}

		.btn-txt {
			font-size: 26rpx;
			font-weight: bold;
		}

		&:active {
			background-color: #e6f4ff;
		}
	}
}

/* 发布按钮 */
.submit-btn-box {
	margin-top: 60rpx;

	.submit-btn {
		background: #007aff;
		color: #ffffff;
		font-size: 32rpx;
		font-weight: bold;
		height: 90rpx;
		line-height: 90rpx;
		border-radius: 45rpx;
		box-shadow: 0 8rpx 20rpx rgba(0, 122, 255, 0.35);

		&::after {
			border: none;
		}

		&:active {
			opacity: 0.9;
		}
	}
}
</style>