package org.spo.svc4.trx.def;

import org.spo.ifs4.template.web.Constants2;
import org.spo.svc3.config.AppConstants;
import org.springframework.stereotype.Component;
@Component
public class ConstantsTestImpl implements Constants2 {

	public String getRepoPath() {
		if(!System.getProperty("os.name").startsWith("Windows")){
			AppConstants.cmsDir= System.getProperty("user.dir")
					+ "/src/main/resources/data-cms/cms2";
		}else{
			String homePath = System.getenv("HOMEPATH");
			AppConstants.cmsDir= "c:"+homePath
					+ "/git/bg4-2/bg4/src/main/resources/data-cms/cms2";
		}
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
		if(!System.getProperty("os.name").startsWith("Windows")){
			return 8090;
		}	
		return 8090;
	}

}
