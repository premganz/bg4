package org.spo.cms3.svc;


import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spo.ifs3.template.web.Constants;
import org.spo.svc3.config.AppConstants;
import org.spo.svc3.trx.pgs.mdl.ActionAssembly;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;



@Component
public class PageService {
	@Autowired
	private Constants constants;
	String filePath;
	String fullPathMeta;

	{

//		filePath=constants.getRepoPath();
		
	}


	//private String dataRootDir ;
	private Log log = LogFactory.getLog(this.getClass().getName());
	private static final Logger logger = LoggerFactory.getLogger(PageService.class);

	public PageService(String rootDir){
	}


	public PageService(){
	}



	boolean testMode=false;
	//scenario = doesDir/domainDir
//	public String readUpPage(String scenario, String pageName){
//		File f = null;
//		log.debug("attempting to read page ");
//		logger.error("attempting to read page "+constants.getRepoPath()+"/"+scenario+"/"+pageName+".txt");
//		return readUpPageUtils(f);
//	}

	private String getPath(ActionAssembly assem, String repoPath) {
		
		String path=repoPath+"/content/"+assem.getMajorCode()+"/";
		if (assem.getMinorCode().equals("")) {
			path=path+(assem.getReadableMatter().equals("")
					? "index.txt" : assem.getReadableMatter());
			return path;
		}else {
			if (assem.getMinorCode().endsWith(".txt")) {
				return path+assem.getMinorCode();
			}
			path=path+assem.getMinorCode()+"/";
		}
		if (assem.getActionCode().equals("")) {
			path=path+(assem.getReadableMatter().equals("")
					? "index.txt" : assem.getReadableMatter());
			return path;
		}else if (assem.getActionCode().endsWith(".txt")) {
			return path+assem.getActionCode();
		}else {
			path=path+assem.getActionCode()+"/";
		}
		if (assem.getReadableMatter().equals("")) {
			path=path+"index.txt";
			return path;
		}else {
			path=path+assem.getReadableMatter();
		}
			return path;
	}

	private String getReadPath(ActionAssembly assem, String repoPath) {
		String path = getPath(assem, repoPath);
		if (new File(path).exists() || assem.getMinorCode() == null
				|| assem.getMinorCode().isEmpty() || assem.getActionCode() == null
				|| assem.getActionCode().isEmpty()) {
			return path;
		}
		String fileName = assem.getReadableMatter() == null
				|| assem.getReadableMatter().isEmpty()
					? "index.txt" : assem.getReadableMatter();
		String flattened = repoPath + "/content/" + assem.getMajorCode() + "/"
				+ assem.getActionCode() + "/" + fileName;
		return new File(flattened).exists() ? flattened : path;
	}
	
	public String readUpPage(ActionAssembly assem){
		File f = null;
		String readableMatter = assem.getReadableMatter();
		if(readableMatter != null && !readableMatter.isEmpty()
				&& !readableMatter.contains(".")) {
			assem.setReadableMatter(readableMatter+".txt");
		}
		String repoPath=constants.getRepoPath();
		String path=getReadPath(assem,repoPath);
		log.debug("attempting to read page ");
		logger.debug("attempting to read page "+ path);
		f= new File(path);
		
		String bufContent = readUpPageUtils(f);
		String contentToReturn = "";
		if(bufContent.contains(AppConstants.CONTENT_SEPERATOR)) {
			contentToReturn = bufContent.split(AppConstants.CONTENT_SEPERATOR)[0];	
		}else {
			contentToReturn = bufContent;
		}
		return contentToReturn;
	}
	public String readUpPageMeta(ActionAssembly assem){
		File f = null;
		String repoPath=constants.getRepoPath();
		String path=getReadPath(assem,repoPath);
		log.debug("attempting to read page ");
		logger.debug("attempting to read page "+ path);
		f= new File(path);
		String bufContent = readUpPageUtils(f);
		String contentToReturn = "";
		if(bufContent.contains(AppConstants.CONTENT_SEPERATOR) && bufContent.split(AppConstants.CONTENT_SEPERATOR).length>1) {
			contentToReturn = bufContent.split(AppConstants.CONTENT_SEPERATOR)[1];	
		}else {
			contentToReturn = bufContent;
		}
		return contentToReturn;
	}

	
	
	
	public String readUpPageStaging(ActionAssembly assem){
		File f = null;
		String repoPath=constants.getRepoPath();
		repoPath=constants.getRepoPath().replaceAll("cms1", "cms-staging");
		String path=getReadPath(assem,repoPath);
		log.debug("attempting to read page ");
		logger.debug("attempting to read page "+ path);
		f= new File(path);
		String bufContent = readUpPageUtils(f);
		String contentToReturn = "";
		if(bufContent.contains(AppConstants.CONTENT_SEPERATOR)) {
			contentToReturn = bufContent.split(AppConstants.CONTENT_SEPERATOR)[0];	
		}else {
			contentToReturn = bufContent;
		}
		return contentToReturn;
	}
	
	public String readUpPageStagingMeta(ActionAssembly assem){
		File f = null;
		String repoPath=constants.getRepoPath();
		repoPath=constants.getRepoPath().replaceAll("cms1", "cms-staging");
		String path=getReadPath(assem,repoPath);
		log.debug("attempting to read page ");
		logger.debug("attempting to read page "+ path);
		f= new File(path);
		String bufContent = readUpPageUtils(f);
		String contentToReturn = "";
		if(bufContent.contains(AppConstants.CONTENT_SEPERATOR) && bufContent.split(AppConstants.CONTENT_SEPERATOR).length>1) {
			contentToReturn = bufContent.split(AppConstants.CONTENT_SEPERATOR)[1];	
		}else {
			contentToReturn = bufContent;
		}
		return contentToReturn;
	}
	
	public void createFile(ActionAssembly assem){
		File f = null;
		String repoPath=constants.getRepoPath();
		String path=getPath(assem,repoPath);
		repoPath=constants.getRepoPath().replaceAll("cms1", "cms-staging");
		String staging_path=getPath(assem,repoPath);
		log.debug("attempting to read page ");
		logger.error("attempting to create page "+ path);
		f= new File(path);File f_staging = new File(staging_path);
		try {
			if(!f.exists()) 
			f.createNewFile();
			if(!f_staging.exists())
			f_staging.createNewFile();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	public void deleteFile(ActionAssembly assem) throws IOException{
		File f = null;
		String repoPath=constants.getRepoPath();
		String path=getPath(assem,repoPath);
		repoPath=constants.getRepoPath().replaceAll("cms1", "cms-staging");
		String staging_path=getPath(assem,repoPath);
		log.debug("attempting to read page ");
		logger.error("attempting to create page "+ path);
		f= new File(path);File f_staging = new File(staging_path);
		try {
			if(!f.exists()) {
				throw new FileNotFoundException();
			}
			
			f.renameTo(new File(constants.getRepoPath()+"/deleted/"+f.getName()+"."+Calendar.getInstance().getTimeInMillis()+".deleted"));
			f.delete();
		} catch (IOException e) {
			e.printStackTrace();
			throw e;
		}
	}


	public void writePage(String fileName, String content, String metaContent, boolean publishNow) throws IOException{
		File f = null;
		String repoPath=constants.getRepoPath();
		if(!publishNow) {
			repoPath=constants.getRepoPath().replaceAll("cms1", "cms-staging");
		}
		System.out.println("writing to file "+constants.getRepoPath()+"/"+fileName);
		f= new File(repoPath+"/content/"+fileName);
		try (BufferedWriter writerBuf = new BufferedWriter(new FileWriter(f))) {
			writerBuf.write(content+AppConstants.CONTENT_SEPERATOR+metaContent);
		}

		if (publishNow) {
			FileUtils.deleteQuietly(new File(f.getAbsolutePath()+".bak"));
		}
	}

	public void writeTemporaryPage(String fileName, String content, String metaContent) throws IOException {
		File f = new File(constants.getRepoPath()+"/content/"+fileName);
		File backup = new File(f.getAbsolutePath()+".bak");
		if (f.exists() && !backup.exists()) {
			FileUtils.copyFile(f, backup);
		}

		try (BufferedWriter writer = new BufferedWriter(new FileWriter(f))) {
			writer.write(content+AppConstants.CONTENT_SEPERATOR+metaContent);
		}
	}

	
	public List<String> getListBoxes(String major, String minor) throws Exception{

		ArrayList<String> resultList = new ArrayList<String>();
		String resourcePath="";
		if(minor!=null) {
			resourcePath=constants.getRepoPath()+"/"+major+"/"+minor;
		}else {
			resourcePath=constants.getRepoPath()+"/"+major;
		}

		File[] fileArray = new File(resourcePath).listFiles();
		if (fileArray == null) {
			return resultList;
		}
		for(File f1:fileArray) {
			if (!f1.getName().endsWith(".bak")) {
				resultList.add(f1.getName());
			}
		}
		return resultList;
	}
	
	
	
	

	public String dumpFilesData(){
		StringBuffer buf = new StringBuffer();
		String folderName=constants.getRepoPath()+"/"+"augment/";
		File folder = new File(folderName);
		File[] listOfFiles = folder.listFiles();
		for (int i = 0; i < listOfFiles.length; i++) {
			if (listOfFiles[i].isFile()) {
				File f = new File(folderName+listOfFiles[i].getName());
				System.out.println("File " + listOfFiles[i].getName());
				buf.append(readUpPageUtils(f));
				buf.append('\n'+"++++++EOF++++++: "+f.getName()+'\n');
			} 
		}
		buf.append("++++++SECTION++++++: POSTS");
		folderName = constants.getRepoPath()+"/"+"content/";
		folder = new File(folderName);
//		listOfFiles = folder.listFiles();
//		for (int i = 0; i < listOfFiles.length; i++) {
//			if (listOfFiles[i].isFile()) {
//				File f = new File(folderName+listOfFiles[i].getName());
//				System.out.println("File " + listOfFiles[i].getName());
//				buf.append(readUpPageUtils(f));
//				buf.append('\n'+"++++++EOF++++++: "+f.getName()+'\n');
//			} 
//		}
		buf = getListOfFiles(buf, folder.getAbsolutePath());
		return buf.toString();

	}
	
	private StringBuffer getListOfFiles(StringBuffer buf, String folderName) {
		File folder = new File(folderName);
		File[] listOfFiles = folder.listFiles();		
		for (int i = 0; i < listOfFiles.length; i++) {
			if (listOfFiles[i].isFile()) {			
				File f = new File(folderName+"/"+listOfFiles[i].getName());
				System.out.println("File " + listOfFiles[i].getName());
				buf.append(readUpPageUtils(f));
				buf.append('\n'+"++++++EOF++++++: "+f.getName()+'\n');
			} else {
				getListOfFiles(buf, listOfFiles[i].getAbsolutePath());
			}
		}
		
		return buf;
	}

	public List<String> readFileCatalog(String major, String minor, String action, String article){
		File f = null;

		ArrayList<String> resultList = new ArrayList<String>();
		String resourcePath="";
		if(article!=null) {
			resourcePath=constants.getRepoPath()+"/"+major+"/"+minor+"/"+action+"/"+article;
		}
		else if(action!=null) {
			resourcePath=constants.getRepoPath()+"/"+major+"/"+minor+"/"+action;
		}
		else if(minor!=null) {
			resourcePath=constants.getRepoPath()+"/"+major+"/"+minor;
		}else {
			resourcePath=constants.getRepoPath()+"/"+major;
		}

		File[] fileArray = new File(resourcePath).listFiles();
		if (fileArray == null) {
			return resultList;
		}
		for(File f1:fileArray) {
			if (!f1.getName().endsWith(".bak")) {
				resultList.add(f1.getName());
			}
		}
		return resultList;
	}


	private String readUpPageUtils(File f){

		StringBuffer buf = new StringBuffer();
		FileReader reader;
		try {
			if(!f.exists()) {//TODO tempCode to make do with hyphenation
				String filePath_temp = f.getAbsolutePath();
				String fileName_temp = f.getName();
				String fileName_temp2 = fileName_temp.replaceAll("-", " ");
				filePath_temp=filePath_temp.replaceAll(fileName_temp,fileName_temp2 );
				f = new File(filePath_temp);	
			}
			
			reader = new FileReader(f);
			 
			
			
			BufferedReader readerBuf = new BufferedReader(reader);
			try {
				System.out.println("Trying to read path : "+f.getAbsolutePath()+"name: "+f.getName());
				String line = readerBuf.readLine();
				while(line!=null){
					buf.append(line);
					buf.append('\n');
					//buf.append("</br>");
					line = readerBuf.readLine();
				}

			} catch (Exception  e) {
				e.printStackTrace();
				buf.append("ERROR");
			}finally{
				try {
					readerBuf.close();
				} catch (IOException e) {
					e.printStackTrace();
					buf.append("ERROR");
				}
			}
		} catch (FileNotFoundException e1) {
			buf.append("FILE not found");
			e1.printStackTrace();
		}


		if(buf.toString().isEmpty()){
			buf.append("BLANK");
			buf.append("***EOL***");
		}
		String bufContent = buf.toString();
		return bufContent;

	}


	public Constants getConstants() {
		return constants;
	}


	public void setConstants(Constants constants) {
		this.constants = constants;
	}








}