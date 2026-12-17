package com.lrqibazc.apkexport.util;

import androidx.documentfile.provider.DocumentFile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class DocumentFileUtil {
	/**
	 * 通过segment片段定位到parent的指定文件夹，如果没有则尝试创建
	 * @return
	 */
	public static @NonNull
	DocumentFile getDocumentFileBySegments(@NonNull DocumentFile parent, @Nullable String segment) throws java.io.IOException{
		if(segment==null)return parent;
		String[]segments=segment.split("/");
		DocumentFile documentFile=parent;
		for(int i=0;i<segments.length;i++){
			DocumentFile lookup=documentFile.findFile(segments[i]);
			if(lookup==null){
				lookup=documentFile.createDirectory(segments[i]);
			}
			if(lookup==null){
				throw new java.io.IOException("Cannot create folder");
			}
			documentFile=lookup;
		}
		return documentFile;
	}
}
