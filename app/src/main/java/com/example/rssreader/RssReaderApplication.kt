package com.example.rssreader

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class for the RSS Reader app.
 * 
 * Annotated with @HiltAndroidApp to enable Hilt dependency injection.
 */
@HiltAndroidApp
class RssReaderApplication : Application()
