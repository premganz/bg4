$(document).ready(function(){
	$("#showTextArea").hide();
	$("#mobilemode1").hide();
});

var metadataModel = {
	photoStrip: [],
	photoStripSaturation: 100,
	linkedItems: [],
	newsItems: []
};

function setMetadataLinkDateToday() {
	var input = $("#metadataLinkDate");
	if (!input.val()) {
		var now = new Date();
		input.val(
			now.getFullYear() + "-" +
			("0" + (now.getMonth() + 1)).slice(-2) + "-" +
			("0" + now.getDate()).slice(-2)
		);
	}
}

function loadMetadataModel() {
	var value = $(".metadataTextarea").val();
	try {
		metadataModel = $.parseJSON(value);
		if (!metadataModel || typeof metadataModel !== "object" || $.isArray(metadataModel)) {
			metadataModel = {};
		}
	} catch (exception) {
		metadataModel = {};
	}
	var legacyLeadingLines = Math.max(
		0,
		parseInt(metadataModel.photoStripLeadingLines, 10) || 0
	);
	metadataModel.photoStrip = $.isArray(metadataModel.photoStrip) ? $.map(
		metadataModel.photoStrip,
		function (photo) {
			photo = typeof photo === "string" ? {url: photo} : (photo || {});
			return {
				url: photo.url || "",
				leadingLines: Math.max(
					0,
					parseInt(photo.leadingLines, 10) || legacyLeadingLines
				)
			};
		}
	) : [];
	delete metadataModel.photoStripLeadingLines;
	metadataModel.photoStripSaturation = Math.max(1, Math.min(
		200, parseInt(metadataModel.photoStripSaturation, 10) || 100
	));
	metadataModel.linkedItems = $.isArray(metadataModel.linkedItems) ? metadataModel.linkedItems : [];
	metadataModel.newsItems = $.isArray(metadataModel.newsItems) ? metadataModel.newsItems : [];
	renderMetadataItems();
}

function applyMetadataModel() {
	var json;
	var textarea = document.querySelector(".metadataTextarea");

	if (!textarea) {
		$("#metadataBuilderStatus").text("Metadata textarea was not found.");
		return false;
	}

	try {
		json = JSON.stringify(metadataModel, null, 2);
		$.parseJSON(json);
	} catch (exception) {
		$("#metadataBuilderStatus").text("Unable to create valid metadata JSON.");
		return false;
	}

	textarea.value = json;
	textarea.defaultValue = json;
	$(textarea).trigger("input").trigger("change");
	$("#metadataJsonPreview").text(json);
	$("#metadataBuilderStatus").text("Metadata applied to the page.");
	return true;
}

function removeMetadataItem(type, index) {
	metadataModel[type].splice(index, 1);
	renderMetadataItems();
	applyMetadataModel();
}

function renderMetadataItems() {
	var imageItems = $("#metadataImageItems").empty();
	$.each(metadataModel.photoStrip, function(index, photo){
		$("<div/>", {"class": "metadata-item"})
			.append($("<span/>").text(photo.url + " (leading lines: " + photo.leadingLines + ") "))
			.append($("<button/>", {
				type: "button",
				text: "Remove"
			}).click(function(){ removeMetadataItem("photoStrip", index); }))
			.appendTo(imageItems);
	});

	var linkItems = $("#metadataLinkItems").empty();
	$.each(metadataModel.linkedItems, function(index, item){
		item = item || {};
		$("<div/>", {"class": "metadata-item"})
			.append($("<strong/>").text((item.description || item.label || "Link") + " "))
			.append($("<span/>").text(item.href || ""))
			.append($("<button/>", {
				type: "button",
				text: "Remove"
			}).click(function(){ removeMetadataItem("linkedItems", index); }))
			.appendTo(linkItems);
	});

	var newsItems = $("#metadataNewsItems").empty();
	$.each(metadataModel.newsItems, function(index, item){
		item = item || {};
		$("<div/>", {"class": "metadata-item"})
			.append($("<strong/>").text((item.text || "News") + " "))
			.append($("<span/>").text(item.link || ""))
			.append($("<button/>", {
				type: "button",
				text: "Remove"
			}).click(function(){ removeMetadataItem("newsItems", index); }))
			.appendTo(newsItems);
	});

	$("#metadataJsonPreview").text(JSON.stringify(metadataModel, null, 2));
	$("#metadataPhotoSaturation").val(metadataModel.photoStripSaturation);
}

function resizedImageUrl(url, width) {
	if (/upload\.wikimedia\.org/.test(url) && /\/[0-9]+px-/.test(url)) {
		return url.replace(/\/[0-9]+px-/, "/" + width + "px-");
	}
	return url;
}

function loadInternalLinks() {
	$.ajax({
		url: "/admin/internalLinks",
		dataType: "json",
		success: function(items){
			var select = $("#metadataInternalLinks").empty();
			$("<option/>", {value: "", text: "Choose an internal article/page"}).appendTo(select);
			$.each(items, function(_, item){
				$("<option/>", {
					value: item.href,
					text: item.label + " [" + item.kind + "]",
					"data-label": item.label
				}).appendTo(select);
			});
		},
		error: function(){
			$("#metadataInternalLinks")
				.empty()
				.append($("<option/>", {value: "", text: "Unable to load page taxonomy"}));
		}
	});
}

function addMetadataImage() {
	var url = resizedImageUrl(
		$("#metadataImageUrl").val(),
		$("#metadataImageWidth").val()
	);
	if (!url) {
		alert("Enter an image URL.");
		return false;
	}
	metadataModel.photoStrip.push({
		url: url,
		leadingLines: Math.max(
			0,
			parseInt($("#metadataPhotoLeadingLines").val(), 10) || 0
		)
	});
	$("#metadataImageUrl").val("");
	$("#metadataImagePreviewArea").empty();
	renderMetadataItems();
	applyMetadataModel();
	return false;
}

function addMetadataLink() {
	var internal = $("#metadataLinkSource").val() === "internal";
	var selected = $("#metadataInternalLinks option:selected");
	var href = internal ? selected.val() : $("#metadataLinkUrl").val();
	var selectedLabel = selected.attr("data-label") || "";
	var label = $("#metadataLinkLabel").val() || selectedLabel;
	var description = $("#metadataLinkDescription").val() || selectedLabel;

	if (!href) {
		alert("Choose an internal page or enter an external URL.");
		return false;
	}
	metadataModel.linkedItems.push({
		href: href,
		label: label,
		metaInfo: $("#metadataLinkMeta").val(),
		description: description,
		showIc: internal,
		date: $("#metadataLinkDate").val()
	});
	$("#metadataLinkUrl, #metadataLinkDescription, #metadataLinkMeta, #metadataLinkLabel").val("");
	setMetadataLinkDateToday();
	renderMetadataItems();
	applyMetadataModel();
	return false;
}

function addMetadataNews() {
	var title = $("#metadataNewsTitle").val();
	var link = $("#metadataNewsUrl").val();
	if (!title || !link) {
		alert("Enter a news title and URL.");
		return false;
	}
	metadataModel.newsItems.push({text: title, link: link});
	$("#metadataNewsTitle, #metadataNewsUrl").val("");
	renderMetadataItems();
	applyMetadataModel();
	return false;
}

function applyMetadataBuilder() {
	if (applyMetadataModel()) {
		var textarea = document.querySelector(".metadataTextarea");
		$(textarea).prop("readonly", false);
		$("#metadataBuilder").hide();
		if (textarea.scrollIntoView) {
			textarea.scrollIntoView();
		}
		textarea.focus();
	}
	return false;
}

$(document).ready(function(){
	$("#metadataBuilderButton").click(function(){
		loadMetadataModel();
		loadInternalLinks();
		$("#metadataLinkSource").trigger("change");
		setMetadataLinkDateToday();
		$("#metadataBuilder").show();
		$("#metadataPhotoSaturation").val(metadataModel.photoStripSaturation);
		$("#metadataBuilderClose").focus();
	});

	$("#metadataPhotoSaturation").change(function(){
		metadataModel.photoStripSaturation = Math.max(1, Math.min(
			200, parseInt($("#metadataPhotoSaturation").val(), 10) || 100
		));
		applyMetadataModel();
	});

	$("#metadataBuilderClose").click(function(){
		$("#metadataBuilder").hide();
		$("#metadataBuilderButton").focus();
	});

	$("#metadataBuilder").click(function(event){
		if ($(event.target).is("#metadataBuilder")) {
			$(this).hide();
			$("#metadataBuilderButton").focus();
		}
	});

	$(".metadata-tab").click(function(){
		$(".metadata-tab").removeClass("active");
		$(this).addClass("active");
		$(".metadata-panel").hide();
		$("#metadata-" + $(this).data("panel")).show();
	});

	$("#metadataInternalLinks").change(function(){
		var selected = $(this).find("option:selected");
		$("#metadataLinkUrl").val($(this).val());
		$("#metadataLinkDescription").val(selected.data("label") || "");
		$("#metadataLinkLabel").val(selected.data("label") || "");
	});

	$("#metadataLinkSource").change(function(){
		var internal = $(this).val() === "internal";
		$("#metadataInternalLinks").prop("disabled", !internal).toggle(internal);
		$("#metadataLinkUrl").prop("readonly", internal);
	});

	$("#metadataImagePreview").click(function(){
		var url = resizedImageUrl(
			$("#metadataImageUrl").val(),
			$("#metadataImageWidth").val()
		);
		$("#metadataImagePreviewArea").empty();
		if (url) {
			$("<img/>", {"class": "metadata-image-preview", src: url, alt: "Image preview"})
				.appendTo("#metadataImagePreviewArea");
		}
	});

	$(document).keydown(function(event){
		if (event.key === "Escape" && $("#metadataBuilder").is(":visible")) {
			$("#metadataBuilder").hide();
			$("#metadataBuilderButton").focus();
		}
	});
});


function cmsSelectValue(number) {
	var value = $("#fileselect" + number).val();
	return value && value !== "1" ? value : "";
}

function resetCmsSelect(number, message) {
	$("#fileselect" + number)
		.empty()
		.append($("<option/>", {value: "", text: message}))
		.prop("disabled", true);
}

function populateCmsSelect(number, values) {
	var select = $("#fileselect" + number).empty().prop("disabled", false);
	$("<option/>", {value: "", text: "Choose..."}).appendTo(select);
	$.each(values, function(_, value){
		$("<option/>", {value: value, text: value}).appendTo(select);
	});
}

function clearCmsDescendants(startNumber) {
	for (var number = startNumber; number <= 4; number++) {
		resetCmsSelect(number, number === startNumber ? "Loading..." : "Choose a parent item");
	}
}

function loadCmsSelect(number, path) {
	clearCmsDescendants(number);
	$.ajax({
		url: "/admin/list" + number + "/" + path.map(encodeURIComponent).join("/"),
		dataType: "json",
		cache: false,
		success: function(values){
			populateCmsSelect(number, values);
			$("#fileName").css("background-color", "pink");
		},
		error: function(xhr){
			resetCmsSelect(number, "Unable to load items");
			console.error("Unable to load CMS path", path, xhr.status);
		}
	});
}

function initializeCmsSelectors() {
	clearCmsDescendants(2);
	$("#fileselect1").on("change", function(){
		var major = cmsSelectValue(1);
		clearCmsDescendants(2);
		if (major) loadCmsSelect(2, [major]);
	});
	$("#fileselect2").on("change", function(){
		var major = cmsSelectValue(1);
		var minor = cmsSelectValue(2);
		clearCmsDescendants(3);
		if (major && minor && !/\.txt$/.test(minor)) loadCmsSelect(3, [major, minor]);
	});
	$("#fileselect3").on("change", function(){
		var major = cmsSelectValue(1);
		var minor = cmsSelectValue(2);
		var action = cmsSelectValue(3);
		clearCmsDescendants(4);
		if (major && minor && action && !/\.txt$/.test(action)) {
			loadCmsSelect(4, [major, minor, action]);
		}
	});
	$("#fileselect4").on("change", function(){
		$("#myEdit").html("Select #fileselect4 " + cmsSelectValue(4));
	});

	if (cmsSelectValue(1)) $("#fileselect1").trigger("change");
}

$(document).ready(initializeCmsSelectors);

$(document).ready(function(){
	$("#fetch1").click(fetchStaged);
});

$(document).ready(function(){
	$("#fetch").click(fetch);
});

$(document).ready(function(){
	$(".postTemp").click(function(){
		if (typeof tinymce !== "undefined") {
			tinymce.triggerSave();
		}

		var path;
		try {
			path = selectedCmsPath();
		} catch (exception) {
			showCmsSelectionError(exception);
			return;
		}
		var button = $(this);
		var formData = {};
		$.each($("#form1").serializeArray(), function(_, field){
			formData[field.name] = field.value;
		});
		formData.path1 = path[0] || "";
		formData.path2 = path[1] || "";
		formData.path3 = path[2] || "";
		formData.path4 = path[3] || "";
		button.prop("disabled", true);
		$(".postTempStatus").text("Saving...");

		$.ajax({
			url: "/admin/contentTempSubmit",
			type: "POST",
			data: formData,
			success: function(message){
				$(".postTempStatus").text(message);
			},
			error: function(xhr){
				$(".postTempStatus").text("Temporary save failed.");
				alert("Temporary save failed: " + xhr.status);
			},
			complete: function(){
				button.prop("disabled", false);
			}
		});
	});
});

$(document).ready(function(){
	$("#metadataHelpButton").click(function(){
		var help = $("#metadataHelp");
		help.toggle();
		$(this).attr("aria-expanded", help.is(":visible"));
		if (help.is(":visible")) {
			$("#metadataHelpClose").focus();
		}
	});

	$("#metadataHelpClose").click(function(){
		$("#metadataHelp").hide();
		$("#metadataHelpButton").attr("aria-expanded", "false").focus();
	});

	$(document).keydown(function(event){
		if (event.key === "Escape" && $("#metadataHelp").is(":visible")) {
			$("#metadataHelp").hide();
			$("#metadataHelpButton").attr("aria-expanded", "false").focus();
		}
	});
});


$(document).ready(function(){
		$( "#hideTextArea" ).click(function() {  
			$("#contentArea").hide();
			$("#hideTextArea").hide();
			$("#showTextArea").show();
			});

	});

$(document).ready(function(){
	$( "#showTextArea" ).click(function() {  
		$("#contentArea").show();
		$("#hideTextArea").show();
		$("#showTextArea").hide();
		});

});

function selectedCmsPath() {
	var major = cmsSelectValue(1);
	var minor = cmsSelectValue(2);
	var action = cmsSelectValue(3);
	var article = cmsSelectValue(4);
	if (!major) throw new Error("Choose a CMS section.");
	if (!minor) throw new Error("Choose an item in the section.");
	if (/\.txt$/.test(minor)) return [major, minor];
	if (!action) throw new Error("Choose an item inside " + minor + ".");
	if (/\.txt$/.test(action)) return [major, minor, action];
	if (!article) throw new Error("Choose a file inside " + action + ".");
	return [major, minor, action, article];
}

function cmsEndpoint(name, path) {
	return "/admin/" + name + "/" + path.map(encodeURIComponent).join("/");
}

function showCmsSelectionError(exception) {
	var message = exception && exception.message ? exception.message : "Select a complete CMS path.";
	$("#myEdit").text(message);
	console.warn(message);
}

function loadCmsPage(contentEndpoint, metaEndpoint) {
	var path;
	try {
		path = selectedCmsPath();
	} catch (exception) {
		showCmsSelectionError(exception);
		return;
	}

	$.ajax({
		url: cmsEndpoint(contentEndpoint, path),
		dataType: "text",
		cache: false,
		success: function(result){
			tinyMCE.get("mytextarea").setContent(result);
			$("#fileName").css("background-color", "pink");
		}
	});
	$.ajax({
		url: cmsEndpoint(metaEndpoint, path),
		dataType: "text",
		cache: false,
		success: function(result){
			$(".metadataTextarea").val(result);
		}
	});
}

var fetch = function(){
	loadCmsPage("content", "contentmeta");
};

var fetchStaged = function(){
	loadCmsPage("contentStaging", "contentStagingMeta");
};
//To remove the hyphens in the pages TODO move some regular things to another js file.

$(document).ready(function() {
	  $('a').each(function() {
	    $(this).text($(this).text().replace(/-/g, ' '));
	  });
	});


function selectedCmsFolder() {
	var major = cmsSelectValue(1);
	var minor = cmsSelectValue(2);
	var action = cmsSelectValue(3);
	if (!major || !minor || !action || minor === "index.txt" || action === "index.txt") {
		throw new Error("Choose a CMS action folder before creating or deleting a file.");
	}
	return [major, minor, action];
}

function cmsFileEndpoint(action) {
	var fileName = $("#fileName").val();
	if (!fileName || !fileName.trim()) throw new Error("Enter a file name.");
	return cmsEndpoint("content/" + action, selectedCmsFolder().concat(fileName.trim()));
}

$(document).ready(function(){
	$("#createfile").click(function(){
		var url;
		try {
			url = cmsFileEndpoint("createFile");
		} catch (exception) {
			showCmsSelectionError(exception);
			return;
		}
		$.ajax({url: url, success: function(data){ console.log(data); }});
	});

	$("#deletefile").click(function(){
		var url;
		try {
			url = cmsFileEndpoint("deleteFile");
		} catch (exception) {
			showCmsSelectionError(exception);
			return;
		}
		if (confirm("Want to delete?")) {
			$.ajax({url: url, success: function(data){ console.log(data); }});
		}
	});
});



function JSONstringify(json) {
	if (typeof json != 'string') {
		json = JSON.stringify(json, undefined, '\t');
	}

	json = json.replace(/\"/g, "");
	json = json.replace(/\,/g, "");


	return json;
}

$(document).ready(function(){
	$( "#mobilemode" ).click(function() {  
		console.log("mobile mode clicked");
		var mainTextWrapper = $("#maintextwrapper");
		var mainText = $("#maintext");
		mainTextWrapper.data("original-class", mainTextWrapper.attr("class"));
		mainText.data("original-font-size", mainText[0].style.fontSize);
		$("#mobilemode1").show();
		$("#menubar").hide();
		$("#newsCol").hide();
		$("#maintextwrapper").attr("class","col-lg-12  col-md-12 col-sm-12 col-xs-12");
		$("#maintext").css("font-size", "28px");
//		$("#maintextwrapper").css("width","75%");
		});

});

$(document).ready(function(){
	$( "#mobilemode1" ).click(function() {  
		console.log("mobile mode reverted");
		$("#mobilemode1").hide();
		$("#maintextwrapper").attr("class", $("#maintextwrapper").data("original-class"));
		$("#menubar").show();
		$("#maintext").css("font-size", $("#maintext").data("original-font-size"));
//		$("#maintextwrapper").css("width","58.8%");
		
		});

});
$(document).ready(function(){
	$( "#fileName" ).change(function() {  
		console.log("filename changed");
		var valueEntered = ( "#fileName" ).val;
		console.log(valueEntered);
		
		
		});

});



