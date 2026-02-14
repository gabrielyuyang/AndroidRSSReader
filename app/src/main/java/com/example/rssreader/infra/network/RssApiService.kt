package com.example.rssreader.infra.network

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Url

/**
 * RSS API服务接口
 * 
 * 定义网络层的RSS订阅源获取操作
 * 使用Retrofit动态URL功能支持任意RSS订阅源地址
 */
interface RssApiService {
    /**
     * 获取RSS订阅源内容
     * 
     * 从指定URL获取RSS XML内容
     * 
     * @param url RSS订阅源的完整URL
     * @return ResponseBody 包含RSS XML内容的响应体
     */
    @GET
    suspend fun fetchRssFeed(@Url url: String): ResponseBody
}
