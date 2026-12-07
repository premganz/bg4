var greet='';

var greet='';
$(document).ready(function(){
	$("#showTextArea").hide();
	$("#mobilemode1").hide();
});
$(document).ready(function(){
	$("#fileselect2").change(function(){
		var msg= 'Select  '+ $(this).attr('id')+'   '+ $(this).val();
		$("#myEdit").html(msg);
		$("#myTextArea").val("new text");

	});
});

var metadataModel = {
	photoStrip: [],
	photoStripLeadingLines: 0,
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
	metadataModel.photoStrip = $.isArray(metadataModel.photoStrip) ? metadataModel.photoStrip : [];
	metadataModel.photoStripLeadingLines = Math.max(
		0,
		parseInt(metadataModel.photoStripLeadingLines, 10) || 0
	);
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
	$.each(metadataModel.photoStrip, function(index, url){
		$("<div/>", {"class": "metadata-item"})
			.append($("<span/>").text(url + " "))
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
	$("#metadataPhotoLeadingLines").val(metadataModel.photoStripLeadingLines);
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
	metadataModel.photoStripLeadingLines = Math.max(
		0,
		parseInt($("#metadataPhotoLeadingLines").val(), 10) || 0
	);
	var url = resizedImageUrl(
		$("#metadataImageUrl").val(),
		$("#metadataImageWidth").val()
	);
	if (!url) {
		alert("Enter an image URL.");
		return false;
	}
	metadataModel.photoStrip.push(url);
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
		$("#metadataPhotoLeadingLines").val(metadataModel.photoStripLeadingLines);
		$("#metadataPhotoSaturation").val(metadataModel.photoStripSaturation);
		$("#metadataBuilderClose").focus();
	});

	$("#metadataPhotoLeadingLines").change(function(){
		metadataModel.photoStripLeadingLines = Math.max(
			0,
			parseInt($(this).val(), 10) || 0
		);
		applyMetadataModel();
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


$(document).ready(function(){
	$("#fileselect1").click(function(){
		$.ajax({
			url: "/admin/list2/"+$(this).val(),async: false, 
			dataType: 'json',
			success: function(data,textStatus){
				console.log(data);
				//$("#myTextArea").val(JSONstringify(data));

				$("#fileName").prop("background-color", "PINK");
				// $("#fileName").val(JSONstringify(data));
				//tinyMCE.get('mytextarea').setContent(JSONstringify(data));
				var len = data.length;
				$("#fileselect2").empty();
				var i = 0;            
				var options='';
				for (;data[i];) {
					console.log(data[i]);
					options += '<option value="' + data[i]+ '">' + data[i]+ '</option>';
					i++;
				}
				$("#fileselect2").html(options);
				//$('#fileselect2').append(['a','b']);
			},

			error:function(exception){alert('Exeption:'+exception);}

		});

	});
});


$(document).ready(function(){
	$("#fileselect2").click(function(){
		console.log($("#fileselect2").val());
		if($("#fileselect2").val()=='index.txt'){
			return;
		}
		$.ajax({
			url: "/admin/list3/"+$("#fileselect1").val()+"/"+$("#fileselect2").val(),
			async: false, 
			dataType: 'json',
			success: function(data,textStatus){
				var len = data.length;
				$("#fileselect3").empty();
				var i = 0;            
				var options='';
				for (;data[i];) {
					console.log(data[i]);
					options += '<option value="' + data[i]+ '">' + data[i]+ '</option>';
					i++;
				}
				$("#fileselect3").html(options);
				//$('#fileselect2').append(['a','b']);
			},

			error:function(exception){alert('Exeption:'+exception);}

		});

	});
});

$(document).ready(function(){
	$("#fileselect3").click(function(){
		console.log($("#fileselect3").val());
		if($("#fileselect3").val()=='index.txt'){
			return;
		}
		$.ajax({
			url: "/admin/list4/"+$("#fileselect1").val()+"/"+$("#fileselect2").val()+"/"+$("#fileselect3").val(),
			async: false, 
			dataType: 'json',
			success: function(data,textStatus){
				var len = data.length;
				$("#fileselect4").empty();
				var i = 0;            
				var options='';
				for (;data[i];) {
					console.log(data[i]);
					options += '<option value="' + data[i]+ '">' + data[i]+ '</option>';
					i++;
				}
				$("#fileselect4").html(options);
				//$('#fileselect2').append(['a','b']);
			},

			error:function(exception){alert('Exeption:'+exception);}

		});

	});
});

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

		var button = $(this);
		button.prop("disabled", true);
		$(".postTempStatus").text("Saving...");

		$.ajax({
			url: "/admin/contentTempSubmit",
			type: "POST",
			data: $("#form1").serialize(),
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

var fetch=function(){
	var path1 = $("#fileselect1").val();
	var path2 = $("#fileselect2").val();
	var path3 = $("#fileselect3").val();
	var path4=  $("#fileselect4").val();
	var url =  "/admin/content/";
//	if (path2 == '1'){
//	path2='';
//	}if(path3 =='1'){
//	path3='';
//	}if(path4=='1'){
//	path4="";
//	}


	$.ajax(
			{url: "/admin/content/"+path1+"/"+path2+"/"+path3+"/"+path4,async: false, 
				success: function(result){
					console.log(result);
					//tinyMCE.activeEditor.setContent(result);
					tinyMCE.get('mytextarea').setContent(result);
					$("#fileName").prop("background-color", "PINK");
				}
			});

	$.ajax(
			{url: "/admin/contentmeta/"+path1+"/"+path2+"/"+path3+"/"+path4,async: false, 
				success: function(result){
					console.log(JSONstringify(result));
					$(".metadataTextarea").val(result);
					//tinyMCE.activeEditor.setContent(result);
				}
			});
}





var fetchStaged=function(){

	$.ajax(
			{url: "/admin/contentStaging/"+$("#fileselect1").val()+"/"+$("#fileselect2").val()+"/"+$("#fileselect3").val(),async: false, 
				success: function(result){
					console.log(result);
					//tinyMCE.activeEditor.setContent(result);
					tinyMCE.get('mytextarea').setContent(result);
					$("#fileName").prop("background-color", "PINK");
				}
			});
	$.ajax(
			{url: "/admin/contentStagingMeta/"+$("#fileselect1").val()+"/"+$("#fileselect2").val()+"/"+$("#fileselect3").val(),async: false, 
				success: function(result){
					console.log(result);
					var json_text = JSON.stringify(result, null, 2);
					//tinyMCE.activeEditor.setContent(result);
					$(".metadataTextarea").val(json_text);
				}
			});

}
//To remove the hyphens in the pages TODO move some regular things to another js file.

$(document).ready(function() {
	  $('a').each(function() {
	    $(this).text($(this).text().replace(/-/g, ' '));
	  });
	});


$(document).ready(function(){
	$("#createfile").click(function(){
		$.ajax({
			url:"/admin/content/createFile/"+$("#fileselect1").val()+"/"+$("#fileselect2").val()+"/"+$("#fileselect3").val()+"/"+$("#fileName").val(),
			success:function(data, textStatus){
				console.log(data);

			}
		})
	})

});



$(document).ready(function(){
	$("#deletefile").click(function(){
		var result = confirm("Want to delete?");
		if (result) {
			$.ajax({
				url:"/admin/content/deleteFile/"+$("#fileselect1").val()+"/"+$("#fileselect2").val()+"/"+$("#fileselect3").val()+"/"+$("#fileName").val(),
				success:function(data, textStatus){
					console.log(data);

				}
			})
		}
	})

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
		$("#maintextwrapper").attr("class","col-lg-7  col-md-8 col-sm-8 col-xs-12");
		$("#menubar").show();
		$("#maintext").css("font-size", "14px");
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



