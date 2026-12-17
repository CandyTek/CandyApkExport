package com.lrqibazc.apkexport.model;

import com.lrqibazc.apkexport.util.DocumentFileUtil;
import com.lrqibazc.apkexport.util.EnvironmentUtil;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.documentfile.provider.DocumentFile;
import android.text.TextUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 对File,DocumentFile的封装
 */
public class FileItem implements Comparable<FileItem>{
	public static int sort_config=0;
	private Context context;
	private File file=null;
	private DocumentFile documentFile=null;
	private Uri contentUri=null;

	// 构造一个documentFile实例的FileItem
	public FileItem(@NonNull Context context, @NonNull Uri treeUri, @Nullable String segments) throws Exception{
		this.context=context;
		DocumentFile documentFile=DocumentFile.fromTreeUri(context, treeUri);
		if(documentFile==null)throw new Exception("Can not get documentFile by the treeUri");
		this.documentFile= DocumentFileUtil.getDocumentFileBySegments(documentFile,segments);
	}

	// 构造一个File 实例的FileItem
	public FileItem(@NonNull String path){
		this.file=new File(path);
	}

	public FileItem(@NonNull Context context,@NonNull DocumentFile documentFile){
		this.context=context;
		this.documentFile=documentFile;
	}

	public FileItem(File file){
		this.file=file;
	}

	public FileItem (@NonNull Context context,@NonNull Uri contentUri){
		this.context=context;
		this.contentUri=contentUri;
	}

	public String getName(){
		if(documentFile!=null)return documentFile.getName();
		if(file!=null)return file.getName();
		if(context!=null&&contentUri!=null){
			if(ContentResolver.SCHEME_FILE.equalsIgnoreCase(contentUri.getScheme())){
				return contentUri.getLastPathSegment();
			}
			String nameQueried= EnvironmentUtil.getFileNameFromContentUri(context,contentUri);
			if(!TextUtils.isEmpty(nameQueried))return nameQueried;
			String pathQueried=EnvironmentUtil.getFilePathFromContentUri(context,contentUri);
			if(pathQueried!=null&&!TextUtils.isEmpty(pathQueried)){
				return new File(pathQueried).getName();
			}
			try {
				DocumentFile documentFile=DocumentFile.fromSingleUri(context,contentUri);
				if(documentFile!=null){
					String fileName=documentFile.getName();
					if(!TextUtils.isEmpty(fileName)){
						return fileName;
					}
				}
			} catch (Exception e) {
				android.util.Log.w("FileItem", e.getClass().getSimpleName());
			}
			return "unknown.file";
		}
		return "";
	}

	public boolean isDirectory(){
		if(documentFile!=null)return documentFile.isDirectory();
		if(file!=null)return file.isDirectory();
		return false;
	}

	public boolean exists(){
		if(documentFile!=null)return documentFile.exists();
		if(file!=null)return file.exists();
		return false;
	}

	public boolean renameTo(@NonNull String newName) throws Exception{
		if(file!=null){
			final String path=file.getParent();
			final File destFile;
			if(path==null){
				destFile=new File("/"+newName);
			}else{
				destFile=new File(path+"/"+newName);
			}
			if(destFile.exists()){
				throw new Exception(destFile.getAbsolutePath()+" already exists");
			}
			if(file.renameTo(destFile)){
				file=destFile;
				return true;
			}else{
				throw new Exception("error renaming to "+destFile.getAbsolutePath());
			}
		}
		if(documentFile!=null){
			return documentFile.renameTo(newName);
		}
		return false;
	}

	// 此方法只针对file生效
	public boolean mkdirs(){
		if(file!=null)return file.mkdirs();
		return false;
	}

	/**
	 * 针对documentFile创建文件夹
	 * @param name 文件夹名称
	 * @return 创建的文件夹对应的documentFile
	 */
	public @Nullable DocumentFile createDirectory(@NonNull String name){
		if(documentFile!=null)return documentFile.createDirectory(name);
		return null;
	}

	/**
	 * 本FileItem实例存储的是否为一个documentFile实例
	 * @return true-documentFile
	 */
	public boolean isDocumentFile(){
		return documentFile!=null;
	}

	/**
	 * 本FileItem实际存储的是否为一个File实例
	 * @return true-File实例
	 */
	public boolean isFileInstance(){return file!=null;}

	// 本FileItem是否为通过provider获取的uri实例
	public boolean isShareUriInstance(){
		return contentUri!=null;
	}

	/**
	 * 本FileItem是否能拿到文件信息的真实路径
	 * @return true 通过getPath()方法可获得文件用于展示的真实路径
	 */
	public boolean canGetRealPath(){
		if(isFileInstance()||isDocumentFile()){
			return true;
		}
		if(isShareUriInstance()){
			if(context!=null&&contentUri!=null){
				return !TextUtils.isEmpty(EnvironmentUtil.getFilePathFromContentUri(context,contentUri));
			}
		}
		return false;
	}
	// 如果为documentFile实例，则会返回以“external/”开头的片段；如果为File实例，则返回正常的完整路径
	public String getPath(){
		if(documentFile!=null){
			String uriPath= documentFile.getUri().getPath();
			if(uriPath==null)return "";
			int index=uriPath.lastIndexOf(":")+1;
			if(index<=uriPath.length())return "external/"+uriPath.substring(index);
		}
		if(file!=null)return file.getAbsolutePath();
		if(context!=null&&contentUri!=null){
			if(ContentResolver.SCHEME_FILE.equalsIgnoreCase(contentUri.getScheme())){
				return contentUri.getPath();
			}
			String path=EnvironmentUtil.getFilePathFromContentUri(context,contentUri);
			if(!TextUtils.isEmpty(path))return path;
			return contentUri.toString();
		}
		return "";
	}

	public boolean delete(){
		if(documentFile!=null)return documentFile.delete();
		if(file!=null)return file.delete();
		return false;
	}

	public @NonNull List<FileItem> listFileItems(){
		ArrayList<FileItem>arrayList=new ArrayList<>();
		if(documentFile!=null){
			try{
				DocumentFile[]documentFiles=documentFile.listFiles();
				for(DocumentFile documentFile:documentFiles){
					arrayList.add(new FileItem(context,documentFile));
				}
			}catch (Exception e){android.util.Log.w("FileItem", e.getClass().getSimpleName());}
			return arrayList;
		}else if(file!=null){
			try{
				File[]files=file.listFiles();
				if(files==null)return arrayList;
				for(File file:files)arrayList.add(new FileItem(file));
			}catch (Exception e){android.util.Log.w("FileItem", e.getClass().getSimpleName());}
			return arrayList;
		}
		return arrayList;
	}

	public long length(){
		try{
			if(documentFile!=null)return documentFile.length();
			if(file!=null)return file.length();
			if(contentUri!=null&&context!=null){
				if(ContentResolver.SCHEME_FILE.equalsIgnoreCase(contentUri.getScheme())){
					return new File(contentUri.getPath()).length();
				}
				String length=EnvironmentUtil.getFileLengthFromContentUri(context,contentUri);
				if(length!=null&&!TextUtils.isEmpty(length))return Long.parseLong(length);
				try (InputStream stream = getInputStream()) {
					return stream == null ? 0 : stream.available();
				}
			}
		}catch (Exception e){android.util.Log.w("FileItem", e.getClass().getSimpleName());}
		return 0;
	}

	public long lastModified(){
		try{
			if(documentFile!=null)return documentFile.lastModified();
			if(file!=null)return file.lastModified();
		}catch (Exception e){android.util.Log.w("FileItem", e.getClass().getSimpleName());}
		return 0;
	}

	public @Nullable
	FileItem getParent(){
		if(file!=null){
			File parent=file.getParentFile();
			if(parent!=null)return new FileItem(parent);
		}else if(documentFile!=null){
			DocumentFile parent=documentFile.getParentFile();
			if(parent!=null)return new FileItem(context,parent);
		}
		return null;
	}

	public boolean isHidden(){
		if(file!=null)return file.isHidden();
		return false;
	}

	public InputStream getInputStream() throws IOException{
		if(documentFile!=null) return context.getContentResolver().openInputStream(documentFile.getUri());
		if(file!=null)return new FileInputStream(file);
		if(contentUri!=null&&context!=null){
			if(ContentResolver.SCHEME_FILE.equalsIgnoreCase(contentUri.getScheme())){
				return new FileInputStream(new File(contentUri.getPath()));
			}
			return context.getContentResolver().openInputStream(contentUri);
		}
		return null;
	}

	public OutputStream getOutputStream() throws IOException {
		if(documentFile!=null)return com.lrqibazc.apkexport.util.OutputUtil.requireStream(
				context.getContentResolver().openOutputStream(documentFile.getUri()));
		if(file!=null)return new FileOutputStream(file);
		if(contentUri!=null&&context!=null)return context.getContentResolver().openOutputStream(contentUri);
		return null;
	}

	public DocumentFile getDocumentFile(){
		return documentFile;
	}

	public File getFile(){return file;}

	public Uri getContentUri(){
		return contentUri;
	}

	@Override
	public @NonNull String toString() {
		if(documentFile!=null)return documentFile.getUri().toString();
		if(file!=null)return file.getAbsolutePath();
		return super.toString();
	}
	// 这里我有改动，改成通用的拼音排序
	Comparator<Object> comparator = Collator.getInstance(java.util.Locale.CHINA);
	@Override
	public int compareTo(@NonNull FileItem o) {
		switch (sort_config){
			default:break;
			case 0:
				return comparator.compare(String.valueOf(this.getName()).toLowerCase(java.util.Locale.ROOT), String.valueOf(o.getName()).toLowerCase(java.util.Locale.ROOT));
			case 1:
				return - comparator.compare(String.valueOf(this.getName()).toLowerCase(java.util.Locale.ROOT), String.valueOf(o.getName()).toLowerCase(java.util.Locale.ROOT));
		}
		return 0;
	}
}
