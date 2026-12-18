package org.spo.svc4.trx.def;

import org.spo.ifs4.template.web.Constants2;
import org.spo.svc3.config.AppConstants;
import org.spo.ifs.config.Bg4RuntimeConfiguration;
import org.springframework.stereotype.Component;
@Component
public class ConstantsTestImpl implements Constants2 {

	public String getRepoPath() {
		AppConstants.cmsDir= Bg4RuntimeConfiguration.secondaryCmsPath();
		return AppConstants.cmsDir;
	}

	public String getLandingPage() {
		if(!System.getProperty("os.name").startsWith("Windows")){
//			return "trx/K03/NullId";	
			return "content/pages/home";
		}
		return "content/pages/home";
		
		
	}

	public String getFallbackRedirectUrl() {
		String redirectUrl = System.getProperty("bg4.fallbackRedirectUrl",
				System.getenv("BG4_FALLBACK_REDIRECT_URL"));
		return redirectUrl == null || redirectUrl.trim().isEmpty()
				? "/error.html" : redirectUrl.trim();
	}

	public int getPortNumber() {
		return Bg4RuntimeConfiguration.secondaryPort();
	}

}
