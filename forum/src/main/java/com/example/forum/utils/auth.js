/**
 * 判断用户是否已登录
 */
export function isLoggedIn() {
    const token = uni.getStorageSync('token');
    const userInfo = uni.getStorageSync('userInfo');
    return !!(token || (userInfo && (userInfo.id || userInfo.userId)));
}

/**
 * 统一跳转登录界面
 */
export function goToLogin() {
    uni.navigateTo({
        url: '/pages/login/login' // 替换为您项目实际的登录页路径
    });
}

/**
 * 游客看帖计数拦截
 * 规则：仅能看 3 个，第 4 个直接跳转登录界面
 * @returns {boolean} true: 允许查看; false: 阻止并跳转登录
 */
export function checkGuestPostLimit() {
    // 已登录直接放行
    if (isLoggedIn()) return true;

    // 获取当前已看帖子数量
    let count = uni.getStorageSync('guest_post_view_count') || 0;
    count = Number(count);

    if (count >= 3) {
        uni.showToast({
            title: '游客仅可免费查看 3 篇帖子，请先登录',
            icon: 'none',
            duration: 1500
        });
        setTimeout(() => {
            goToLogin();
        }, 800);
        return false;
    }

    // 次数加 1 并存入本地缓存
    uni.setStorageSync('guest_post_view_count', count + 1);
    return true;
}

/**
 * 登录成功后重置游客看帖计数器
 */
export function resetGuestLimit() {
    uni.removeStorageSync('guest_post_view_count');
}