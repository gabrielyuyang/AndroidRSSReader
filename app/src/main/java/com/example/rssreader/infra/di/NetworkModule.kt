package com.example.rssreader.infra.di

import com.example.rssreader.infra.network.RssApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * 网络层依赖注入模块
 * 
 * 提供Retrofit、OkHttpClient和RssApiService的单例实例
 * 配置网络请求的超时设置和日志拦截器
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    
    /**
     * 提供OkHttpClient单例
     * 
     * 配置连接超时、读取超时和写入超时
     * 添加HTTP日志拦截器用于调试
     * 
     * @return OkHttpClient 配置好的HTTP客户端
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()
    }
    
    /**
     * 提供Retrofit单例
     * 
     * 使用占位符baseUrl，因为RSS订阅源使用动态URL
     * 配置ScalarsConverterFactory用于处理纯文本响应
     * 
     * @param okHttpClient OkHttp客户端实例
     * @return Retrofit 配置好的Retrofit实例
     */
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://placeholder.com/")
            .client(okHttpClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()
    }
    
    /**
     * 提供RssApiService单例
     * 
     * 创建Retrofit服务接口的实现
     * 
     * @param retrofit Retrofit实例
     * @return RssApiService RSS API服务接口
     */
    @Provides
    @Singleton
    fun provideRssApiService(retrofit: Retrofit): RssApiService {
        return retrofit.create(RssApiService::class.java)
    }
}
