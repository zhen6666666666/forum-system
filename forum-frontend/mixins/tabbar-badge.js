export default {
	onShow() {
		// 只要任何 Tab 页展示，且用户已登录，就刷新一次 TabBar 角标
		this.updateGlobalTabBarBadge();
	},
	methods: {
		/**
		 * 全局刷新 TabBar 未读数与免打扰红点
		 */
		async updateGlobalTabBarBadge() {
			const token = uni.getStorageSync('token');
			if (!token) {
				this.clearTabBarBadge();
				return;
			}

			try {
				const res = await this.$request({ url: '/chat/contacts', method: 'GET' });
				if (res && res.code === 200) {
					const contacts = res.data || [];

					// 1. 计算未开启免打扰的普通未读总数
					const totalUnread = contacts.reduce((sum, item) => {
						return !item.isMuted ? sum + (item.unreadCount || 0) : sum;
					}, 0);

					// 2. 检查是否有开启免打扰且存在未读消息的会话
					const hasMutedUnread = contacts.some(item => item.isMuted && item.unreadCount > 0);

					// 3. 消息 Tab 的索引（务必检查 pages.json 里 tabbar 数组的顺序，从 0 开始数）
					const tabIndex = 3; 

					if (totalUnread > 0) {
						uni.hideTabBarRedDot({ index: tabIndex }).catch(() => {});
						uni.setTabBarBadge({
							index: tabIndex,
							text: totalUnread > 99 ? '99+' : String(totalUnread)
						}).catch(() => {});
					} else if (hasMutedUnread) {
						uni.removeTabBarBadge({ index: tabIndex }).catch(() => {});
						uni.showTabBarRedDot({ index: tabIndex }).catch(() => {});
					} else {
						this.clearTabBarBadge();
					}
				}
			} catch (e) {
				console.error('全局更新 TabBar 角标失败:', e);
			}
		},

		clearTabBarBadge() {
			const tabIndex = 3;
			uni.removeTabBarBadge({ index: tabIndex }).catch(() => {});
			uni.hideTabBarRedDot({ index: tabIndex }).catch(() => {});
		}
	}
};