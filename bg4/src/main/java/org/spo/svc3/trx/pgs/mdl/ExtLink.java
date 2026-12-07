package org.spo.svc3.trx.pgs.mdl;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ExtLink {

	private String href;
	private String metaInfo;
	private String label;
	private boolean showIc;
	private String description;
	private String date;
	
	
	
	public String getDate() {
		return date;
	}
	public void setDate(String date) {
		this.date = date;
	}
	public void setDate(Date date) {
		this.date = date == null ? null : new SimpleDateFormat("yyyy-MM-dd").format(date);
	}
	public String getDisplayDate() {
		if (date == null || date.trim().isEmpty()) {
			return "";
		}
		for (String pattern : new String[] {"yyyy-MM-dd", "yyyyMMdd"}) {
			try {
				Date parsed = new SimpleDateFormat(pattern).parse(date);
				return new SimpleDateFormat("dd MMM yyyy").format(parsed);
			} catch (ParseException ignored) {
			}
		}
		return date;
	}
	public String getDescription() {
		return description;
	}
	public void setDescription(String description) {
		this.description = description;
	}
	public String getHref() {
		return href;
	}
	public void setHref(String href) {
		this.href = href;
	}
	public String getMetaInfo() {
		return metaInfo;
	}
	public void setMetaInfo(String metaInfo) {
		this.metaInfo = metaInfo;
	}
	public String getLabel() {
		return label;
	}
	public void setLabel(String label) {
		this.label = label;
	}
	public boolean isShowIc() {
		return showIc;
	}
	public void setShowIc(boolean showIc) {
		this.showIc = showIc;
	}
	
	
	
	
	
	
}
