package org.spo.svc3.trx.pgs.mdl;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class PageMeta {
	private List<PhotoItem> photoStrip;
	private int photoStripLeadingLines;
	private int photoStripSaturation = 100;
	private List<NewsItem> newsItems;

	private List<ExtLink> linkedItems=new ArrayList<ExtLink>();


	public List<ExtLink> getLinkedItems() {
		if(!linkedItems.isEmpty()) {
			return linkedItems;
		}
		ExtLink ext = new ExtLink();
		ext.setHref("e://community.hortonworks.com/questions/146756/expression-language-for-concatenating.html");
		ext.setLabel("The Mullberry Tree August 10, 2018");
		ext.setMetaInfo(" Sourced from The website , www.manifoldstudies.com");
		ext.setDescription("Back to Home");
		ext.setDate(Calendar.getInstance().getTime());
		linkedItems.add(ext);

		return linkedItems;
	}


	public void setLinkedItems(List<ExtLink> linkedItems) {
		this.linkedItems = linkedItems;
	}


	public List<NewsItem> getNewsItems() {
		return newsItems;
	}

	public void setNewsItems(List<NewsItem> newsItems) {
		this.newsItems = newsItems;
	}

	public List<PhotoItem> getPhotoStrip() {
		if (photoStrip != null && photoStripLeadingLines > 0) {
			for (PhotoItem photo : photoStrip) {
				if (photo.getLeadingLines() == 0) {
					photo.setLeadingLines(photoStripLeadingLines);
				}
			}
		}
		return photoStrip;
	}

	public void setPhotoStrip(List<PhotoItem> photoStrip) {
		this.photoStrip = photoStrip;
	}

	public void setPhotoStripLeadingLines(int photoStripLeadingLines) {
		this.photoStripLeadingLines = Math.max(0, photoStripLeadingLines);
	}

	public int getPhotoStripSaturation() {
		return photoStripSaturation <= 0 ? 100 : Math.min(200, photoStripSaturation);
	}

	public void setPhotoStripSaturation(int photoStripSaturation) {
		this.photoStripSaturation = Math.max(1, Math.min(200, photoStripSaturation));
	}

	public String getPhotoStripFilter() {
		return "saturate("+(getPhotoStripSaturation()/100.0)+")";
	}

}
class NewsItem{
	private String link;
	private String text;
	public String getLink() {
		return link;
	}
	public void setLink(String link) {
		this.link = link;
	}
	public String getText() {
		return text;
	}
	public void setText(String text) {
		this.text = text;
	}



}
