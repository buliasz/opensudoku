/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package org.moire.opensudoku.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataUsingEncoding
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

class IosPlatformShareService : PlatformShareService {
    override fun shareText(text: String, title: String) {
        val items = listOf(text)
        presentShareSheet(items)
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    override fun shareFile(fileName: String, content: String) {
        val tempDir = NSTemporaryDirectory()
        val filePath = "$tempDir/$fileName"
        val data = (content as Any as NSString).dataUsingEncoding(NSUTF8StringEncoding)
        data?.writeToFile(filePath, atomically = true)
        val fileUrl = NSURL.fileURLWithPath(filePath)
        presentShareSheet(listOf(fileUrl))
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun presentShareSheet(items: List<*>) {
        val controller = UIActivityViewController(activityItems = items, applicationActivities = null)
        val topController = getTopViewController() ?: return
        controller.popoverPresentationController?.let { popover ->
            popover.sourceView = topController.view
            popover.sourceRect = topController.view.bounds
        }
        topController.presentViewController(controller, animated = true, completion = null)
    }

    private fun getTopViewController(): UIViewController? {
        val window = UIApplication.sharedApplication.windows.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow
            ?: UIApplication.sharedApplication.keyWindow
        var top = window?.rootViewController
        while (top?.presentedViewController != null) {
            top = top.presentedViewController
        }
        return top
    }
}

@Composable
actual fun rememberShareService(): PlatformShareService {
    return remember { IosPlatformShareService() }
}
