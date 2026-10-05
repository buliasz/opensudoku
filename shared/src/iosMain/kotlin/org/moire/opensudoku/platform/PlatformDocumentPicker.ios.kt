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
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.create
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UniformTypeIdentifiers.UTType
import platform.darwin.NSObject

private class DocumentPickerDelegate(
    private val onFileRead: (String?, String) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL ?: return
        readFileFromUrl(url)
    }

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentAtURL: NSURL) {
        readFileFromUrl(didPickDocumentAtURL)
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun readFileFromUrl(url: NSURL) {
        val hasAccess = url.startAccessingSecurityScopedResource()
        try {
            val fileName = url.lastPathComponent
            val data = NSData.dataWithContentsOfURL(url)
            if (data != null) {
                val nsString = NSString.create(data = data, encoding = NSUTF8StringEncoding)
                if (nsString != null) {
                    onFileRead(fileName, nsString.toString())
                }
            }
        } finally {
            if (hasAccess) {
                url.stopAccessingSecurityScopedResource()
            }
        }
    }
}

class IosPlatformDocumentPicker : PlatformDocumentPicker {
    private var activeDelegate: DocumentPickerDelegate? = null

    override fun pickDocument(onFileRead: (fileName: String?, content: String) -> Unit) {
        val delegate = DocumentPickerDelegate(onFileRead)
        activeDelegate = delegate

        val supportedTypes = buildList {
            UTType.typeWithFilenameExtension("opensudoku")?.let { add(it) }
            UTType.typeWithFilenameExtension("sdm")?.let { add(it) }
            UTType.typeWithFilenameExtension("xml")?.let { add(it) }
            UTType.typeWithFilenameExtension("txt")?.let { add(it) }
        }

        val picker = UIDocumentPickerViewController(forOpeningContentTypes = supportedTypes)
        picker.delegate = delegate
        picker.allowsMultipleSelection = false

        val topController = getTopViewController()
        topController?.presentViewController(picker, animated = true, completion = null)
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
actual fun rememberDocumentPicker(): PlatformDocumentPicker {
    return remember { IosPlatformDocumentPicker() }
}
