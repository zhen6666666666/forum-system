// 定义后端的统一基础请求路径
const BASE_URL = 'http://localhost:8080';

/**
 * 全局通用请求核心方法
 * @param {Object} options 请求配置项 (url, method, data, header)
 */
export const request = (options = {}) => {
	// 1. 自动拼接完整的请求 URL
	options.url = BASE_URL + options.url;
	options.method = options.method || 'GET';
	options.header = options.header || {};

	// 2. 【核心拦截】从手机本地缓存中取出登录时存入的 JWT Token
	const token = uni.getStorageSync('token');
	if (token) {
		// 如果有令牌，强行塞进请求头，后端安全拦截器直接绿灯放行
		options.header['Authorization'] = token;
	}

	// 3. 返回一个 Promise 对象，方便我们在页面中用 async/await 优雅调用
	return new Promise((resolve, reject) => {
		uni.request({
			...options,
			success: (res) => {
				// 4. 后置拦截：处理各种响应状态码
				if (res.statusCode === 200) {
					// 业务成功，直接返回后端 Result 里的核心 data
					resolve(res.data);
				} else if (res.statusCode === 401) {
					// 后端弹回了 401，说明 Token 失效或者冒充登录
					uni.showToast({
						title: '登录已过期，请重新登录',
						icon: 'none'
					});
					// 清除本地失效的破烂缓存
					uni.removeStorageSync('token');
					uni.removeStorageSync('userInfo');
					
					// 强制驱逐回登录页面（暂定页面路径为 /pages/login/login）
					setTimeout(() => {
						uni.navigateTo({
							url: '/pages/login/login'
						});
					}, 1500);
					reject(res);
				} else {
					// 其它网络或服务器 500 错误
					uni.showToast({
						title: res.data.msg || '服务器开小差了',
						icon: 'none'
					});
					reject(res);
				}
			},
			fail: (err) => {
				uni.showToast({
					title: '网络连接失败，请检查网络',
					icon: 'none'
				});
				reject(err);
			}
		});
	});
};