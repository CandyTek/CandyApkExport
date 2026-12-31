(function () {
	"use strict";
	var form = document.querySelector("form");
	var input = document.getElementById("credential");
	var notice = document.getElementById("notice");
	var button = form.querySelector("button");

	function showError(message) {
		button.disabled = false;
		notice.textContent = message;
		notice.hidden = false;
		input.focus();
		input.select();
	}

	if (location.search) {
		history.replaceState(null, "", "/");
		if (input.name === "code") showError("二维码已失效，请输入设备上最新的一次性码。");
	}

	form.onsubmit = function (event) {
		event.preventDefault();
		if (button.disabled) return;
		button.disabled = true;
		notice.hidden = true;
		var xhr = new XMLHttpRequest();
		xhr.open("POST", "/dologin");
		xhr.timeout = 15000;
		xhr.setRequestHeader("Content-Type", "application/x-www-form-urlencoded");
		xhr.setRequestHeader("X-Requested-With", "XMLHttpRequest");
		xhr.onload = function () {
			if (xhr.status === 200) {
				var result = JSON.parse(xhr.responseText);
				if (result.status === 0) location.replace("/");
				else showError(result.message);
			} else showError("无法验证，请刷新页面后重试。");
		};
		xhr.onerror = xhr.ontimeout = function () { showError("连接失败，请确认设备仍在分享。"); };
		xhr.send(input.name + "=" + encodeURIComponent(input.value));
	};
})();
