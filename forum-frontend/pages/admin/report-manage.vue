<template>
	<view class="report-manage-container">
		<!-- 顶部状态切换 Tab -->
		<view class="tab-header">
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 'PENDING' }" 
				@click="switchTab('PENDING')"
			>待处理</view>
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 'PROCESSED' }" 
				@click="switchTab('PROCESSED')"
			>已受理</view>
			<view 
				class="tab-item" 
				:class="{ active: currentTab === 'REJECTED' }" 
				@click="switchTab('REJECTED')"
			>已驳回</view>
		</view>

		<!-- 举报列表 -->
		<scroll-view scroll-y class="report-list">
			<view class="report-card" v-for="item in reportList" :key="item.id">
				<!-- 举报卡片头部信息 -->
				<view class="report-header">
					<text class="report-id">举报单号 #{{ item.id }}</text>
					<text class="status-badge" :class="getStatusClass(item.status)">
						{{ formatStatusText(item.status) }}
					</text>
				</view>

				<!-- 被举报的帖子预览区 -->
				<view class="post-preview-box" @click="goToPostDetail(item.postId)">
					<text class="post-title">被举报帖子：{{ item.postTitle || '帖子标题' }}</text>
					<text class="post-content">{{ item.postContent || '暂无内容预览' }}</text>
					<text class="post-author">发布者：{{ item.postAuthor || '未知用户' }}</text>
				</view>

				<!-- 举报详细原因 -->
				<view class="report-reason-box">
					<view class="reason-title">🚨 举报原因：</view>
					<view class="reason-text">{{ item.reason || '无具体说明' }}</view>
					<view class="reporter-info">
						<text>举报人：{{ item.reporterName || '匿名' }}</text>
						<text class="time">{{ formatTime(item.createTime) }}</text>
					</view>
				</view>

				<!-- 仅待处理状态显示操作按钮 -->
				<view class="action-btn-group" v-if="isPending(item.status)">
					<button class="btn btn-accept" @click="handleReport(item, 'ACCEPT')">
						举报受理 (驳回帖子)
					</button>
					<button class="btn btn-reject" @click="handleReport(item, 'REJECT')">
						举报驳回 (保留帖子)
					</button>
				</view>
			</view>

			<!-- 空状态提示 -->
			<view v-if="reportList.length === 0" class="empty-tip">
				暂无 {{ getTabName(currentTab) }} 的举报记录~
			</view>
		</scroll-view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			currentTab: 'PENDING', // PENDING: 待处理, PROCESSED: 已处理, REJECTED: 已驳回
			reportList: []
		};
	},
	onShow() {
		this.fetchReportList();
	},
	methods: {
		// 判断是否为待处理状态（支持字符串与数字类型）
		isPending(status) {
			return status === 'PENDING' || status === 0 || status === '0';
		},

		// 格式化状态显示文字
		formatStatusText(status) {
			if (this.isPending(status)) return '待处理';
			if (status === 'PROCESSED' || status === 1 || status === '1') return '已处理';
			if (status === 'REJECTED' || status === 2 || status === '2') return '已驳回';
			return '待处理';
		},

		// 获取 Tab 中文名
		getTabName(tab) {
			const map = {
				'PENDING': '待处理',
				'PROCESSED': '已处理',
				'REJECTED': '已驳回'
			};
			return map[tab] || '待处理';
		},

		// 动态获取状态标签 CSS
		getStatusClass(status) {
			if (this.isPending(status)) return 'pending';
			if (status === 'PROCESSED' || status === 1 || status === '1') return 'processed';
			if (status === 'REJECTED' || status === 2 || status === '2') return 'rejected';
			return 'pending';
		},

		// 格式化 ISO 时间字符串为标准时间
		formatTime(timeStr) {
			if (!timeStr) return '刚刚';
			return String(timeStr).replace('T', ' ').substring(0, 19);
		},

		// 切换 Tab
		switchTab(status) {
			this.currentTab = status;
			this.fetchReportList();
		},

		// 获取举报列表
		async fetchReportList() {
			uni.showLoading({ title: '加载中...' });
			try {
				const res = await this.$request({
					url: `/admin/report/list?status=${this.currentTab}`,
					method: 'GET'
				});
				if (res.code === 200) {
					this.reportList = res.data || [];
				} else {
					this.reportList = [];
				}
			} catch (err) {
				console.error('拉取举报列表失败:', err);
				this.reportList = [];
			} finally {
				uni.hideLoading();
			}
		},

		// 处理举报确认框
		handleReport(item, actionType) {
			const isAccept = actionType === 'ACCEPT';
			const title = isAccept ? '确认举报受理？' : '确认举报驳回？';
			const content = isAccept 
				? '受理后原帖子将被下架并通知作者重新编辑，举报单状态变为【已处理】。' 
				: '驳回后原帖子将正常展示，举报单状态变为【已驳回】。';

			uni.showModal({
				title: title,
				content: content,
				confirmColor: isAccept ? '#ff4d4f' : '#007aff',
				success: (res) => {
					if (res.confirm) {
						this.submitReportProcess(item.id, item.postId, actionType);
					}
				}
			});
		},

		// 发送处理请求到后端
		async submitReportProcess(reportId, postId, actionType) {
			uni.showLoading({ title: '正在处理...' });
			try {
				const res = await this.$request({
					url: '/admin/report/process',
					method: 'POST',
					data: {
						reportId: reportId,
						postId: postId,
						action: actionType
					}
				});
				if (res.code === 200) {
					uni.showToast({
						title: actionType === 'ACCEPT' ? '已受理并驳回原贴' : '已驳回该举报',
						icon: 'success'
					});
					this.fetchReportList();
				} else {
					uni.showToast({ title: res.msg || '处理失败', icon: 'none' });
				}
			} catch (err) {
				console.error('处理举报失败:', err);
				uni.showToast({ title: '服务器开小差了，请重试', icon: 'none' });
			} finally {
				uni.hideLoading();
			}
		},

		// 查看原帖子详情
		goToPostDetail(postId) {
			if (!postId) return;
			uni.navigateTo({
				url: `/pages/detail/detail?id=${postId}`
			});
		}
	}
}
</script>

<style lang="scss">
page { background-color: #f4f6fa; }

.report-manage-container {
	padding: 20rpx;
}

.tab-header {
	height: 88rpx;
	background-color: #ffffff;
	display: flex;
	border-radius: 16rpx;
	margin-bottom: 20rpx;
	box-shadow: 0 2rpx 8rpx rgba(0,0,0,0.02);
	
	.tab-item {
		flex: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 28rpx;
		color: #666;
		position: relative;
		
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

.report-card {
	background-color: #ffffff;
	border-radius: 20rpx;
	padding: 28rpx;
	margin-bottom: 20rpx;
	box-shadow: 0 2rpx 10rpx rgba(0,0,0,0.03);

	.report-header {
		display: flex;
		justify-content: space-between;
		align-items: center;
		margin-bottom: 16rpx;

		.report-id {
			font-size: 24rpx;
			color: #888;
		}

		.status-badge {
			font-size: 22rpx;
			padding: 4rpx 16rpx;
			border-radius: 20rpx;
			
			&.pending { background: #fffbe6; color: #faad14; border: 1rpx solid #ffe58f; }
			&.processed { background: #f6ffed; color: #52c41a; border: 1rpx solid #b7eb8f; }
			&.rejected { background: #fff1f0; color: #ff4d4f; border: 1rpx solid #ffa39e; }
		}
	}

	.post-preview-box {
		background-color: #f8f9fa;
		padding: 20rpx;
		border-radius: 12rpx;
		border-left: 6rpx solid #007aff;
		margin-bottom: 20rpx;

		.post-title {
			font-size: 28rpx;
			font-weight: bold;
			color: #333;
			display: block;
			margin-bottom: 8rpx;
		}

		.post-content {
			font-size: 24rpx;
			color: #666;
			display: block;
			margin-bottom: 12rpx;
			line-clamp: 2;
			overflow: hidden;
		}

		.post-author {
			font-size: 22rpx;
			color: #999;
		}
	}

	.report-reason-box {
		margin-bottom: 24rpx;

		.reason-title {
			font-size: 26rpx;
			font-weight: bold;
			color: #ff4d4f;
			margin-bottom: 6rpx;
		}

		.reason-text {
			font-size: 26rpx;
			color: #444;
			line-height: 1.4;
			background: #fff5f5;
			padding: 14rpx;
			border-radius: 8rpx;
		}

		.reporter-info {
			display: flex;
			justify-content: space-between;
			font-size: 22rpx;
			color: #999;
			margin-top: 12rpx;
		}
	}

	.action-btn-group {
		display: flex;
		gap: 20rpx;

		.btn {
			flex: 1;
			height: 72rpx;
			line-height: 72rpx;
			font-size: 26rpx;
			border-radius: 36rpx;
			border: none;

			&::after { border: none; }

			&.btn-accept {
				background-color: #ff4d4f;
				color: #ffffff;
			}

			&.btn-reject {
				background-color: #f0f2f5;
				color: #555555;
			}
		}
	}
}

.empty-tip {
	text-align: center;
	padding: 100rpx 0;
	color: #bbb;
	font-size: 26rpx;
}
</style>