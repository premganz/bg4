package org.spo.cms4.controller;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.spo.ifs4.template.web.Constants2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class SessionRecoveryController {

	@Autowired
	private Constants2 constants;

	@ResponseBody
	@RequestMapping(value = "/session/retry", method = RequestMethod.POST)
	public String retrySession(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		return "/"+constants.getLandingPage();
	}
}
