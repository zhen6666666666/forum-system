<template>
	<view class="container">
		<!-- 1. 帖子详情主体卡片 -->
		<view class="post-detail" v-if="post">
			<!-- 头部：作者信息与右侧操作按钮 -->
			<view class="user-info">
				<view class="user-info-left" @click="goToUserSpace(post.userId)">
					<image class="avatar" :src="post.avatar || '/static/default-avatar.png'" mode="aspectFill"></image>
					<view class="meta">
						<text class="username">{{ post.username }}</text>
						<text class="time">{{ formatTime(post.createTime) }}</text>
					</view>
				</view>
				
				<!-- 右侧动作区 -->
				<view class="right-action">
					<!-- 关注按钮 -->
					<button 
						v-if="!isSelf" 
						class="follow-btn" 
						:class="{ 'followed': isFollowed || isMutual }" 
						@click="handleFollowToggle"
					>
						{{ followBtnText }}
					</button>

					<!-- 更多操作（···）按钮 -->
					<view 
						v-if="canReport || canDelete" 
						class="more-btn" 
						@click="handleMoreAction"
					>
						<text class="more-icon">···</text>
					</view>
				</view>
			</view>

			<!-- 内容区 -->
			<view class="content-box">
				<!-- 标题与话题标签 -->
				<view class="title-row">
					<text class="title">{{ post.title }}</text>
					<view class="board-tag" v-if="post.boardName" @click="goToBoard(post.boardId)">
						<text class="tag-text"># {{ post.boardName }}</text>
					</view>
				</view>

				<!-- 正文 -->
				<text class="content">{{ post.content }}</text>
				
				<!-- 详情页大图展示区 -->
				<view class="media-box" v-if="postImages.length > 0">
					<image 
						class="detail-img" 
						v-for="(img, idx) in postImages" 
						:key="idx" 
						:src="img" 
						mode="widthFix"
						@click="previewImage(idx)"
					></image>
				</view>

				<!-- 详情页文档附件列表区 -->
				<view class="file-section" v-if="postFiles.length > 0">
					<view class="file-title-bar">附件列表 ({{ postFiles.length }})</view>
					<view 
						class="file-card" 
						v-for="(file, idx) in postFiles" 
						:key="idx"
					>
						<text class="file-icon">📄</text>
						<view class="file-info">
							<text class="file-name">{{ file.name || '附件文档' }}</text>
						</view>
						<view class="file-actions">
							<text class="action-btn preview-btn" @click.stop="previewFile(file.url)">在线预览</text>
							<text class="action-btn download-btn" @click.stop="downloadFile(file.url, file.name)">下载保存</text>
						</view>
					</view>
				</view>
			</view>
		</view>

		<!-- 2. 评论列表区 -->
		<view class="comment-section">
			<!-- 评论顶部标题 + 排序切换 -->
			<view class="comment-header">
				<view class="section-title">全部评论 ({{ commentList.length }})</view>
				<view class="sort-tab">
					<text 
						class="sort-item" 
						:class="{ active: commentSort === 'time' }" 
						@click="switchCommentSort('time')"
					>按时间</text>
					<text class="sort-divider">|</text>
					<text 
						class="sort-item" 
						:class="{ active: commentSort === 'like' }" 
						@click="switchCommentSort('like')"
					>按热度</text>
				</view>
			</view>

			<!-- 评论列表 -->
			<view class="comment-list" v-if="commentList.length > 0">
				<view class="comment-item" v-for="item in commentList" :key="item.id">
					<image 
						class="comment-avatar" 
						:src="item.avatar || '/static/default-avatar.png'" 
						mode="aspectFill"
						@click="goToUserSpace(item.userId)"
					></image>
					
					<view class="comment-main">
						<view class="comment-user-row">
							<view class="user-info-group">
								<text class="comment-user" @click="goToUserSpace(item.userId)">{{ item.username }}</text>
								<text class="author-badge" v-if="item.isAuthor">作者</text>
							</view>
						</view>
						
						<text class="comment-content">{{ item.content }}</text>
						
						<!-- 一级评论底部元信息与动作区 -->
						<view class="comment-footer">
							<text class="comment-time" v-if="item.createTime">{{ formatTime(item.createTime) }}</text>
							
							<view class="comment-actions">
								<!-- 回复按钮 -->
								<text class="action-btn reply-btn" @click="prepareReply(item)">回复</text>
								
								<!-- 删除按钮 -->
								<text 
									class="action-btn delete-btn" 
									v-if="canDeleteComment(item)" 
									@click="confirmDeleteComment(item.id)"
								>删除</text>
								
								<!-- 评论点赞按钮 -->
								<view class="comment-like-btn" @click="handleCommentLike(item)">
									<svg class="comment-like-icon" viewBox="0 0 24 24">
										<path 
											:fill="item.isLiked ? '#e72c1b' : 'none'" 
											:stroke="item.isLiked ? 'none' : '#999999'" 
											stroke-width="2" 
											stroke-linecap="round" 
											stroke-linejoin="round" 
											d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"
										></path>
									</svg>
									<text class="like-count" :class="{ liked: item.isLiked }">{{ item.likeCount || 0 }}</text>
								</view>
							</view>
						</view>

						<!-- 楼中楼二级回复列表 -->
						<view class="reply-list" v-if="item.replyList && item.replyList.length > 0">
							<view class="reply-item" v-for="reply in item.replyList" :key="reply.id">
								<image 
									class="reply-avatar" 
									:src="reply.avatar || '/static/default-avatar.png'" 
									mode="aspectFill"
									@click="goToUserSpace(reply.userId)"
								></image>
								<view class="reply-main">
									
									<!-- 1. 用户栏：自然流 [用户名] [作者] 回复 [@目标用户] -->
									<view class="reply-user-row">
										<text class="reply-user" @click="goToUserSpace(reply.userId)">{{ reply.username }}</text>
										<text class="author-badge" v-if="reply.isAuthor">作者</text>
										
										<!-- 优雅的内联回复关系标识 -->
										<text class="reply-tip-text" v-if="reply.targetUsername">回复</text>
										<text class="reply-target" v-if="reply.targetUsername" @click="goToUserSpace(reply.targetUserId)">@{{ reply.targetUsername }}</text>
									</view>
									
									<!-- 2. 回复正文 -->
									<view class="reply-content">
										<text>{{ reply.content }}</text>
									</view>
									
									<!-- 3. 底部操作栏 -->
									<view class="comment-footer">
										<text class="comment-time" v-if="reply.createTime">{{ formatTime(reply.createTime) }}</text>
										<view class="comment-actions">
											<text class="action-btn reply-btn" @click="prepareReply(reply, item)">回复</text>
											
											<text 
												class="action-btn delete-btn" 
												v-if="canDeleteComment(reply)" 
												@click="confirmDeleteComment(reply.id)"
											>删除</text>
											
											<view class="comment-like-btn" @click="handleCommentLike(reply)">
												<svg class="comment-like-icon" viewBox="0 0 24 24">
													<path 
														:fill="reply.isLiked ? '#e72c1b' : 'none'" 
														:stroke="reply.isLiked ? 'none' : '#999999'" 
														stroke-width="2" 
														stroke-linecap="round" 
														stroke-linejoin="round" 
														d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"
													></path>
												</svg>
												<text class="like-count" :class="{ liked: reply.isLiked }">{{ reply.likeCount || 0 }}</text>
											</view>
										</view>
									</view>
								</view>
							</view>
						</view>

					</view>
				</view>
			</view>
			<!-- 评论空状态兜底 -->
			<view v-else class="empty-comment">
				<text class="empty-txt">暂无评论，快来当第一个吐槽的人吧~</text>
			</view>
		</view>

		<!-- 3. 底部固定评论输入栏区域 -->
		<view class="bottom-bar-wrapper">
			<!-- 回复对象提示条 -->
			<view class="reply-target-bar" v-if="replyTarget">
				<text class="reply-tip">正在回复 @{{ replyTarget.username }}</text>
				<text class="cancel-reply" @click="cancelReply">✕ 取消</text>
			</view>

			<view class="comment-input-bar">
				<!-- 帖子点赞按钮 -->
				<view class="action-item" @click="handleLike">
					<view class="icon-wrapper">
						<svg class="svg-icon" viewBox="0 0 24 24">
							<path 
								:fill="post && post.isLiked ? '#e72c1b' : 'none'" 
								:stroke="post && post.isLiked ? 'none' : '#888888'" 
								stroke-width="2" 
								stroke-linecap="round" 
								stroke-linejoin="round" 
								d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"
							></path>
						</svg>
					</view>
					<text class="badge" v-if="post && post.likeCount > 0">{{ post.likeCount }}</text>
				</view>

				<!-- 帖子收藏按钮 -->
				<view class="action-item" @click="handleFavorite">
					<view class="icon-wrapper">
						<svg class="svg-icon" viewBox="0 0 24 24">
							<path 
								:fill="post && post.isFavorited ? '#ffa114' : 'none'" 
								:stroke="post && post.isFavorited ? 'none' : '#888888'" 
								stroke-width="2" 
								stroke-linecap="round" 
								stroke-linejoin="round" 
								d="M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"
							></path>
						</svg>
					</view>
					<text class="badge" v-if="post && post.favoriteCount > 0">{{ post.favoriteCount }}</text>
				</view>
				
				<input class="input" type="text" v-model="commentText" :placeholder="inputPlaceholder" />
				<button class="send-btn" @click="sendComment">发表</button>
			</view>
		</view>

		<!-- 4. 自定义举报弹窗 -->
		<view class="modal-mask" v-if="showReportModal" @click="closeReportModal">
			<view class="modal-card" @click.stop>
				<view class="modal-header">
					<text class="modal-title">举报帖子</text>
					<text class="modal-close" @click="closeReportModal">✕</text>
				</view>

				<view class="modal-body">
					<view class="section-label">请选择举报原因</view>
					<view class="reason-tags">
						<view 
							class="tag-item" 
							v-for="(item, idx) in reportReasons" 
							:key="idx" 
							:class="{ 'active': selectedReason === item }"
							@click="selectedReason = item"
						>
							{{ item }}
						</view>
					</view>

					<view class="section-label margin-top">补充详细说明（选填）</view>
					<textarea 
						class="report-textarea" 
						v-model="reportContent" 
						placeholder="请详细描述违规事实，便于管理员更快处理..." 
						maxlength="200"
					/>
				</view>

				<view class="modal-footer">
					<button class="confirm-btn" @click="submitReport">确 定</button>
				</view>
			</view>
		</view>

	</view>
</template>

<script>
export default {
	data() {
		return {
			postId: null,
			post: null,
			commentText: '',
			commentList: [],
			commentSort: 'time',
			replyTarget: null,
			currentUser: null,

			isFollowed: false,
			isFollowingMe: false, 
			isMutual: false,

			showReportModal: false,
			selectedReason: '垃圾广告',
			reportContent: '',
			reportReasons: ['垃圾广告', '违法违禁', '辱骂攻击', '涉黄涉暴', '版权侵犯', '其他原因']
		};
	},
	onShow() {
		this.updateCurrentUser();
	},
	computed: {
		isLoggedIn() {
			const token = uni.getStorageSync('token');
			return !!(token || this.currentUserId);
		},
		currentUserId() {
			return this.currentUser.id || this.currentUser.userId;
		},
		isAdmin() {
			const role = this.currentUser.role || this.currentUser.userType;
			console.log('当前用户信息:', this.currentUser);
			return String(role) === '1' || String(role).toUpperCase() === 'ADMIN';
		},
		isSelf() {
			if (!this.post) return false;
			return String(this.post.userId) === String(this.currentUserId);
		},
		canDelete() {
			if (!this.post) return false;
			return this.isSelf || this.isAdmin;
		},
		canReport() {
			if (!this.post) return false;
			return !this.isSelf && !this.isAdmin;
		},
		inputPlaceholder() {
			return this.replyTarget ? `回复 @${this.replyTarget.username}:` : '说点什么吐槽一下...';
		},
		postImages() {
			if (!this.post) return [];
			const mediaData = this.post.mediaUrls || this.post.images || this.post.imgUrls;
			if (!mediaData) return [];
			
			try {
				if (Array.isArray(mediaData)) return mediaData;
				if (typeof mediaData === 'string' && mediaData.trim() !== '') {
					const trimmed = mediaData.trim();
					if (trimmed.startsWith('[')) {
						return JSON.parse(trimmed);
					}
					return trimmed.split(',').filter(url => url.trim() !== '');
				}
				return [];
			} catch (e) {
				console.error('解析图片失败', e);
				return [];
			}
		},
		postFiles() {
			if (!this.post) return [];
		
			if (this.post.fileUrl) {
				return [{
					name: this.post.fileName || this.getFileNameFromUrl(this.post.fileUrl),
					url: this.post.fileUrl
				}];
			}
		
			const filesData = this.post.fileUrls || this.post.files || this.post.fileList || this.post.attachments;
			if (!filesData) return [];
		
			try {
				let fileArray = [];
		
				if (Array.isArray(filesData)) {
					fileArray = filesData;
				} else if (typeof filesData === 'string' && filesData.trim() !== '') {
					const trimmed = filesData.trim();
					if (trimmed.startsWith('[') || trimmed.startsWith('{')) {
						fileArray = JSON.parse(trimmed);
						if (!Array.isArray(fileArray)) fileArray = [fileArray];
					} else {
						fileArray = trimmed.split(',').filter(url => url.trim() !== '');
					}
				}
		
				return fileArray.map(item => {
					if (typeof item === 'string') {
						return {
							name: this.getFileNameFromUrl(item),
							url: item
						};
					} else if (typeof item === 'object' && item !== null) {
						const url = item.url || item.fileUrl || item.path || '';
						return {
							name: item.name || item.fileName || item.originalName || this.getFileNameFromUrl(url),
							url: url
						};
					}
					return null;
				}).filter(item => item && item.url);
		
			} catch (e) {
				console.error('解析文件附件失败', e);
				return [];
			}
		},
		followBtnText() {
			if (this.isMutual || (this.isFollowed && this.isFollowingMe)) {
				return '互相关注';
			} else if (this.isFollowed) {
				return '已关注';
			} else if (this.isFollowingMe) {
				return '+ 回关';
			} else {
				return '+ 关注';
			}
		}
	},
	onLoad(options) {
		this.postId = options.id || options.postId;
		if (!this.postId) {
			uni.showToast({ title: '帖子ID不存在', icon: 'none' });
			setTimeout(() => {
				uni.navigateBack();
			}, 1500);
			return;
		}

		if (!this.checkGuestPostLimit()) {
			return;
		}
		
		this.loadPostDetail();
		this.loadComments();
	},
	methods: {
		updateCurrentUser() {
			try {
				const info = uni.getStorageSync('userInfo') || uni.getStorageSync('user') || {};
				this.currentUser = info.user || info;
			} catch (e) {
				this.currentUser = null;
			}
		},
		canDeleteComment(comment) {
			if (!comment || !this.isLoggedIn) return false;
			// 1. 管理员拥有最高删除权限，可删除所有评论
			if (this.isAdmin) return true;
			
			// 2. 评论发布者 或 帖子作者 均可删除
			const currentId = String(this.currentUserId);
			const isCommentOwner = String(comment.userId) === currentId;
			const isPostAuthor = this.post && String(this.post.userId) === currentId;
			
			return isCommentOwner || isPostAuthor;
		},

		handleMoreAction() {
			const itemList = [];
			const actions = [];

			if (this.canReport) {
				itemList.push('举报帖子');
				actions.push('report');
			}
			if (this.canDelete) {
				itemList.push('删除帖子');
				actions.push('delete');
			}

			if (itemList.length === 0) return;

			uni.showActionSheet({
				itemList: itemList,
				success: (res) => {
					const action = actions[res.tapIndex];
					if (action === 'report') {
						this.openReportModal();
					} else if (action === 'delete') {
						this.confirmDeletePost();
					}
				}
			});
		},

		openReportModal() {
			if (!this.isLoggedIn) {
				uni.navigateTo({ url: '/pages/login/login' });
				return;
			}
			this.selectedReason = '垃圾广告';
			this.reportContent = '';
			this.showReportModal = true;
		},

		closeReportModal() {
			this.showReportModal = false;
		},

		async submitReport() {
			if (!this.selectedReason) {
				return uni.showToast({ title: '请选择举报原因', icon: 'none' });
			}

			try {
				uni.showLoading({ title: '正在提交...' });
				const res = await this.$request({
					url: '/post/report',
					method: 'POST',
					data: {
						postId: this.postId,
						reason: this.selectedReason,
						content: this.reportContent
					}
				});
				uni.hideLoading();

				if (res.code === 200) {
					const isGenericMsg = !res.msg || res.msg.toLowerCase() === 'success' || res.msg.toLowerCase() === 'ok';
					const tipText = isGenericMsg ? '举报成功，管理员将尽快处理' : res.msg;

					uni.showToast({ 
						title: tipText, 
						icon: 'none',
						duration: 2000
					});
					this.closeReportModal();
				} else {
					uni.showToast({ title: res.msg || '举报失败', icon: 'none' });
				}
			} catch (err) {
				uni.hideLoading();
				uni.showToast({ title: '网络请求异常', icon: 'none' });
			}
		},

		checkGuestPostLimit() {
			if (this.isLoggedIn) return true;
		
			let viewedPosts = uni.getStorageSync('guest_viewed_posts');
			if (!Array.isArray(viewedPosts)) {
				viewedPosts = [];
			}
		
			const currentId = String(this.postId);
		
			if (viewedPosts.includes(currentId)) {
				return true;
			}
		
			if (viewedPosts.length >= 3) {
				uni.showToast({
					title: '游客仅可免费查看 3 篇帖子，请先登录',
					icon: 'none',
					duration: 2000
				});
				setTimeout(() => {
					uni.navigateTo({
						url: '/pages/login/login'
					});
				}, 800);
				return false;
			}
		
			viewedPosts.push(currentId);
			uni.setStorageSync('guest_viewed_posts', viewedPosts);
			return true;
		},

		getFileNameFromUrl(url) {
			if (!url) return '附件文档';
			try {
				const cleanUrl = url.split('?')[0];
				const fileName = cleanUrl.substring(cleanUrl.lastIndexOf('/') + 1);
				return decodeURIComponent(fileName) || '附件文档';
			} catch (e) {
				return '附件文档';
			}
		},

		goToUserSpace(userId) {
			if (!this.isLoggedIn) {
				uni.navigateTo({
					url: '/pages/login/login'
				});
				return;
			}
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

		async loadPostDetail() {
			if (!this.postId) return; 
			try {
				const res = await this.$request({ url: `/post/detail?id=${this.postId}`, method: 'GET' });

				if (res.code === 200) {
					this.post = Object.assign({
						isLiked: false,
						isFavorited: false,
						likeCount: 0,
						favoriteCount: 0
					}, res.data);
					
					if (this.isLoggedIn) {
						this.checkFollowStatus();
					}
				}
			} catch (e) {
				console.error('加载帖子详情异常', e);
			}
		},

		async checkFollowStatus() {
			if (!this.post || this.isSelf || !this.isLoggedIn) return;
			try {
				const res = await this.$request({
					url: `/user/follow/status?followUserId=${this.post.userId}`,
					method: 'GET'
				});
				if (res.code === 200 && res.data) {
					if (typeof res.data === 'object') {
						this.isFollowed = !!res.data.isFollowed;
						this.isFollowingMe = !!res.data.isFollowingMe;
						this.isMutual = !!res.data.isMutual || (this.isFollowed && this.isFollowingMe);
					} else {
						this.isFollowed = !!res.data;
					}
				}
			} catch (e) {
				console.error('获取关注状态失败', e);
			}
		},

		async handleFollowToggle() {
			if (!this.isLoggedIn) {
				uni.navigateTo({ url: '/pages/login/login' });
				return;
			}
			if (!this.post || this.isSelf) return;

			try {
				const res = await this.$request({
					url: `/user/follow/toggle?followUserId=${this.post.userId}`,
					method: 'POST'
				});
				if (res.code === 200) {
					this.isFollowed = !!res.data;
					this.isMutual = this.isFollowed && this.isFollowingMe;
					
					let toastMsg = '已取消关注';
					if (this.isFollowed) {
						toastMsg = this.isMutual ? '已互相关注' : '关注成功';
					}
					uni.showToast({ title: toastMsg, icon: 'none' });
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (e) {
				uni.showToast({ title: '网络异常，请重试', icon: 'none' });
			}
		},

		// ====== 评论模块方法 ======

		async loadComments() {
			if (!this.postId) return;
			try {
				const res = await this.$request({ 
					url: `/comment/list?postId=${this.postId}&sort=${this.commentSort}`, 
					method: 'GET' 
				});
				if (res.code === 200) {
					this.commentList = res.data || [];
				}
			} catch (e) {
				console.error('加载评论列表异常', e);
			}
		},

		switchCommentSort(sortType) {
			if (this.commentSort === sortType) return;
			this.commentSort = sortType;
			this.loadComments();
		},

		async handleCommentLike(comment) {
			if (!this.isLoggedIn) {
				uni.navigateTo({ url: '/pages/login/login' });
				return;
			}
			try {
				const res = await this.$request({
					url: `/comment/like?commentId=${comment.id}`,
					method: 'POST'
				});
				if (res.code === 200) {
					const isLiked = res.data;
					this.$set(comment, 'isLiked', isLiked);
					const count = comment.likeCount || 0;
					this.$set(comment, 'likeCount', isLiked ? count + 1 : Math.max(0, count - 1));
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (err) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},

		prepareReply(comment, rootComment = null) {
		    if (!this.isLoggedIn) {
		        uni.navigateTo({ url: '/pages/login/login' });
		        return;
		    }
			
		    const rootId = rootComment ? rootComment.id : (comment.parentId || comment.id);
		
		    this.replyTarget = {
		        id: comment.id,
		        parentId: rootId,
		        userId: comment.userId,
		        username: comment.username
		    };
		},

		cancelReply() {
			this.replyTarget = null;
		},

		confirmDeleteComment(commentId) {
			uni.showModal({
				title: '提示',
				content: '确定要删除这条评论吗？',
				confirmColor: '#ff4d4f',
				success: async (res) => {
					if (res.confirm) {
						try {
							const delRes = await this.$request({
								url: `/comment/delete?id=${commentId}`,
								method: 'POST'
							});
							if (delRes.code === 200) {
								uni.showToast({ title: '已删除评论', icon: 'success' });
								this.loadComments();
							} else {
								uni.showToast({ title: delRes.msg || '删除失败', icon: 'none' });
							}
						} catch (err) {
							uni.showToast({ title: '操作失败，请重试', icon: 'none' });
						}
					}
				}
			});
		},

		async sendComment() {
		    if (!this.isLoggedIn) {
		        uni.navigateTo({ url: '/pages/login/login' });
		        return;
		    }
		    if (!this.commentText.trim()) {
		        return uni.showToast({ title: '评论内容不能为空', icon: 'none' });
		    }
		
		    const payload = {
		        postId: this.postId,
		        content: this.commentText.trim(),
		        parentId: this.replyTarget ? this.replyTarget.parentId : null,
		        replyId: this.replyTarget ? this.replyTarget.id : null,
		        targetUserId: this.replyTarget ? this.replyTarget.userId : null,
		        targetUsername: this.replyTarget ? this.replyTarget.username : null
		    };
		
		    try {
		        const res = await this.$request({
		            url: '/comment/add',
		            method: 'POST',
		            data: payload
		        });
		        if (res.code === 200) {
		            uni.showToast({ title: '发表成功', icon: 'none' });
		            this.commentText = '';
		            this.replyTarget = null;
		            this.loadComments(); 
		        } else {
		            uni.showToast({ title: res.msg || '发表失败', icon: 'none' });
		        }
		    } catch (e) {
		        uni.showToast({ title: '网络异常，发送失败', icon: 'none' });
		    }
		},

		// ====== 帖子点赞与收藏 ======

		async handleLike() {
			if (!this.isLoggedIn) {
				uni.navigateTo({ url: '/pages/login/login' });
				return;
			}
			if (!this.post) return;

			try {
				const res = await this.$request({
					url: `/post/like?postId=${this.postId}`,
					method: 'POST'
				});
				if (res.code === 200) {
					this.$set(this.post, 'isLiked', res.data);
					
					if (this.post.isLiked) {
						this.$set(this.post, 'likeCount', (this.post.likeCount || 0) + 1);
						uni.showToast({ title: '点赞成功', icon: 'none' });
					} else {
						this.$set(this.post, 'likeCount', Math.max(0, (this.post.likeCount || 0) - 1));
						uni.showToast({ title: '已取消点赞', icon: 'none' });
					}
				} else {
					uni.showToast({ title: res.msg || '操作失败', icon: 'none' });
				}
			} catch (err) {
				uni.showToast({ title: '网络异常', icon: 'none' });
			}
		},

		async handleFavorite() {
			if (!this.isLoggedIn) {
				uni.navigateTo({ url: '/pages/login/login' });
				return;
			}
			if (!this.post) return;

			try {
				const res = await this.$request({
					url: `/post/favorite?postId=${this.postId}`,
					method: 'POST'
				});
				if (res.code === 200) {
					this.$set(this.post, 'isFavorited', res.data);
					
					if (this.post.isFavorited) {
						this.$set(this.post, 'favoriteCount', (this.post.favoriteCount || 0) + 1);
						uni.showToast({ title: '收藏成功', icon: 'none' });
					} else {
						this.$set(this.post, 'favoriteCount', Math.max(0, (this.post.favoriteCount || 0) - 1));
						uni.showToast({ title: '已取消收藏', icon: 'none' });
					}
				}
			} catch (err) {
				uni.showToast({ title: '操作失败', icon: 'none' });
			}
		},

		previewImage(currentIdx) {
			uni.previewImage({
				current: currentIdx,
				urls: this.postImages
			});
		},

		previewFile(url) {
			if (!url) return uni.showToast({ title: '文件地址无效', icon: 'none' });
		
			// #ifdef H5
			window.open(url, '_blank');
			// #endif
		
			// #ifndef H5
			uni.showLoading({ title: '加载中...' });
			uni.downloadFile({
				url: url,
				success: (res) => {
					uni.hideLoading();
					if (res.statusCode === 200) {
						uni.openDocument({
							filePath: res.tempFilePath,
							showMenu: true,
							fail: () => uni.showToast({ title: '打开文件失败', icon: 'none' })
						});
					} else {
						uni.showToast({ title: '文件加载失败', icon: 'none' });
					}
				},
				fail: () => {
					uni.hideLoading();
					uni.showToast({ title: '网络异常', icon: 'none' });
				}
			});
			// #endif
		},
		
		async downloadFile(url, fileName) {
			if (!url) {
				uni.showToast({ title: '文件地址无效', icon: 'none' });
				return;
			}
		
			if (!this.isLoggedIn) {
				uni.showModal({
					title: '提示',
					content: '游客模式仅支持在线预览，下载文件请先登录！',
					confirmText: '去登录',
					cancelText: '取消',
					success: (res) => {
						if (res.confirm) {
							uni.navigateTo({ url: '/pages/login/login' });
						}
					}
				});
				return;
			}

			try {
				uni.showLoading({ title: '校验下载权限...' });
				const deductRes = await this.$request({
					url: '/file/deduct-count',
					method: 'POST'
				});
		
				if (deductRes.code !== 200) {
					uni.hideLoading();
					return uni.showToast({ 
						title: deductRes.msg || '您的剩余下载次数不足！', 
						icon: 'none',
						duration: 2000
					});
				}
			} catch (err) {
				uni.hideLoading();
				return uni.showToast({ title: '校验权限失败，请重试', icon: 'none' });
			}
			
			let name = fileName || this.getFileNameFromUrl(url) || 'PDF文档.pdf';
			if (!name.toLowerCase().endsWith('.pdf')) {
				name += '.pdf';
			}
		
			// #ifdef H5
			try {
				const response = await fetch(url);
				if (!response.ok) throw new Error(`HTTP 错误！状态码: ${response.status}`);
				const blob = await response.blob();
				uni.hideLoading();
		
				if ('showSaveFilePicker' in window) {
					try {
						const handle = await window.showSaveFilePicker({
							suggestedName: name,
							types: [{
								description: 'PDF Document',
								accept: { 'application/pdf': ['.pdf'] }
							}]
						});
						
						const writable = await handle.createWritable();
						await writable.write(blob);
						await writable.close();
						
						uni.showToast({ title: '保存成功', icon: 'success' });
						return;
					} catch (err) {
						if (err.name === 'AbortError') return;
						console.warn('showSaveFilePicker 写入失败，降级为默认 Blob 下载', err);
					}
				}
		
				const blobUrl = window.URL.createObjectURL(blob);
				const a = document.createElement('a');
				a.style.display = 'none';
				a.href = blobUrl;
				a.download = name;
				
				document.body.appendChild(a);
				a.click();
		
				setTimeout(() => {
					window.URL.revokeObjectURL(blobUrl);
					document.body.removeChild(a);
				}, 1000);
		
				uni.showToast({ title: '正在下载', icon: 'success' });
		
			} catch (err) {
				uni.hideLoading();
				console.error('下载失败，原因：', err);
				uni.showToast({ title: '下载失败，请检查网络', icon: 'none' });
			}
			// #endif
		
			// #ifndef H5
			uni.downloadFile({
				url: url,
				success: (res) => {
					uni.hideLoading();
					if (res.statusCode === 200) {
						uni.saveFile({
							tempFilePath: res.tempFilePath,
							success: () => {
								uni.showToast({ title: '已保存到本地', icon: 'success' });
							},
							fail: () => {
								uni.showToast({ title: '保存本地失败', icon: 'none' });
							}
						});
					} else {
						uni.showToast({ title: '文件下载失败', icon: 'none' });
					}
				},
				fail: () => {
					uni.hideLoading();
					uni.showToast({ title: '网络下载异常', icon: 'none' });
				}
			});
			// #endif
		},

		formatTime(timeStr) {
			if (!timeStr) return '';
			return timeStr.replace('T', ' ').substring(0, 16);
		},

		confirmDeletePost() {
			uni.showModal({
				title: '提示',
				content: '确定要删除这条吐槽吗？删除后不可恢复！',
				confirmColor: '#ff4d4f',
				success: (res) => {
					if (res.confirm) {
						this.doDeletePost();
					}
				}
			});
		},

		async doDeletePost() {
			try {
				const res = await this.$request({
					url: `/post/delete?id=${this.postId}`,
					method: 'POST'
				});
				if (res.code === 200) {
					uni.showToast({ title: '已删除', icon: 'success' });
					setTimeout(() => {
						uni.navigateBack();
					}, 1000);
				} else {
					uni.showToast({ title: res.msg || '无权删除', icon: 'none' });
				}
			} catch (err) {
				uni.showToast({ title: '删除失败，请重试', icon: 'none' });
			}
		}
	}
}
</script>

<style lang="scss">
page { background-color: #f7f8fa; }
.container { padding: 24rpx; padding-bottom: 160rpx; }

/* 1. 帖子主体卡片 */
.post-detail { 
	background: #ffffff; 
	padding: 30rpx; 
	border-radius: 24rpx; 
	margin-bottom: 24rpx; 
	box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.02);
}

.user-info { 
	display: flex; 
	align-items: center; 
	justify-content: space-between; 
	margin-bottom: 28rpx; 

	.user-info-left {
		display: flex;
		align-items: center;
		flex: 1;

		.avatar { 
			width: 84rpx; 
			height: 84rpx; 
			border-radius: 50%; 
			background: #eee; 
			flex-shrink: 0;
		}

		.meta { 
			margin-left: 20rpx; 
			display: flex; 
			flex-direction: column; 

			.username { 
				font-size: 30rpx; 
				font-weight: bold; 
				color: #222222; 
			}

			.time { 
				font-size: 22rpx; 
				color: #999999; 
				margin-top: 6rpx; 
			}
		}
	}

	.right-action {
		display: flex;
		align-items: center;
		flex-shrink: 0;
		margin-left: 20rpx;

		.follow-btn {
			height: 54rpx;
			line-height: 54rpx;
			padding: 0 28rpx;
			font-size: 24rpx;
			font-weight: bold;
			border-radius: 27rpx;
			background-color: #007aff;
			color: #ffffff;
			border: none;
			margin: 0;

			&.followed {
				background-color: #f0f2f5;
				color: #888888;
			}

			&::after { border: none; }
			&:active { opacity: 0.8; }
		}

		.more-btn {
			display: flex;
			align-items: center;
			justify-content: center;
			padding: 0 16rpx;
			height: 54rpx;
			margin-left: 12rpx;

			.more-icon {
				font-size: 38rpx;
				font-weight: bold;
				color: #888888;
				line-height: 1;
				letter-spacing: -2rpx;
			}

			&:active { opacity: 0.6; }
		}
	}
}

.title-row {
	display: flex;
	align-items: center;
	flex-wrap: wrap;
	gap: 16rpx;
	margin-bottom: 20rpx;

	.title { 
		font-size: 36rpx; 
		font-weight: bold; 
		color: #111111; 
		line-height: 1.4; 
	}

	.board-tag {
		background-color: #e6f7ff;
		border: 1rpx solid #91caff;
		padding: 4rpx 16rpx;
		border-radius: 20rpx;
		flex-shrink: 0;

		&:active {
			opacity: 0.8;
			background-color: #bae0ff;
		}

		.tag-text {
			font-size: 22rpx;
			color: #1677ff;
			font-weight: 500;
		}
	}
}

.content-box {
	.content { 
		font-size: 30rpx; 
		color: #333333; 
		line-height: 1.6; 
		display: block; 
		word-break: break-all; 
	}
}

.media-box {
	margin-top: 24rpx; 
	display: flex; 
	flex-direction: column; 
	gap: 16rpx;

	.detail-img { 
		width: 100%; 
		border-radius: 16rpx; 
		background-color: #f9f9f9; 
	}
}

.file-section {
	margin-top: 30rpx;
	padding-top: 20rpx;
	border-top: 1rpx dashed #eee;

	.file-title-bar {
		font-size: 26rpx;
		color: #888888;
		margin-bottom: 16rpx;
		font-weight: bold;
	}

	.file-card {
		display: flex;
		align-items: center;
		background-color: #f8f9fa;
		border: 1rpx solid #e9ecef;
		border-radius: 16rpx;
		padding: 20rpx 24rpx;
		margin-bottom: 16rpx;

		.file-icon { font-size: 44rpx; margin-right: 20rpx; }

		.file-info {
			flex: 1;
			min-width: 0;
			margin-right: 16rpx;

			.file-name {
				font-size: 28rpx;
				color: #222222;
				font-weight: 500;
				display: block;
				overflow: hidden;
				text-overflow: ellipsis;
				white-space: nowrap;
			}
		}

		.file-actions {
			display: flex;
			align-items: center;
			gap: 12rpx;
			flex-shrink: 0;

			.action-btn {
				font-size: 22rpx;
				padding: 10rpx 20rpx;
				border-radius: 24rpx;
				font-weight: 500;
				
				&.preview-btn {
					color: #1677ff;
					background-color: #e6f7ff;
					border: 1rpx solid #91caff;
					&:active { background-color: #bae0ff; }
				}

				&.download-btn {
					color: #ffffff;
					background-color: #1677ff;
					&:active { opacity: 0.85; }
				}
			}
		}
	}
}

/* 2. 评论区样式 */
.comment-section { 
	background: #ffffff; 
	padding: 30rpx; 
	border-radius: 24rpx; 
	box-shadow: 0 4rpx 16rpx rgba(0,0,0,0.02);
}

.comment-header {
	display: flex;
	align-items: center;
	justify-content: space-between;
	margin-bottom: 24rpx;

	.section-title { 
		font-size: 28rpx; 
		font-weight: bold; 
		border-left: 6rpx solid #007aff; 
		padding-left: 14rpx; 
		color: #333333; 
	}

	.sort-tab {
		display: flex;
		align-items: center;
		font-size: 24rpx;
		color: #888888;

		.sort-item {
			padding: 4rpx 8rpx;
			cursor: pointer;

			&.active {
				color: #007aff;
				font-weight: bold;
			}
		}

		.sort-divider {
			margin: 0 6rpx;
			color: #e0e0e0;
		}
	}
}

.comment-item { 
	display: flex; 
	padding: 24rpx 0; 
	border-bottom: 1rpx solid #f5f6f7; 

	&:last-child { border-bottom: none; } 
}

.comment-avatar { 
	width: 72rpx; 
	height: 72rpx; 
	border-radius: 50%; 
	background: #eee; 
	flex-shrink: 0;
}

.comment-main { 
	display: flex; 
	flex-direction: column; 
	margin-left: 20rpx; 
	flex: 1; 
	min-width: 0;
}

.comment-user-row {
	display: flex;
	align-items: center;
	justify-content: space-between;

	.user-info-group {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.comment-user { font-size: 26rpx; font-weight: bold; color: #333333; }

	.author-badge {
		font-size: 18rpx;
		color: #ffffff;
		background-color: #ff5500;
		padding: 2rpx 10rpx;
		border-radius: 6rpx;
		font-weight: bold;
		line-height: 1.2;
	}
}

.comment-content { font-size: 28rpx; color: #222222; margin-top: 10rpx; line-height: 1.5; word-break: break-all; }

/* 底部时间与操作按钮区域 */
.comment-footer {
	display: flex;
	align-items: center;
	justify-content: space-between;
	margin-top: 14rpx;

	.comment-time { font-size: 22rpx; color: #8a919f; flex-shrink: 0; }

	.comment-actions {
		display: flex;
		align-items: center;
		gap: 24rpx;
		flex-shrink: 0;

		.action-btn {
			font-size: 22rpx;
			color: #666666;
			white-space: nowrap; /* 关键：防止“回复”/“删除”换行竖排 */
			flex-shrink: 0;

			&.reply-btn {
				color: #007aff;
				font-weight: 500;
			}

			&.delete-btn {
				color: #ff4d4f;
			}

			&:active {
				opacity: 0.7;
			}
		}

		.comment-like-btn {
			display: flex;
			align-items: center;
			gap: 6rpx;
			cursor: pointer;
			white-space: nowrap;
			flex-shrink: 0;

			.comment-like-icon {
				width: 30rpx;
				height: 30rpx;
				flex-shrink: 0;
			}

			.like-count {
				font-size: 22rpx;
				color: #888888;

				&.liked {
					color: #e72c1b;
					font-weight: bold;
				}
			}

			&:active {
				opacity: 0.7;
			}
		}
	}
}

/* 楼中楼二级回复列表样式优化 */
.reply-list {
	background-color: #f7f8fa;
	border-radius: 16rpx;
	padding: 16rpx 20rpx;
	margin-top: 16rpx;

	.reply-item {
		display: flex;
		padding: 14rpx 0;
		border-bottom: 1rpx solid #eef0f4;

		&:last-child {
			border-bottom: none;
			padding-bottom: 0;
		}

		&:first-child {
			padding-top: 0;
		}

		.reply-avatar {
			width: 52rpx;
			height: 52rpx;
			border-radius: 50%;
			margin-right: 16rpx;
			flex-shrink: 0;
		}

		.reply-main {
			flex: 1;
			min-width: 0; /* 关键：确保子元素不会溢出挤压 layout */

			.reply-user-row {
				display: flex;
				align-items: center;
				flex-wrap: wrap;
				gap: 8rpx;
			
				.reply-user {
					font-size: 25rpx;
					font-weight: 600;
					color: #4e5969;
				}
			
				.author-badge {
					font-size: 18rpx;
					color: #ffffff;
					background-color: #ff5500;
					padding: 2rpx 8rpx;
					border-radius: 6rpx;
					font-weight: bold;
					line-height: 1.2;
				}

				.reply-tip-text {
					font-size: 22rpx;
					color: #8a919f;
					margin: 0 2rpx;
				}

				.reply-target {
					font-size: 25rpx;
					color: #8a919f;
					font-weight: 500;
				}
			}

			.reply-content {
				font-size: 26rpx;
				color: #1d2129;
				margin-top: 8rpx;
				line-height: 1.5;
				word-break: break-all;
			}

			.comment-footer {
				margin-top: 10rpx;

				.comment-time {
					font-size: 20rpx;
					color: #8a919f;
				}
			}
		}
	}
}

.empty-comment { text-align: center; padding: 60rpx 0; .empty-txt { font-size: 26rpx; color: #bbbbbb; } }

/* 3. 底部固定评论输入与动作栏 */
.bottom-bar-wrapper {
	position: fixed; 
	bottom: 0; 
	left: 0; 
	right: 0; 
	z-index: 100;
	background: #ffffff; 
	border-top: 1rpx solid #eeeeee; 
}

.reply-target-bar {
	display: flex;
	align-items: center;
	justify-content: space-between;
	background-color: #e6f7ff;
	padding: 8rpx 30rpx;
	border-bottom: 1rpx solid #bae0ff;

	.reply-tip {
		font-size: 24rpx;
		color: #1677ff;
	}

	.cancel-reply {
		font-size: 22rpx;
		color: #ff4d4f;
		font-weight: bold;
		padding: 4rpx 12rpx;
	}
}

.comment-input-bar { 
	height: 110rpx; 
	display: flex; 
	align-items: center; 
	padding: 0 30rpx; 
}

.input { 
	flex: 1; 
	height: 74rpx; 
	background: #f5f6f7; 
	border-radius: 37rpx; 
	padding: 0 30rpx; 
	font-size: 28rpx; 
}

.send-btn { 
	width: 130rpx; 
	height: 74rpx; 
	background: #007aff; 
	color: #ffffff; 
	font-size: 26rpx; 
	border-radius: 37rpx; 
	margin-left: 20rpx; 
	line-height: 74rpx; 
	border: none; 
	padding: 0;
	&::after { border: none; }
}

.action-item {
	position: relative;
	display: flex;
	align-items: center;
	justify-content: center;
	padding: 10rpx 16rpx;
	margin-right: 16rpx;
	transition: opacity 0.2s;

	&:active { opacity: 0.7; }

	.icon-wrapper {
		display: flex;
		align-items: center;
		justify-content: center;
		width: 48rpx;
		height: 48rpx;
	}

	.svg-icon {
		width: 44rpx;
		height: 44rpx;
	}

	.badge {
		position: absolute;
		top: -2rpx;
		right: -8rpx;
		background-color: #e72c1b; 
		color: #ffffff;
		font-size: 20rpx;
		padding: 2rpx 10rpx;
		border-radius: 20rpx;
		font-weight: bold;
		line-height: 1.2;
		box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.2);
		white-space: nowrap;
	}
}

/* 4. 举报弹窗 CSS */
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
}

.modal-card {
	width: 84%;
	max-width: 640rpx;
	background: #ffffff;
	border-radius: 32rpx;
	padding: 40rpx 36rpx;
	box-sizing: border-box;
	box-shadow: 0 12rpx 36rpx rgba(0, 0, 0, 0.12);

	.modal-header {
		display: flex;
		align-items: center;
		justify-content: space-between;
		margin-bottom: 30rpx;

		.modal-title {
			font-size: 38rpx;
			font-weight: 700;
			color: #111111;
		}

		.modal-close {
			font-size: 36rpx;
			color: #999999;
			padding: 8rpx;
			line-height: 1;

			&:active { color: #333333; }
		}
	}

	.modal-body {
		margin-bottom: 36rpx;

		.section-label {
			font-size: 26rpx;
			color: #666666;
			font-weight: bold;
			margin-bottom: 16rpx;

			&.margin-top { margin-top: 24rpx; }
		}

		.reason-tags {
			display: flex;
			flex-wrap: wrap;
			gap: 16rpx;

			.tag-item {
				font-size: 24rpx;
				color: #555555;
				background-color: #f5f6f7;
				padding: 12rpx 24rpx;
				border-radius: 30rpx;
				border: 1rpx solid transparent;
				transition: all 0.2s;

				&.active {
					color: #007aff;
					background-color: #e6f2ff;
					border-color: #007aff;
					font-weight: bold;
				}

				&:active { opacity: 0.8; }
			}
		}

		.report-textarea {
			width: 100%;
			height: 160rpx;
			background-color: #f8f9fa;
			border: 1rpx solid #e9ecef;
			border-radius: 16rpx;
			padding: 20rpx;
			font-size: 26rpx;
			box-sizing: border-box;
			color: #333333;
		}
	}

	.modal-footer {
		.confirm-btn {
			width: 100%;
			height: 80rpx;
			line-height: 80rpx;
			background-color: #007aff;
			color: #ffffff;
			font-size: 30rpx;
			font-weight: bold;
			border-radius: 40rpx;
			border: none;

			&::after { border: none; }
			&:active { opacity: 0.85; }
		}
	}
}
</style>