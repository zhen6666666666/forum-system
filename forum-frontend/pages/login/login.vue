<template>
	<view class="login-container">
		<!-- 顶部 Logo 占位 -->
		<view class="logo-area">
			<view class="logo-circle">💬</view>
			<text class="welcome-title">欢迎来到吐槽论坛</text>
			<text class="welcome-subtitle">一个畅所欲言的校园交流社区</text>
		</view>

		<!-- 登录表单 -->
		<view class="form-area">
			<view class="input-group">
				<text class="input-icon">👤</text>
				<input 
					type="text" 
					v-model="username" 
					placeholder="请输入用户名" 
					placeholder-style="color: #bbb;"
				/>
			</view>

			<view class="input-group">
				<text class="input-icon">🔒</text>
				<input 
					type="password" 
					v-model="password" 
					placeholder="请输入密码" 
					placeholder-style="color: #bbb;"
				/>
			</view>

			<!-- 验证码模块 -->
			<view class="input-group captcha-group">
				<text class="input-icon">🔑</text>
				<input 
					type="text" 
					v-model="captcha" 
					placeholder="验证码" 
					placeholder-style="color: #bbb;"
					maxlength="4"
				/>
				<image 
					v-if="captchaImage" 
					class="captcha-img" 
					:src="captchaImage" 
					mode="aspectFit" 
					@click="fetchCaptcha"
				></image>
				<view v-else class="captcha-placeholder" @click="fetchCaptcha">获取验证码</view>
			</view>
		</view>

		<!-- 登录按钮 -->
		<button class="login-btn" @click="handleLogin">立即登录</button>
		
		<view class="register-tip">
			<text class="txt">还没有账号？</text>
			<text class="link-btn" @click="goToRegister">点击注册</text>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			username: '',
			password: '',
			captcha: '',
			captchaKey: '',
			captchaImage: ''
		};
	},
	onLoad() {
		this.fetchCaptcha();
	},
	methods: {
		// 1. 获取图形验证码
		async fetchCaptcha() {
			try {
				const res = await this.$request({
					url: '/user/captcha',
					method: 'GET'
				});
				
				let data = res.data || res;
				let code = res.code || data.code;
				
				if (code === 200) {
					this.captchaKey = data.key || data.captchaKey;
					this.captchaImage = data.image || data.captchaImage;
				} else {
					console.warn('获取验证码失败:', res.msg || data.msg);
				}
			} catch (e) {
				console.error('获取验证码网络请求异常:', e);
			}
		},

		// 2. 登录处理（已优化数据解析与存储）
		async handleLogin() {
			if (!this.username.trim() || !this.password.trim()) {
				uni.showToast({ title: '账号或密码不能为空！', icon: 'none' });
				return;
			}
			if (!this.captcha.trim()) {
				uni.showToast({ title: '请输入验证码！', icon: 'none' });
				return;
			}
		
			uni.showLoading({ title: '正在验证身份...', mask: true });
		
			try {
				const res = await this.$request({
					url: '/user/login',
					method: 'POST',
					data: {
						username: this.username.trim(),
						password: this.password,
						captcha: this.captcha.trim(),
						captchaKey: this.captchaKey
					}
				});
		
				let code = res.code || (res.data && res.data.code);
				let msg = res.msg || (res.data && res.data.msg);
		
				if (code === 200) {
					// 兼容不同的后端返回数据结构，精准提取 token 和 user 对象
					const rawData = res.data || res;
					const token = rawData.token || (rawData.data && rawData.data.token);
					
					let userObj = rawData.user || (rawData.data && rawData.data.user) || rawData.data || rawData;
					
					// 如果 userObj 中仍包裹着 user 节点，剥离出纯粹的用户对象
					if (userObj && userObj.user) {
						userObj = userObj.user;
					}
					
					console.log('【登录成功】最终存入本地存储的用户信息:', userObj);
		
					// 清理旧缓存
					uni.clearStorageSync();
		
					// 写入新缓存
					if (token) uni.setStorageSync('token', token);
					uni.setStorageSync('userInfo', userObj);
		
					uni.showToast({ title: '登录成功', icon: 'success' });
		
					// 使用 reLaunch 彻底刷新页面栈，保证跳转后的首页/板块页重新挂载并读取最新 Storage
					setTimeout(() => {
						uni.reLaunch({ url: '/pages/index/index' });
					}, 800);
				} else {
					uni.showToast({ title: msg || '账号或密码错误！', icon: 'none' });
					this.fetchCaptcha(); 
				}
			} catch (err) {
				uni.showToast({ title: '登录请求失败，请刷新验证码重试', icon: 'none' });
				this.fetchCaptcha();
			} finally {
				uni.hideLoading();
			}
		},

		// 3. 跳转注册页面
		goToRegister() {
			uni.navigateTo({
				url: '/pages/register/register'
			});
		}
	}
}
</script>

<style lang="scss">
.login-container {
	padding: 60rpx;
	height: 100vh;
	background-color: #f8f9fa;
	display: flex;
	flex-direction: column;
	box-sizing: border-box;
}

.logo-area {
	display: flex;
	flex-direction: column;
	align-items: center;
	margin-top: 60rpx;
	margin-bottom: 80rpx;

	.logo-circle {
		width: 140rpx;
		height: 140rpx;
		background-color: #007aff;
		border-radius: 50%;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 70rpx;
		box-shadow: 0 8px 16px rgba(0,122,255,0.2);
	}

	.welcome-title {
		font-size: 42rpx;
		font-weight: bold;
		color: #333;
		margin-top: 30rpx;
	}

	.welcome-subtitle {
		font-size: 26rpx;
		color: #999;
		margin-top: 12rpx;
	}
}

.form-area {
	background-color: #ffffff;
	border-radius: 24rpx;
	padding: 10rpx 30rpx;
	box-shadow: 0 4px 12px rgba(0,0,0,0.03);

	.input-group {
		display: flex;
		align-items: center;
		padding: 26rpx 0;
		border-bottom: 1rpx solid #efefef;

		&:last-child {
			border-bottom: none;
		}

		.input-icon {
			font-size: 36rpx;
			margin-right: 20rpx;
		}

		input {
			flex: 1;
			font-size: 30rpx;
			color: #333;
		}

		.captcha-img {
			width: 180rpx;
			height: 64rpx;
			border-radius: 8rpx;
			background-color: #eee;
		}

		.captcha-placeholder {
			font-size: 22rpx;
			color: #007aff;
		}
	}
}

.login-btn {
	margin-top: 60rpx;
	width: 100%;
	height: 90rpx;
	background: linear-gradient(135deg, #007aff, #0056b3);
	color: #ffffff;
	border-radius: 45rpx;
	font-size: 32rpx;
	font-weight: bold;
	display: flex;
	align-items: center;
	justify-content: center;
	border: none;
	box-shadow: 0 6px 14px rgba(0,122,255,0.3);
	
	&:active {
		transform: scale(0.98);
		opacity: 0.9;
	}
}

.register-tip {
	text-align: center;
	margin-top: 40rpx;
	font-size: 26rpx;

	.txt {
		color: #888;
	}

	.link-btn {
		color: #007aff;
		font-weight: bold;
		margin-left: 10rpx;
	}
}
</style>