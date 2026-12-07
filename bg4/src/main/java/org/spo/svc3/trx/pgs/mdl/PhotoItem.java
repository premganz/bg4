package org.spo.svc3.trx.pgs.mdl;

public class PhotoItem {
	private String url;
	private int leadingLines;

	public PhotoItem() {
	}

	public PhotoItem(String url) {
		this.url = url;
	}

	public String getUrl() {
		return url;
	}

	public void setUrl(String url) {
		this.url = url;
	}

	public int getLeadingLines() {
		return leadingLines;
	}

	public void setLeadingLines(int leadingLines) {
		this.leadingLines = Math.max(0, leadingLines);
	}

	public String getLeadingSpace() {
		return (leadingLines * 1.5)+"em";
	}
}
