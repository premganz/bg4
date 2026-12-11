package org.spo.cms3.controller;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.servlet.http.HttpSession;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spo.cms3.model.QMessage;
import org.spo.cms3.svc.PageService;
import org.spo.cms3.svc.SocketConnector;
import org.spo.ifs3.template.web.Constants;
import org.spo.svc3.trx.pgs.mdl.ActionAssembly;
import org.spo.svc3.trx.pgs.utils.CmsUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;


@Controller
public class CMSContentPageController {

	@Autowired
	public PageService svc;
	@Autowired
	private Constants constants;
	private static final Logger logger = LoggerFactory
			.getLogger(CMSContentPageController.class);

	@Autowired
	public CmsUtils cmsUtils;


	private SocketConnector connector=new SocketConnector();

	@RequestMapping(value = "admin/entry", method = RequestMethod.GET)
	public String home(Locale locale, Model model, HttpSession session) {
		session.setMaxInactiveInterval(8 * 60 * 60);
		PostContent content1 = new PostContent();
		content1.setHtmlContent("hello");
		content1.setMeta("{\n"
				+ "  \"photoStripSaturation\": 100,\n"
				+ "  \"photoStrip\": [],\n"
				+ "  \"linkedItems\": [],\n"
				+ "  \"newsItems\": []\n"
				+ "}");
		model.addAttribute("content", content1);
		List<String> list = svc.readFileCatalog("content",null, null,null);
		Collections.sort(list);		 
		model.addAttribute("files1",list);
		return "cms1/x_content";
	}

	@ResponseBody
	@RequestMapping(value = "admin/internalLinks", method = RequestMethod.GET)
	public List<Map<String, String>> internalLinks() throws Exception {
		DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
		factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", false);
		factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
		factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
		org.w3c.dom.Document document = factory.newDocumentBuilder().parse(
				constants.getRepoPath()+"/content/meta/meta-schema/Schema_cms.xml");

		List<Map<String, String>> links = new ArrayList<Map<String, String>>();
		NodeList majors = document.getElementsByTagName("major");
		for (int majorIndex = 0; majorIndex < majors.getLength(); majorIndex++) {
			Element major = (Element) majors.item(majorIndex);
			NodeList minors = major.getElementsByTagName("minor");
			for (int minorIndex = 0; minorIndex < minors.getLength(); minorIndex++) {
				Element minor = (Element) minors.item(minorIndex);
				addInternalLink(links, major, minor, "minor", "landing");

				NodeList actions = minor.getElementsByTagName("action");
				for (int actionIndex = 0; actionIndex < actions.getLength(); actionIndex++) {
					Element action = (Element) actions.item(actionIndex);
					addInternalLink(links, major, action, "action", "topic");

					NodeList articles = action.getElementsByTagName("article");
					for (int articleIndex = 0; articleIndex < articles.getLength(); articleIndex++) {
						addInternalLink(links, major, (Element) articles.item(articleIndex),
								"article", "article");
					}
				}
			}
		}
		return links;
	}

	private void addInternalLink(List<Map<String, String>> links, Element major,
			Element item, String kind, String event) {
		String id = item.getAttribute("id");
		String label = item.hasAttribute("lbl") ? item.getAttribute("lbl") : id;
		if (label == null || label.trim().isEmpty()) {
			label = id;
		}

		Map<String, String> link = new LinkedHashMap<String, String>();
		link.put("href", "/content/K01/"+encodePathSegment(id)+"?event=EV_"+event);
		link.put("label", internalLinkLabel(major, item, label));
		link.put("kind", kind);
		links.add(link);
	}

	private String internalLinkLabel(Element major, Element item, String itemLabel) {
		String label = itemLabel;
		org.w3c.dom.Node parent = item.getParentNode();
		while (parent != null && parent != major) {
			if (parent instanceof Element) {
				Element parentElement = (Element) parent;
				if ("minor".equals(parentElement.getTagName())
						|| "action".equals(parentElement.getTagName())) {
					String parentLabel = parentElement.hasAttribute("lbl")
							? parentElement.getAttribute("lbl") : parentElement.getAttribute("id");
					if (parentLabel != null && !parentLabel.trim().isEmpty()) {
						label = parentLabel+" / "+label;
					}
				}
			}
			parent = parent.getParentNode();
		}
		return major.getAttribute("lbl")+" / "+label;
	}

	private String encodePathSegment(String value) {
		try {
			return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
		} catch (UnsupportedEncodingException e) {
			throw new IllegalStateException(e);
		}
	}
	
	//LISTS 
	
	@ResponseBody
	@RequestMapping(value = "admin/list2/{topic}", method = RequestMethod.GET)
	public List<String> cmsList2(Locale locale, Model model, @PathVariable String topic) {
		List<String> list = svc.readFileCatalog("content",topic, null,null);
		Collections.sort(list);
		return list;
	}

	@ResponseBody
	@RequestMapping(value = "admin/list3/{topic}/{topic2}", method = RequestMethod.GET)
	public List<String> cmsList3(Locale locale, Model model, @PathVariable String topic, @PathVariable String topic2) {
		List<String> list = svc.readFileCatalog("content",topic,topic2,null);
		Collections.sort(list);
		return list;
	}

	@ResponseBody
	@RequestMapping(value = "admin/list4/{topic}/{topic2}/{topic3}", method = RequestMethod.GET)
	public List<String> cmsList4(Locale locale, Model model, @PathVariable String topic, @PathVariable String topic2, @PathVariable String topic3) {
		List<String> list = svc.readFileCatalog("content",topic,topic2, topic3);
		Collections.sort(list);
		return list;
	}
	
	//CONTENT

	@ResponseBody
	@RequestMapping(value = "admin/content/{major}/{file}", method = RequestMethod.GET)
	public String fetchContentFile(Locale locale, Model model, @PathVariable String major,
			@PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, "", "", file);
		return svc.readUpPage(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/content/{major}/{minor}/{file}", method = RequestMethod.GET)
	public String fetchContentMinorFile(Locale locale, Model model, @PathVariable String major,
			@PathVariable String minor, @PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, "", file);
		return svc.readUpPage(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/content/{major}/{minor}/{action}/{article}", method = RequestMethod.GET)
	public String fetchContent(Locale locale, Model model, @PathVariable String major, @PathVariable String minor, 
			@PathVariable String action, @PathVariable String article) {
		//TO fix the problem, where article extension alone does not arrive, due to the use of . dot character
		if(!article.isEmpty() && !article.endsWith(".txt")) article=article+".txt";
		if(minor.equals("index.txt")) {
			minor="";action="";article="";
		}else if("index.txt".contentEquals(action)) {
			article="";
			action="";
		}
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, action, article);
		
//		assem.setExtension(".txt");
		return svc.readUpPage(assem);
	}
	
	@ResponseBody
	@RequestMapping(value = "admin/contentmeta/{major}/{file}", method = RequestMethod.GET)
	public String fetchContentMetaFile(Locale locale, Model model, @PathVariable String major,
			@PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, "", "", file);
		return svc.readUpPageMeta(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/contentmeta/{major}/{minor}/{file}", method = RequestMethod.GET)
	public String fetchContentMinorMeta(Locale locale, Model model, @PathVariable String major,
			@PathVariable String minor, @PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, "", file);
		return svc.readUpPageMeta(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/contentmeta/{major}/{minor}/{action}/{article}", method = RequestMethod.GET)
	public String fetchContentMeta(Locale locale, Model model, @PathVariable String major, @PathVariable String minor, 
			@PathVariable String action, @PathVariable String article) {
		//TO fix the problem, where article extension alone does not arrive, due to the use of . dot character
		if(!article.isEmpty() && !article.endsWith(".txt")) article=article+".txt";
		if(minor.equals("index.txt")) {
			minor="";action="";article="";
		}else if("index.txt".contentEquals(action)) {
			article="";
			action="";
		}
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, action, article);
		
//		assem.setExtension(".txt");
		return svc.readUpPageMeta(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/contentStaging/{major}/{file}", method = RequestMethod.GET)
	public String fetchContentStagingFile(@PathVariable String major, @PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, "", "", file);
		return svc.readUpPageStaging(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/contentStaging/{major}/{minor}/{file}", method = RequestMethod.GET)
	public String fetchContentStagingMinorFile(@PathVariable String major,
			@PathVariable String minor, @PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, "", file);
		return svc.readUpPageStaging(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/contentStaging/{major}/{minor}/{action}/{article}", method = RequestMethod.GET)
	public String fetchContentStaging(Locale locale, Model model,  @PathVariable String major, @PathVariable String minor,@PathVariable String action, @PathVariable String article) {
		if(minor.equals("index.txt")) {
			minor="";action="";article="";
		}else if("index.txt".contentEquals(action)) {
			article="";
			action="";
		}
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, action, article);
		return svc.readUpPageStaging(assem);
	}
	
	@ResponseBody
	@RequestMapping(value = "admin/contentStagingMeta/{major}/{file}", method = RequestMethod.GET)
	public String fetchContentStagingMetaFile(@PathVariable String major, @PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, "", "", file);
		return svc.readUpPageStagingMeta(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/contentStagingMeta/{major}/{minor}/{file}", method = RequestMethod.GET)
	public String fetchContentStagingMinorMeta(@PathVariable String major,
			@PathVariable String minor, @PathVariable String file) {
		if (!file.endsWith(".txt")) file = file + ".txt";
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, "", file);
		return svc.readUpPageStagingMeta(assem);
	}

	@ResponseBody
	@RequestMapping(value = "admin/contentStagingMeta/{major}/{minor}/{action}/{article}", method = RequestMethod.GET)
	public String fetchContentStagingMeta(Locale locale, Model model, @PathVariable String major, @PathVariable String minor,@PathVariable String action, @PathVariable String article) {
		if(minor.equals("index.txt")) {
			minor="";action="";article="";
		}else if("index.txt".contentEquals(action)) {
			article="";
			action="";
		}
		ActionAssembly assem = new ActionAssembly();
		assem.setCodes(major, minor, action, article);
		return svc.readUpPageStagingMeta(assem);
	}
//	@ResponseBody
//	@RequestMapping(value = "admin/content/fetchTemplate", method = RequestMethod.GET)
//	public String fetchTemplate(Locale locale, Model model) {
//		ActionAssembly assem = new ActionAssembly();
//		assem.setCodes("meta", "meta-schema", "","Schema_cms.xml");		 
//		return cmsUtils.formatXml(svc.readUpPage(assem));
//	}

	@ResponseBody
	@RequestMapping(value = "admin/content/createFile/{major}/{minor}/{action}/{article}", method = RequestMethod.GET)
	public String createFile(Locale locale, Model model, @PathVariable String major, @PathVariable String minor,@PathVariable String action, @PathVariable String article) {
		ActionAssembly assem = new ActionAssembly();
		if(!article.isEmpty() && !article.endsWith(".txt")) article=article+".txt";
		assem.setCodes(major, minor, action, article);
		svc.createFile(assem);
		return "done";
	}
	@ResponseBody
	@RequestMapping(value = "admin/content/deleteFile/{major}/{minor}/{action}/{article}", method = RequestMethod.GET)
	public String deleteFile(Locale locale, Model model, @PathVariable String major, @PathVariable String minor,@PathVariable String action, @PathVariable String article) {
		ActionAssembly assem = new ActionAssembly();
		if(!article.isEmpty() && !article.endsWith(".txt")) article=article+".txt";
		assem.setCodes(major, minor, action, article);
		try {
			svc.deleteFile(assem);	
		}catch(IOException e) {
			return "error";
		}
		
		return "done";
	}

	@RequestMapping(value="admin/contentSubmit")
	public String processContent(
			final PostContent content, final BindingResult bindingResult, final ModelMap model) {
		if (bindingResult.hasErrors()) {
			content.setFormErrors(bindingResult.getAllErrors().toString());
			model.addAttribute("content", content);
			return "redirect:entry";
		}

		System.out.println(content.getHtmlContent());
		logger.info("Writing "+content.getMeta()  );
		QMessage message = new QMessage();
		message.setHandler("write");
		message.setContent(content.getHtmlContent());
		message.setMeta(content.getMeta());
		String response ="";
		try {
			String pathToWrite = getPath(content);
			svc.writePage(pathToWrite,content.getHtmlContent(),
					content.getMeta(),content.getPublishReady());
			

			//				svc.writePage(, content.getHtmlContent());
			//				svc.writePage("posts/"+content.getId()+"_meta", content.getMeta());
			//response = connector.getResponse(message);
			//TextMessage reply = sender.simpleSend(message.toString()); 
			//response=reply.getText();

		} catch (Exception e) {			
			e.printStackTrace();
		}
		content.setFormErrors("Success");		
		content.setHtmlContent("");		
		model.clear();
		model.addAttribute("content", content);

		// model.clear();
		return "redirect:entry";
	}

	@ResponseBody
	@RequestMapping(value="admin/contentTempSubmit", method = RequestMethod.POST)
	public String processContentTemporary(
			final PostContent content, final BindingResult bindingResult) throws Exception {
		if (bindingResult.hasErrors()) {
			throw new IllegalArgumentException(bindingResult.getAllErrors().toString());
		}
		svc.writeTemporaryPage(getPath(content), content.getHtmlContent(), content.getMeta());
		return "Temporary save completed.";
	}

	@RequestMapping(value="admin/submitContentTemplate")
	public String processContentTemplate(
			final PostContent content, final BindingResult bindingResult, final ModelMap model) {
		if (bindingResult.hasErrors()) {
			// return "y_content";
		}

		System.out.println(content.getHtmlContent());
		// this.seedStarterService.add(seedStarter);


		logger.info("Writing "+content.getMeta()  );

		try {
			svc.writePage("templates/"+content.getId(), content.getHtmlContent(),content.getMeta(),
					content.getPublishReady());

		} catch (Exception e) {			
			e.printStackTrace();
		}
		String response ="<p>blank reply</p>";
		try {
			content.setHtmlContent("");
			content.setFormErrors("Posted Success");
		} catch (Exception e) {			
			e.printStackTrace();
		}

		response=response.equals("")?"<p>blank reply</p>":response;
		model.clear();
		model.addAttribute("content", content);
		return "cms1/y_content";
	}

	@ResponseBody
	@RequestMapping(value="admin/backup")
	public String processBackup() {
		String response ="<p>blank reply</p>";
		try {		
			response = svc.dumpFilesData();

		} catch (Exception e) {			
			e.printStackTrace();
		}
		return response ;
	}
	
	private String getPath(PostContent content) {
		String path = pathPart(content.getPath1());
		if (path.isEmpty()) {
			throw new IllegalArgumentException("Select a CMS section before saving.");
		}
		String[] parts = { content.getPath2(), content.getPath3(), content.getPath4() };
		for (String partValue : parts) {
			String part = pathPart(partValue);
			if (part.isEmpty()) {
				break;
			}
			path = path + "/" + part;
			if (part.toLowerCase(java.util.Locale.ENGLISH).endsWith(".txt")) {
				return path;
			}
		}
		throw new IllegalArgumentException("Select a content file before saving.");
	}

	private String pathPart(String value) {
		return value == null || value.trim().isEmpty() || "1".equals(value.trim())
				? "" : value.trim();
	}
}
