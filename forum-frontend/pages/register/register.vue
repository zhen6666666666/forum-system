<template>
	<view class="auth-container">
		<!-- 顶部 Logo 与标题区 -->
		<view class="logo-area">
			<view class="logo-circle">📝</view>
			<text class="welcome-title">加入吐槽论坛</text>
			<text class="welcome-subtitle">创建你的专属账号，开始畅所欲言</text>
		</view>

		<!-- 注册表单区 -->
		<view class="form-area">
			<!-- 账号输入 -->
			<view class="input-group">
				<text class="input-icon">👤</text>
				<input 
					type="text" 
					v-model="form.username" 
					placeholder="设置用户名 (3-12位)" 
					placeholder-style="color: #bbb;"
					maxlength="12"
				/>
			</view>

			<!-- 密码输入 -->
			<view class="input-group">
				<text class="input-icon">🔒</text>
				<input 
					type="password" 
					v-model="form.password" 
					placeholder="设置密码" 
					placeholder-style="color: #bbb;"
				/>
			</view>

			<!-- 确认密码输入 -->
			<view class="input-group">
				<text class="input-icon">🛡️</text>
				<input 
					type="password" 
					v-model="form.confirmPassword" 
					placeholder="再次确认密码" 
					placeholder-style="color: #bbb;"
				/>
			</view>

			<!-- 图形验证码 -->
			<view class="input-group captcha-group">
				<text class="input-icon">🔑</text>
				<input 
					type="text" 
					v-model="form.captcha" 
					placeholder="请输入验证码" 
					placeholder-style="color: #bbb;"
					maxlength="4"
				/>
				<!-- 验证码图片，点击刷新 -->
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

		<!-- 注册按钮 -->
		<button class="submit-btn" :loading="loading" @click="handleRegister">立即注册</button>

		<!-- 底部切换登录链接 -->
		<view class="footer-link">
			<text class="txt">已有账号？</text>
			<text class="link" @click="goToLogin">直接登录</text>
		</view>
	</view>
</template>

<script>
export default {
	data() {
		return {
			form: {
				username: '',
				password: '',
				confirmPassword: '',
				captcha: '',
				captchaKey: '' // 后端用来校验验证码的 Key
			},
			captchaImage: '', // 验证码 Base64 图片数据
			loading: false
		};
	},
	onLoad() {
		this.fetchCaptcha();
	},
	methods: {
		// 1. 获取/刷新图形验证码
		async fetchCaptcha() {
		    try {
		        const res = await this.$request({
		            url: '/user/captcha',
		            method: 'GET'
		        });
		        
		        let data = res.data || res;
		        let code = res.code || data.code;
		        
		        if (code === 200) {
		            this.form.captchaKey = data.key || data.captchaKey; 
		            this.captchaImage = data.image || data.captchaImage;
		        } else {
		            console.warn('获取验证码失败:', res.msg || data.msg);
		        }
		    } catch (e) {
		        console.error('获取验证码网络请求异常:', e);
		    }
		},

		// 2. 提交注册
		async handleRegister() {
			// 前端校验
			if (!this.form.username.trim()) return uni.showToast({ title: '请输入用户名！', icon: 'none' });
			if (!this.form.password.trim()) return uni.showToast({ title: '请输入密码！', icon: 'none' });
			if (this.form.password !== this.form.confirmPassword) {
				return uni.showToast({ title: '两次输入的密码不一致！', icon: 'none' });
			}
			if (!this.form.captcha.trim()) return uni.showToast({ title: '请输入验证码！', icon: 'none' });

			this.loading = true;
			uni.showLoading({ title: '正在注册...', mask: true });

			try {
				const res = await this.$request({
					url: '/user/register',
					method: 'POST',
					data: {
						username: this.form.username.trim(),
						password: this.form.password,
						captcha: this.form.captcha.trim(),
						captchaKey: this.form.captchaKey
					}
				});

				let code = res.code || (res.data && res.data.code);
				let msg = res.msg || (res.data && res.data.msg);

				if (code === 200) {
					uni.showToast({ title: '注册成功！请登录', icon: 'success' });
					setTimeout(() => {
						this.goToLogin();
					}, 1200);
				} else {
					uni.showToast({ title: msg || '注册失败', icon: 'none' });
					this.fetchCaptcha(); // 注册失败刷一把验证码
				}
			} catch (err) {
				uni.showToast({ title: '注册发生异常，请稍后再试', icon: 'none' });
				this.fetchCaptcha();
			} finally {
				uni.hideLoading();
				this.loading = false;
			}
		},

		// 跳转回到登录页
		goToLogin() {
			uni.navigateTo({
				url: '/pages/login/login'
			});
		}
	}
};
</script>

<style lang="scss">
.auth-container {
	padding: 50rpx;
	min-height: 100vh;
	background-color: #f8f9fa;
	display: flex;
	flex-direction: column;
	box-sizing: border-box;
}

.logo-area {
	display: flex;
	flex-direction: column;
	align-items: center;
	margin-top: 40rpx;
	margin-bottom: 60rpx;

	.logo-circle {
		width: 130rpx;
		height: 130rpx;
		background-color: #007aff;
		border-radius: 50%;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 64rpx;
		box-shadow: 0 8rpx 20rpx rgba(0, 122, 255, 0.25);
	}

	.welcome-title {
		font-size: 40rpx;
		font-weight: bold;
		color: #333;
		margin-top: 30rpx;
	}

	.welcome-subtitle {
		font-size: 24rpx;
		color: #999;
		margin-top: 12rpx;
	}
}

.form-area {
	background-color: #ffffff;
	border-radius: 24rpx;
	padding: 10rpx 30rpx;
	box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.03);

	.input-group {
		display: flex;
		align-items: center;
		padding: 26rpx 0;
		border-bottom: 1rpx solid #efefef;

		&:last-child {
			border-bottom: none;
		}

		.input-icon {
			font-size: 34rpx;
			margin-right: 20rpx;
		}

		input {
			flex: 1;
			font-size: 28rpx;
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
			padding: 10rpx;
		}
	}
}

.submit-btn {
	margin-top: 60rpx;
	width: 100%;
	height: 88rpx;
	background: linear-gradient(135deg, #007aff, #0056b3);
	color: #ffffff;
	border-radius: 44rpx;
	font-size: 32rpx;
	font-weight: bold;
	display: flex;
	align-items: center;
	justify-content: center;
	border: none;
	box-shadow: 0 6rpx 16rpx rgba(0, 122, 255, 0.3);

	&:active {
		transform: scale(0.98);
		opacity: 0.9;
	}
}

.footer-link {
	text-align: center;
	margin-top: 40rpx;
	font-size: 26rpx;

	.txt {
		color: #888;
	}

	.link {
		color: #007aff;
		font-weight: bold;
		margin-left: 10rpx;
	}
}
</style>