(function () {
	"use strict";

	var ACTIVE_CLASS = "sidebar-current";

	function decode(value) {
		try {
			return decodeURIComponent(value);
		} catch (exception) {
			return value;
		}
	}

	function normalizePath(path) {
		return decode((path || "/").replace(/\/+$/, "") || "/");
	}

	function eventValue(url) {
		return (url.searchParams && url.searchParams.get("event")) || "";
	}

	function lastPathPart(path) {
		var parts = normalizePath(path).split("/");
		return parts[parts.length - 1] || "";
	}

	function matchScore(link) {
		var target = new URL(link.getAttribute("href"), window.location.href);
		var currentPath = normalizePath(window.location.pathname);
		var targetPath = normalizePath(target.pathname);
		var currentEvent = eventValue(new URL(window.location.href));
		var targetEvent = eventValue(target);

		if (currentPath === targetPath && currentEvent === targetEvent) {
			return 100;
		}
		if (currentPath === targetPath) {
			return 80;
		}
		if (lastPathPart(currentPath) === lastPathPart(targetPath)) {
			return targetEvent && targetEvent === currentEvent ? 70 : 50;
		}
		return 0;
	}

	function installStyle() {
		var style = document.createElement("style");
		style.textContent =
			"#menu a." + ACTIVE_CLASS + ", " +
			"#menu li a." + ACTIVE_CLASS + "{" +
				"background-color:#9ffd0685!important;" +
				"color:#000!important;" +
				"font-weight:bold!important;" +
				"text-decoration:none!important;" +
			"}" +
			"#menu li." + ACTIVE_CLASS + "-item{" +
				"background-color:#9ffd0685!important;" +
			"}";
		document.head.appendChild(style);
	}

	function highlightCurrentLink() {
		var links = Array.prototype.slice.call(
			document.querySelectorAll("#menu a[href]")
		);
		var best = null;
		var bestScore = 0;

		links.forEach(function (link) {
			link.classList.remove(ACTIVE_CLASS);
			link.removeAttribute("aria-current");
			if (link.parentElement) {
				link.parentElement.classList.remove(ACTIVE_CLASS + "-item");
			}

			var score = matchScore(link);
			if (score > bestScore) {
				best = link;
				bestScore = score;
			}
		});

		if (best) {
			best.classList.add(ACTIVE_CLASS);
			best.setAttribute("aria-current", "page");
			if (best.parentElement) {
				best.parentElement.classList.add(ACTIVE_CLASS + "-item");
			}
		}
	}

	installStyle();
	if (document.readyState === "loading") {
		document.addEventListener("DOMContentLoaded", highlightCurrentLink);
	} else {
		highlightCurrentLink();
	}
	window.addEventListener("popstate", highlightCurrentLink);
}());
